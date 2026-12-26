package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.example.R
import com.example.location.LocationTracker
import com.example.model.Account
import com.example.model.CommissionEngineSettings
import com.example.model.Order
import com.example.model.OrderChatChannel
import com.example.notifications.OrderAlertRinger
import com.example.ui.components.FlagDisputeDialog
import com.example.ui.components.HelpSupportDialog
import com.example.ui.components.IndianLanguagePickerDialog
import com.example.ui.components.IndianSosDialog
import com.example.ui.components.LanguagePickerIconButton
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.SuspiciousCancelAlertBanner
import com.example.ui.components.OrderChatDialog
import com.example.ui.components.OrderStatusTimeline
import com.example.ui.components.SosEmergencyPillButton
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.util.PartnerPickupMatcher
import com.example.viewmodel.EmoKartViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PartnerPortalScreen(
    vm: EmoKartViewModel,
    account: Account
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tracker = remember(context) { LocationTracker(context) }

    // Hard Approval Gate: Partner cannot go live without Admin approval
    if (!account.approved) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.HourglassTop, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.tertiary)
                    Text("Partner Pending Admin Approval", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Without Admin approval, Delivery Partners cannot go live or accept orders. Please wait for Admin verification.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = { vm.logoutRoleSession() }) { Text("Back to Portal Login") }
                }
            }
        }
        return
    }

    val assignedOrders by vm.partnerAssignedOrders.collectAsStateWithLifecycle()
    val availableOrders by vm.availableOrdersForPartner.collectAsStateWithLifecycle()
    val withdrawals by vm.myWithdrawals.collectAsStateWithLifecycle()
    val transactions by vm.myTransactions.collectAsStateWithLifecycle()
    val supportTickets by vm.mySupportTickets.collectAsStateWithLifecycle()
    val notifications by vm.myNotifications.collectAsStateWithLifecycle()
    val mapsConfig by vm.mapsConfigSettings.collectAsStateWithLifecycle()
    val deliverySettings by vm.deliverySettings.collectAsStateWithLifecycle()
    val commissionEngine by vm.commissionEngineSettings.collectAsStateWithLifecycle()
    val legalSettings by vm.legalSettings.collectAsStateWithLifecycle()
    val liveGpsEnabled by vm.liveGpsTrackingEnabled.collectAsStateWithLifecycle()
    val partnerLat by vm.currentLat.collectAsStateWithLifecycle()
    val partnerLng by vm.currentLng.collectAsStateWithLifecycle()
    val activeChatMessages by vm.activeChatMessages.collectAsStateWithLifecycle()
    val activeSessionUid by vm.activeSessionUid.collectAsStateWithLifecycle()
    val preferredLanguage by vm.preferredLanguage.collectAsStateWithLifecycle()
    val currentLocality by vm.selectedLocality.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var chatOrder by remember { mutableStateOf<Order?>(null) }
    var showSupport by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showSosDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var disputeTarget by remember { mutableStateOf<Pair<String?, String?>?>(null) }
    var otpVerifyOrder by remember { mutableStateOf<Order?>(null) }
    var sessionDeclinedIds by remember { mutableStateOf<Set<String>>(emptySet()) }

    val lifecycleOwner = LocalLifecycleOwner.current
    var hasLocationPerm by remember { mutableStateOf(tracker.hasLocationPermission()) }
    var isDeviceGpsOn by remember { mutableStateOf(tracker.isDeviceLocationEnabled()) }
    val liveLocationReady = hasLocationPerm && isDeviceGpsOn

    fun refreshLocationStatus() {
        hasLocationPerm = tracker.hasLocationPermission()
        isDeviceGpsOn = tracker.isDeviceLocationEnabled()
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshLocationStatus()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            OrderAlertRinger.stopRinging()
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            refreshLocationStatus()
            delay(3_000L)
        }
    }

    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    val activeDeliveries = remember(assignedOrders) {
        assignedOrders.filter { PartnerPickupMatcher.isActivePartnerDelivery(it) }
    }
    val completedDeliveries = remember(assignedOrders) {
        assignedOrders.filter { it.status == "DELIVERED" }
    }

    // Nearby pickups matching GPS radius OR rider PIN/zone code, excluding declined orders
    val nearbyPickups = remember(
        availableOrders,
        partnerLat,
        partnerLng,
        account.pinCode,
        account.preferredZonePin,
        deliverySettings.partnerDispatchRadiusKm,
        sessionDeclinedIds,
        activeSessionUid
    ) {
        val radius = deliverySettings.partnerDispatchRadiusKm
        availableOrders.filter { ord ->
            PartnerPickupMatcher.isOrderEligibleForPartnerPickup(
                order = ord,
                partnerAuthUid = activeSessionUid,
                partnerLat = partnerLat,
                partnerLng = partnerLng,
                partnerPinCode = account.pinCode,
                preferredZonePin = account.preferredZonePin,
                dispatchRadiusKm = radius,
                sessionDeclinedIds = sessionDeclinedIds
            )
        }
    }

    // Automatically surface incoming offer modal when Partner is Online & available
    val incomingOfferOrder = remember(account.online, nearbyPickups, activeDeliveries, activeSessionUid) {
        if (account.online != true || activeDeliveries.isNotEmpty()) null
        else {
            val nowMs = System.currentTimeMillis()
            val directOffer = nearbyPickups.firstOrNull {
                it.offeredPartnerAuthUid == activeSessionUid &&
                    (it.offerExpiresAtMillis == 0L || it.offerExpiresAtMillis > nowMs)
            }
            directOffer ?: nearbyPickups.firstOrNull { it.offeredPartnerAuthUid.isBlank() }
        }
    }

    // Mandatory Live Device GPS streaming during active deliveries (and whenever tracking is ON)
    LaunchedEffect(activeDeliveries.isNotEmpty(), liveLocationReady) {
        if (activeDeliveries.isNotEmpty() && liveLocationReady && !liveGpsEnabled) {
            vm.setLiveGpsTracking(true)
        }
    }

    val foregroundLifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(foregroundLifecycleOwner, liveGpsEnabled, activeDeliveries.isNotEmpty(), liveLocationReady) {
        if ((liveGpsEnabled || activeDeliveries.isNotEmpty()) && liveLocationReady) {
            foregroundLifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                tracker.observeLiveLocationUpdates(6_000L).collect { loc ->
                    vm.applyDetectedLocation(loc, silent = true)
                }
            }
        }
    }

    if (selectedTab != 0) BackHandler { selectedTab = 0 }

    fun pushLiveGps() {
        refreshLocationStatus()
        if (!tracker.isDeviceLocationEnabled()) {
            vm.showMessage("Please turn ON your device Location / GPS first.", true)
            runCatching { context.startActivity(tracker.buildLocationSettingsIntent()) }
            return
        }
        scope.launch {
            tracker.detectCurrentLocation()
                .onSuccess { loc ->
                    vm.applyDetectedLocation(loc, silent = true)
                    vm.showMessage("Live GPS broadcasted: ${"%.4f".format(loc.latitude)}, ${"%.4f".format(loc.longitude)}")
                }
                .onFailure { vm.showMessage(it.localizedMessage ?: "Enable Device GPS", true) }
        }
    }

    fun openNavigation(lat: Double, lng: Double, label: String) {
        val navPref = account.preferredNavApp ?: "Google Maps"
        val uri = if (navPref == "Waze") {
            "https://waze.com/ul?ll=$lat,$lng&navigate=yes".toUri()
        } else {
            "google.navigation:q=$lat,$lng".toUri()
        }
        val intent = Intent(Intent.ACTION_VIEW, uri)
        runCatching { context.startActivity(intent) }.onFailure {
            val fallback = Intent(Intent.ACTION_VIEW, "geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})".toUri())
            runCatching { context.startActivity(fallback) }
        }
    }

    var pendingGpsAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val gpsPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        refreshLocationStatus()
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            if (tracker.isDeviceLocationEnabled()) {
                pushLiveGps()
                vm.setLiveGpsTracking(true)
                val action = pendingGpsAction
                pendingGpsAction = null
                action?.invoke()
            } else {
                pendingGpsAction = null
                vm.showMessage("Permission granted! Now turn ON Device Location (GPS).", true)
                runCatching { context.startActivity(tracker.buildLocationSettingsIntent()) }
            }
        } else {
            pendingGpsAction = null
            vm.showMessage("Location permission is mandatory for Delivery Partners.", true)
        }
    }

    var showGpsRationale by remember { mutableStateOf(false) }

    fun requireMandatoryLiveGps(onReady: () -> Unit) {
        refreshLocationStatus()
        when {
            !tracker.hasLocationPermission() -> {
                pendingGpsAction = onReady
                showGpsRationale = true
            }
            !tracker.isDeviceLocationEnabled() -> {
                vm.showMessage("Device Live Location (GPS) must be ON during delivery for customer tracking.", true)
                runCatching { context.startActivity(tracker.buildLocationSettingsIntent()) }
            }
            else -> {
                vm.setLiveGpsTracking(true)
                onReady()
            }
        }
    }

    if (showGpsRationale) {
        AlertDialog(
            onDismissRequest = {
                showGpsRationale = false
                pendingGpsAction = null
            },
            icon = {
                Icon(
                    Icons.Rounded.GpsFixed,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Location Access for Active Deliveries") },
            text = {
                Text(
                    "Aaharee uses foreground location while you are online or delivering an order to match nearby pickups, provide turn-by-turn navigation, and share live delivery progress with customers."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGpsRationale = false
                        gpsPermLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                ) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = {
                    showGpsRationale = false
                    pendingGpsAction = null
                }) { Text("Not Now") }
            }
        )
    }

    Scaffold(
        topBar = {
            var showPartnerMenu by remember { mutableStateOf(false) }
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_aaharee_logo),
                        contentDescription = "Aaharee Logo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            account.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "${account.vehicleType ?: "Rider"} • PIN ${account.pinCode}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    SosEmergencyPillButton(onClick = { showSosDialog = true })
                    IconButton(onClick = { showNotifications = true }, modifier = Modifier.testTag("partner_notifications_button")) {
                        BadgedBox(badge = { if (unreadCount > 0) Badge { Text("$unreadCount") } }) {
                            Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", modifier = Modifier.size(22.dp))
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showPartnerMenu = true },
                            modifier = Modifier.testTag("partner_more_menu_button")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More rider options")
                        }
                        DropdownMenu(
                            expanded = showPartnerMenu,
                            onDismissRequest = { showPartnerMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("App Language") },
                                leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                                onClick = {
                                    showPartnerMenu = false
                                    showLanguageDialog = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Help & Support") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null) },
                                onClick = {
                                    showPartnerMenu = false
                                    showSupport = true
                                }
                            )
                            HorizontalDivider()
                            DropdownMenuItem(
                                text = { Text("Logout", color = MaterialTheme.colorScheme.error) },
                                leadingIcon = {
                                    Icon(
                                        Icons.AutoMirrored.Rounded.Logout,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = {
                                    showPartnerMenu = false
                                    vm.logoutRoleSession()
                                }
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Rounded.DeliveryDining, contentDescription = "Deliveries") }, label = { Text("Deliveries", maxLines = 1, overflow = TextOverflow.Ellipsis) })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = "Earnings") }, label = { Text("Earnings", maxLines = 1, overflow = TextOverflow.Ellipsis) })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Rounded.Person, contentDescription = "Profile") }, label = { Text("Profile", maxLines = 1, overflow = TextOverflow.Ellipsis) })
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    val unreadSuspiciousAlerts = notifications.filter { !it.read && it.type == "SUSPICIOUS_CANCEL_ALERT" }
                    if (unreadSuspiciousAlerts.isNotEmpty()) {
                        item(key = "partner_suspicious_cancel_alert_banner") {
                            SuspiciousCancelAlertBanner(
                                alerts = unreadSuspiciousAlerts,
                                onAcknowledge = { vm.markNotificationRead(it) },
                                onOpenAll = { showNotifications = true }
                            )
                        }
                    }
                    item {
                        val isOnline = account.online == true
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (isOnline) ZomatoEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surface
                            ),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isOnline) ZomatoEmerald else MaterialTheme.colorScheme.outline
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().testTag("partner_duty_status_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            color = if (isOnline) ZomatoEmerald else MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                if (isOnline) "ONLINE" else "OFFLINE",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isOnline) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            if (isOnline) "Accepting Deliveries" else "Duty Paused",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        if (isOnline) "Receiving orders for PIN ${account.pinCode} & nearby shops"
                                        else "Switch ON to receive live pickup requests",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Switch(
                                    checked = isOnline,
                                    onCheckedChange = { goOnline ->
                                        if (goOnline) {
                                            requireMandatoryLiveGps { vm.togglePartnerOnline(true) }
                                        } else {
                                            vm.togglePartnerOnline(false)
                                        }
                                    },
                                    modifier = Modifier.testTag("partner_online_switch")
                                )
                            }
                        }
                    }
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Mandatory Live Device GPS Enforcement Banner
                            if (!liveLocationReady) {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.error),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("partner_gps_mandatory_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(
                                                Icons.Rounded.GpsOff,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                "Device Live Location (GPS) Mandatory",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                        Text(
                                            if (!hasLocationPerm)
                                                "Allow device location permission so customers and dispatch can track your live delivery route."
                                            else
                                                "Your device GPS/Location service is OFF. Turn ON device Live Location to accept orders or update delivery steps.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            if (!hasLocationPerm) {
                                                Button(
                                                    onClick = { showGpsRationale = true },
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                                    modifier = Modifier.weight(1f).testTag("partner_grant_gps_perm_button")
                                                ) { Text("Allow Location") }
                                            }
                                            if (!isDeviceGpsOn) {
                                                Button(
                                                    onClick = {
                                                        runCatching { context.startActivity(tracker.buildLocationSettingsIntent()) }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                                    modifier = Modifier.weight(1f).testTag("partner_enable_gps_settings_button")
                                                ) { Text("Turn On Device GPS") }
                                            }
                                        }
                                    }
                                }
                            } else if (activeDeliveries.isNotEmpty()) {
                                Surface(
                                    color = ZomatoEmerald.copy(alpha = 0.14f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, ZomatoEmerald.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth().testTag("partner_gps_live_active_banner")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.GpsFixed, contentDescription = null, tint = ZomatoEmerald, modifier = Modifier.size(18.dp))
                                        Text(
                                            "LIVE GPS ON • Streaming live rider location to customer (${"%.4f".format(partnerLat)}, ${"%.4f".format(partnerLng)})",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = ZomatoEmerald
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { requireMandatoryLiveGps { pushLiveGps() } },
                                modifier = Modifier.fillMaxWidth().testTag("partner_broadcast_gps_button")
                            ) {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Broadcast Live GPS Coordinates")
                            }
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
                                            Icons.Rounded.GpsFixed,
                                            contentDescription = null,
                                            tint = if (liveGpsEnabled && liveLocationReady) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (activeDeliveries.isNotEmpty()) "Live GPS Mandatory (Active Delivery)" else "Auto Live GPS Tracking",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                    Switch(
                                        checked = liveGpsEnabled && liveLocationReady,
                                        onCheckedChange = { enable ->
                                            if (!enable && activeDeliveries.isNotEmpty()) {
                                                vm.showMessage("Live GPS cannot be turned OFF while you have an active delivery.", true)
                                            } else if (enable) {
                                                requireMandatoryLiveGps { vm.setLiveGpsTracking(true) }
                                            } else {
                                                vm.setLiveGpsTracking(false)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }

                    item {
                        val overCodLimit = commissionEngine.codLimitAmount > 0 && account.codFloatBalance >= commissionEngine.codLimitAmount
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = if (overCodLimit) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    "COD Cash Float: ${FormatUtils.inr(account.codFloatBalance)} / ${FormatUtils.inr(commissionEngine.codLimitAmount)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (overCodLimit) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    if (overCodLimit)
                                        "COD Limit Reached — Cash orders paused until you deposit collected cash with Admin."
                                    else
                                        "Active Surge: ${commissionEngine.defaultSurgeMultiplier}x • Dispatch Radius: ${deliverySettings.partnerDispatchRadiusKm} km • Goal: ${commissionEngine.streakTargetOrders} orders",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (overCodLimit) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }

                    item { Text("Active Deliveries (${activeDeliveries.size})", style = MaterialTheme.typography.titleMedium) }
                    if (activeDeliveries.isEmpty() && account.online == true && nearbyPickups.isEmpty()) {
                        item {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(Icons.Rounded.Radar, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column {
                                        Text("Searching for Orders...", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(
                                            "Scanning shops within ${deliverySettings.partnerDispatchRadiusKm} km of PIN ${account.pinCode}.",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                }
                            }
                        }
                    }

                    items(activeDeliveries, key = { it.id }) { order ->
                        val dropUnlocked = order.status in listOf("PICKED_UP", "OUT_FOR_DELIVERY", "DELIVERED")
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${order.vendorName} → ${order.customerName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${order.status} • ${order.paymentMethod}", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }

                                OrderStatusTimeline(statusRaw = order.status)

                                if (dropUnlocked) {
                                    Text("Drop Address: ${order.deliveryAddress} (PIN ${order.pinCode})", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                                    Text("Customer Phone: ${order.customerPhone}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                } else {
                                    Text(
                                        "Drop Area: PIN ${order.pinCode} (${order.distanceKm} km) • Full address unlocks after Pickup",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (order.paymentMethod == "COD") {
                                    Text(
                                        "Collect Cash: ${FormatUtils.inr(order.totalAmount)} from customer",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            "Dist: ${order.distanceKm} km • Surge: ${order.surgeMultiplier}x • Tip (100%): ${FormatUtils.inr(order.tipAmount)}",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                        Text(
                                            "Net Rider Payout: ${FormatUtils.inr(order.partnerPayoutAmount)}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = ZomatoEmerald,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                // Step-by-step pickup -> delivery controls & Navigation
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    when {
                                        PartnerPickupMatcher.isPreShopArrivalStatus(order.status) -> {
                                            Button(
                                                onClick = { requireMandatoryLiveGps { vm.partnerAdvanceStep(order, "REACHED_SHOP") } },
                                                modifier = Modifier.fillMaxWidth().testTag("partner_reached_${order.id}")
                                            ) { Text("Arrived at Shop", maxLines = 1, softWrap = false) }
                                        }
                                        order.status == "REACHED_SHOP" -> {
                                            Button(
                                                onClick = { requireMandatoryLiveGps { vm.partnerAdvanceStep(order, "PICKED_UP") } },
                                                modifier = Modifier.fillMaxWidth().testTag("partner_pickup_${order.id}")
                                            ) { Text("Mark Picked Up", maxLines = 1, softWrap = false) }
                                        }
                                        order.status == "PICKED_UP" -> {
                                            Button(
                                                onClick = { requireMandatoryLiveGps { vm.partnerAdvanceStep(order, "OUT_FOR_DELIVERY") } },
                                                modifier = Modifier.fillMaxWidth().testTag("partner_start_delivery_${order.id}")
                                            ) { Text("Start Delivery", maxLines = 1, softWrap = false) }
                                        }
                                        order.status == "OUT_FOR_DELIVERY" -> {
                                            Button(
                                                onClick = { requireMandatoryLiveGps { otpVerifyOrder = order } },
                                                modifier = Modifier.fillMaxWidth().testTag("partner_deliver_${order.id}")
                                            ) {
                                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Verify OTP & Deliver", maxLines = 1, softWrap = false)
                                            }
                                        }
                                    }

                                    if (!dropUnlocked) {
                                        OutlinedButton(
                                            onClick = { openNavigation(order.vendorLat, order.vendorLng, order.vendorName) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Navigate to Shop", maxLines = 1, softWrap = false)
                                        }
                                    } else {
                                        OutlinedButton(
                                            onClick = { openNavigation(order.customerLat, order.customerLng, order.customerName) },
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Navigate to Drop", maxLines = 1, softWrap = false)
                                        }
                                    }
                                }

                                if (order.status == "OUT_FOR_DELIVERY") {
                                    OutlinedButton(
                                        onClick = { requireMandatoryLiveGps { pushLiveGps() } },
                                        modifier = Modifier.fillMaxWidth().testTag("partner_update_live_route_gps_${order.id}")
                                    ) {
                                        Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Update Live Route GPS")
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (OrderChatChannel.isOrderEligibleForFreeChat(order)) {
                                        OutlinedButton(
                                            onClick = {
                                                chatOrder = order
                                                vm.openOrderChat(order.id)
                                            },
                                            modifier = Modifier.weight(1f).testTag("partner_chat_${order.id}")
                                        ) {
                                            Icon(Icons.AutoMirrored.Rounded.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Live Chat")
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = { disputeTarget = order.id to null },
                                        modifier = if (OrderChatChannel.isOrderEligibleForFreeChat(order)) {
                                            Modifier.testTag("partner_dispute_${order.id}")
                                        } else {
                                            Modifier.fillMaxWidth().testTag("partner_dispute_${order.id}")
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Flag, contentDescription = "Flag Payout Dispute", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Dispute")
                                    }
                                }
                            }
                        }
                    }

                    item { Text("Nearby Available Pickups (${nearbyPickups.size})", style = MaterialTheme.typography.titleMedium) }
                    if (account.online != true) {
                        item {
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                                Text("Toggle Online in the top bar to receive order alerts & pickups.", modifier = Modifier.padding(14.dp))
                            }
                        }
                    } else {
                        val overCodLimit = commissionEngine.codLimitAmount > 0 && account.codFloatBalance >= commissionEngine.codLimitAmount
                        items(nearbyPickups, key = { "avail_${it.id}" }) { order ->
                            val codBlocked = order.paymentMethod == "COD" && overCodLimit
                            val pickupDistLabel = PartnerPickupMatcher.formatPickupDistanceLabel(
                                partnerLat = partnerLat,
                                partnerLng = partnerLng,
                                vendorLat = order.vendorLat,
                                vendorLng = order.vendorLng,
                                orderPinCode = order.pinCode,
                                partnerPinCode = account.pinCode,
                                preferredZonePin = account.preferredZonePin
                            )
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${order.vendorName} • $pickupDistLabel", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                        Text(order.paymentMethod, style = MaterialTheme.typography.labelLarge, color = if (order.paymentMethod == "COD") MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
                                    }
                                    Text("Drop Area: PIN ${order.pinCode} (${order.distanceKm} km drop • ${order.surgeMultiplier}x)", style = MaterialTheme.typography.bodySmall)
                                    Text("Earn ${FormatUtils.inr(order.partnerPayoutAmount)} (Tip: ${FormatUtils.inr(order.tipAmount)})", style = MaterialTheme.typography.labelLarge, color = ZomatoEmerald)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = {
                                                sessionDeclinedIds = sessionDeclinedIds + order.id
                                                vm.partnerRejectOrTimeout(order, "Skipped from queue")
                                            },
                                            modifier = Modifier.weight(0.8f)
                                        ) { Text("Decline") }
                                        Button(
                                            onClick = { requireMandatoryLiveGps { vm.partnerAcceptOrder(order) } },
                                            enabled = !codBlocked,
                                            modifier = Modifier.weight(1.2f).testTag("partner_accept_${order.id}")
                                        ) {
                                            Text(
                                                when {
                                                    codBlocked -> "COD Limit Reached"
                                                    !liveLocationReady -> "Turn On GPS to Accept"
                                                    else -> "Accept Order"
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (completedDeliveries.isNotEmpty()) {
                        item { Text("Completed Deliveries (${completedDeliveries.size})", style = MaterialTheme.typography.titleMedium) }
                        items(completedDeliveries.take(10), key = { "done_${it.id}" }) { done ->
                            Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${done.vendorName} • #${done.id.takeLast(6)}", style = MaterialTheme.typography.titleSmall)
                                        Text("OTP Verified • ${done.distanceKm} km", style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = ZomatoEmerald, modifier = Modifier.size(16.dp))
                                        Text(FormatUtils.inr(done.partnerPayoutAmount), style = MaterialTheme.typography.titleSmall, color = ZomatoEmerald, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> PartnerEarningsTab(
                    vm = vm,
                    account = account,
                    commissionEngine = commissionEngine,
                    orders = assignedOrders,
                    withdrawals = withdrawals,
                    transactions = transactions,
                    onFlagDispute = { ordId, txId -> disputeTarget = ordId to txId }
                )

                2 -> PartnerProfileScreenTab(
                    vm = vm,
                    account = account,
                    legalSettings = legalSettings,
                    googleMapsApiKey = mapsConfig.googleMapsApiKey,
                    deliveredEarnings = completedDeliveries.sumOf { it.partnerPayoutAmount },
                    tipsEarned = completedDeliveries.sumOf { it.tipAmount },
                    onOpenEarningsTab = { selectedTab = 1 },
                    onOpenSupport = { showSupport = true }
                )
            }
        }
    }

    // Incoming Order Alert Modal with 30s countdown, sound/vibration & reject reason
    if (incomingOfferOrder != null && otpVerifyOrder == null && chatOrder == null) {
        val overCodLimit = commissionEngine.codLimitAmount > 0 && account.codFloatBalance >= commissionEngine.codLimitAmount
        val codBlocked = incomingOfferOrder.paymentMethod == "COD" && overCodLimit
        IncomingOrderAlertModal(
            order = incomingOfferOrder,
            partnerLat = partnerLat,
            partnerLng = partnerLng,
            timeoutSeconds = deliverySettings.offerTimeoutSeconds,
            codBlocked = codBlocked,
            soundEnabled = account.notificationsEnabled,
            onAccept = {
                OrderAlertRinger.stopRinging()
                requireMandatoryLiveGps {
                    vm.partnerAcceptOrder(incomingOfferOrder)
                }
            },
            onDecline = { reason ->
                OrderAlertRinger.stopRinging()
                sessionDeclinedIds = sessionDeclinedIds + incomingOfferOrder.id
                vm.partnerRejectOrTimeout(incomingOfferOrder, reason)
            },
            onTimeout = {
                OrderAlertRinger.stopRinging()
                sessionDeclinedIds = sessionDeclinedIds + incomingOfferOrder.id
                vm.partnerRejectOrTimeout(incomingOfferOrder, "Timed out")
            }
        )
    }

    otpVerifyOrder?.let { ord ->
        OtpVerificationDialog(
            order = ord,
            onDismiss = { otpVerifyOrder = null },
            onVerifyAndDeliver = { enteredOtp, waitMin ->
                requireMandatoryLiveGps {
                    vm.partnerAdvanceStep(ord, "DELIVERED", enteredOtp, waitMin)
                    otpVerifyOrder = null
                }
            }
        )
    }

    if (showNotifications) {
        NotificationsDialog(
            notifications = notifications,
            onMarkRead = { vm.markNotificationRead(it) },
            onDismiss = { showNotifications = false },
            onDismissItem = { vm.dismissNotification(it) },
            onMarkAllRead = { vm.markAllNotificationsRead() }
        )
    }

    if (showLanguageDialog) {
        IndianLanguagePickerDialog(
            currentLanguageCode = preferredLanguage,
            onSelectLanguage = { vm.setPreferredLanguage(it) },
            onDismiss = { showLanguageDialog = false }
        )
    }

    if (showSosDialog) {
        val activeOrderId = activeDeliveries.firstOrNull()?.id
        IndianSosDialog(
            userName = account.fullName,
            currentLat = partnerLat,
            currentLng = partnerLng,
            pinCode = account.pinCode,
            locality = currentLocality,
            activeOrderId = activeOrderId,
            isLoggedIn = true,
            onAlertSafetyTeam = { vm.triggerSosSafetyAlert(activeOrderId, "Partner Emergency") },
            onDismiss = { showSosDialog = false }
        )
    }

    if (showSupport) {
        HelpSupportDialog(tickets = supportTickets, onSubmitTicket = { s, m -> vm.submitSupportTicket(s, m) }, onDismiss = { showSupport = false })
    }

    disputeTarget?.let { (ordId, txId) ->
        FlagDisputeDialog(
            orderId = ordId,
            ledgerEntryId = txId,
            defaultDisputeType = "MISSING_DISTANCE_PAY",
            disputeTypes = listOf(
                "MISSING_DISTANCE_PAY" to "Missing Distance / Surge Pay",
                "UNCREDITED_TIP" to "Uncredited Customer Tip",
                "CONTESTED_TDS" to "TDS / COD Float Discrepancy"
            ),
            onDismiss = { disputeTarget = null },
            onSubmit = { type, subj, msg ->
                vm.submitSupportTicket(
                    subject = subj,
                    message = msg,
                    orderId = ordId,
                    ledgerEntryId = txId,
                    disputeType = type
                )
                disputeTarget = null
            }
        )
    }

    chatOrder?.let { selectedOrd ->
        val liveOrd = assignedOrders.firstOrNull { it.id == selectedOrd.id } ?: selectedOrd
        OrderChatDialog(
            order = liveOrd,
            viewerRole = "PARTNER",
            messages = activeChatMessages,
            currentAuthUid = activeSessionUid,
            onSendMessage = { channel, text -> vm.sendChatMessage(liveOrd, channel, text) },
            onDismiss = {
                chatOrder = null
                vm.openOrderChat(null)
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PartnerEarningsTab(
    vm: EmoKartViewModel,
    account: Account,
    commissionEngine: CommissionEngineSettings,
    orders: List<Order>,
    withdrawals: List<com.example.model.WithdrawalRequest>,
    transactions: List<com.example.model.LedgerTransaction>,
    onFlagDispute: (orderId: String?, ledgerEntryId: String?) -> Unit
) {
    val deliveredOrders = remember(orders) { orders.filter { it.status == "DELIVERED" } }
    val deliveredEarnings = remember(deliveredOrders) { deliveredOrders.sumOf { it.partnerPayoutAmount } }
    val tipsEarned = remember(deliveredOrders) { deliveredOrders.sumOf { it.tipAmount } }
    val totalCommission = remember(deliveredOrders) { deliveredOrders.sumOf { it.partnerCommissionAmount } }
    val totalTds = remember(deliveredOrders) { deliveredOrders.sumOf { it.riderTdsAmount } }
    val totalIncentives = remember(deliveredOrders) { deliveredOrders.sumOf { it.partnerIncentiveAmount } }
    val committedWithdrawals = remember(withdrawals) {
        withdrawals.filter { it.status != "REJECTED" && it.status != "FAILED" }.sumOf { it.amount }
    }
    val pendingWithdrawals = remember(withdrawals) {
        withdrawals.filter { it.status in listOf("PENDING", "PROCESSING", "APPROVED") }.sumOf { it.amount }
    }
    val totalPaidOut = remember(withdrawals) {
        withdrawals.filter { it.status == "PAID" }.sumOf { it.amount }
    }
    val available = (deliveredEarnings - committedWithdrawals).coerceAtLeast(0.0)
    val minWithdraw = 50.0
    val personalLedger = remember(transactions) {
        transactions.filter { it.type !in setOf("PLATFORM_FEE", "TAX_WITHHOLDING") }
    }

    var withdrawAmount by remember { mutableStateOf("") }
    var upiOrBank by remember(account.payoutUpiOrBank) { mutableStateOf(account.payoutUpiOrBank ?: "") }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth().testTag("partner_wallet_summary_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Partner Wallet & Earnings Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Available to Withdraw: ${FormatUtils.inr(available)}", style = MaterialTheme.typography.headlineSmall, color = ZomatoEmerald, fontWeight = FontWeight.ExtraBold)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Pending Payouts", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(FormatUtils.inr(pendingWithdrawals), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("Total Withdrawn", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(FormatUtils.inr(totalPaidOut), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = ZomatoEmerald)
                            }
                        }
                    }
                    HorizontalDivider()
                    Text(
                        "Net Earned: ${FormatUtils.inr(deliveredEarnings)} • Incentives: ${FormatUtils.inr(totalIncentives)} • Tips (100%): ${FormatUtils.inr(tipsEarned)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "Deductions — Commission: -${FormatUtils.inr(totalCommission)} • TDS: -${FormatUtils.inr(totalTds)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("COD Float Owed: ${FormatUtils.inr(account.codFloatBalance)} / ${FormatUtils.inr(commissionEngine.codLimitAmount)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    Text("Settlement Cycle: ${commissionEngine.partnerSettlementCycle} • Min Withdrawal: ₹50", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().testTag("partner_withdraw_form_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Withdraw Funds (${commissionEngine.partnerSettlementCycle})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text("Min: ₹50", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.25 to "25%", 0.50 to "50%", 1.0 to "100% Max").forEach { (pct, lbl) ->
                            val preset = (available * pct).coerceAtLeast(0.0)
                            FilterChip(
                                selected = false,
                                enabled = available > 0.0,
                                onClick = { withdrawAmount = String.format(java.util.Locale.US, "%.2f", preset) },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = withdrawAmount,
                        onValueChange = { withdrawAmount = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Amount (₹)") },
                        supportingText = {
                            Text(
                                if (available < minWithdraw)
                                    "Minimum withdrawal is ₹50. Complete deliveries to unlock withdrawal."
                                else
                                    "Available balance: ${FormatUtils.inr(available)}"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("partner_withdraw_amount_input")
                    )
                    OutlinedTextField(
                        value = upiOrBank,
                        onValueChange = { upiOrBank = it },
                        label = { Text("UPI ID or Bank Account + IFSC") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("partner_withdraw_upi_input")
                    )
                    Button(
                        onClick = {
                            vm.requestWithdrawal(withdrawAmount.toDoubleOrNull() ?: 0.0, upiOrBank, available)
                            withdrawAmount = ""
                        },
                        enabled = available >= minWithdraw && available > 0.0,
                        modifier = Modifier.fillMaxWidth().testTag("partner_withdraw_submit_button")
                    ) { Text("Request Withdrawal") }
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                Text("Order Earnings Breakdown (${deliveredOrders.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
        if (deliveredOrders.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Complete your first delivery to view itemized Base Pay, Distance Pay, Incentives, Extras, and Net Payout.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(deliveredOrders, key = { "earn_${it.id}" }) { ord ->
                PartnerOrderBreakdownCard(order = ord, onDispute = { onFlagDispute(ord.id, null) })
            }
        }
        item { Text("Withdrawal History (${withdrawals.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (withdrawals.isEmpty()) {
            item {
                Text("No withdrawal requests yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(withdrawals, key = { it.id }) { w ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${FormatUtils.inr(w.amount)} • ${w.settlementCycle ?: commissionEngine.partnerSettlementCycle}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            PayoutStatusBadge(status = w.status)
                        }
                        Text("Account: ${w.upiOrBank}", style = MaterialTheme.typography.bodySmall)
                        if (!w.payoutReference.isNullOrBlank()) {
                            Text("UTR / Ref: ${w.payoutReference}", style = MaterialTheme.typography.labelSmall, color = ZomatoEmerald, fontWeight = FontWeight.SemiBold)
                        }
                        if (!w.adminNote.isNullOrBlank()) {
                            Text("Note: ${w.adminNote}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
        item { Text("Transaction Ledger (${personalLedger.size})", style = MaterialTheme.typography.titleMedium) }
        items(personalLedger, key = { it.id }) { tx ->
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${tx.type} • ${tx.direction}", style = MaterialTheme.typography.titleSmall)
                        Text(tx.description, style = MaterialTheme.typography.bodySmall)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(FormatUtils.inr(tx.amount), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)
                        IconButton(onClick = { onFlagDispute(tx.orderId, tx.id) }) {
                            Icon(Icons.Rounded.Flag, contentDescription = "Flag dispute", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerOrderBreakdownCard(
    order: Order,
    onDispute: () -> Unit
) {
    val hasSnapshotBreakdown = order.partnerGrossPay > 0.0 || order.partnerBasePay > 0.0
    val basePay = if (hasSnapshotBreakdown) order.partnerBasePay else (order.partnerPayoutAmount - order.tipAmount + order.riderTdsAmount + order.partnerCommissionAmount - order.waitingPay).coerceAtLeast(0.0)
    val distancePay = if (hasSnapshotBreakdown) order.partnerDistancePay else 0.0
    val incentivePay = if (hasSnapshotBreakdown) order.partnerIncentiveAmount else 0.0
    val extrasPay = if (hasSnapshotBreakdown) order.partnerExtrasAmount else (order.waitingPay + order.tipAmount)
    val totalDeductions = order.partnerCommissionAmount + order.riderTdsAmount
    val snap = order.partnerPayoutSnapshot

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("partner_order_breakdown_${order.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Order #${order.id.takeLast(6)} • ${order.vendorName}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("${order.distanceKm} km total • ${order.paymentMethod}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(FormatUtils.inr(order.partnerPayoutAmount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ZomatoEmerald)
            }
            HorizontalDivider()
            EarningsRow(
                label = if (snap != null) "Base Pay (first ${snap.baseDistanceThresholdKm} km)" else "Base Pay",
                value = FormatUtils.inr(basePay)
            )
            EarningsRow(
                label = if (order.partnerBillableKm > 0.0) "Distance Pay (${order.partnerBillableKm} billable km)" else "Distance Pay (0 billable km)",
                value = FormatUtils.inr(distancePay)
            )
            EarningsRow(label = "Incentives", value = FormatUtils.inr(incentivePay))
            val extrasSub = buildList {
                if (order.partnerSurgeBonusAmount > 0.0) add("Surge ${FormatUtils.inr(order.partnerSurgeBonusAmount)}")
                if (order.waitingPay > 0.0) add("Wait ${FormatUtils.inr(order.waitingPay)}")
                if (order.tipAmount > 0.0) add("Tip ${FormatUtils.inr(order.tipAmount)}")
            }.joinToString(" + ").ifBlank { "No surge/wait/tip" }
            EarningsRow(label = "Extras ($extrasSub)", value = FormatUtils.inr(extrasPay))
            if (totalDeductions > 0.0) {
                val dedLabel = buildList {
                    if (order.partnerCommissionAmount > 0.0) {
                        add(if (order.partnerCommissionType == "FLAT") "Flat Comm" else "Comm ${order.partnerCommissionPercent}%")
                    }
                    if (order.riderTdsAmount > 0.0) add("TDS")
                }.joinToString(" + ")
                EarningsRow(label = "Deductions ($dedLabel)", value = "-${FormatUtils.inr(totalDeductions)}", isError = true)
            }
            HorizontalDivider()
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Net Payout", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(FormatUtils.inr(order.partnerPayoutAmount), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = ZomatoEmerald)
                    TextButton(onClick = onDispute, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)) {
                        Icon(Icons.Rounded.Flag, contentDescription = "Dispute", modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(4.dp))
                        Text("Dispute", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
private fun EarningsRow(label: String, value: String, isError: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
        )
    }
}
