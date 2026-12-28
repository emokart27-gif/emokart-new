package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestaurantMenu
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.location.LocationTracker
import com.example.model.Account
import com.example.model.CommissionEngineSettings
import com.example.model.DeliverySettings
import com.example.model.Order
import com.example.model.OrderChatChannel
import com.example.model.StoreCategory
import com.example.model.Vendor
import com.example.model.VendorCommissionCalculator
import com.example.model.VendorCommissionConfig
import com.example.model.VendorDashboardMetricsCalculator
import com.example.model.VendorDeliveryPinUtils
import com.example.model.VendorDietaryType
import com.example.model.VendorScheduleUtils
import com.example.notifications.OrderAlertRinger
import com.example.ui.components.DietaryTypeBadge
import com.example.ui.components.VendorMultiPinDeliverySection
import com.example.ui.components.VendorScheduleAndPrepSection
import com.example.ui.components.FlagDisputeDialog
import com.example.ui.components.GoogleAddressAutocompleteField
import com.example.ui.components.HelpSupportDialog
import com.example.ui.components.IndianLanguagePickerDialog
import com.example.ui.components.LanguagePickerIconButton
import com.example.ui.components.LegalDocumentDialog
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.SuspiciousCancelAlertBanner
import com.example.ui.components.OrderChatDialog
import com.example.ui.components.ProductOrVendorImage
import com.example.ui.components.ThemePickerDialog
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.components.VendorDietaryBadge
import com.example.ui.components.VendorIncomingOrderAlertModal
import com.example.ui.theme.ZomatoAmber
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.util.ImageUtils
import com.example.viewmodel.EmoKartViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun VendorPortalScreen(
    vm: EmoKartViewModel,
    account: Account
) {
    val vendors by vm.myVendors.collectAsStateWithLifecycle()
    val vendor = vendors.firstOrNull()
    val products by vm.myVendorProducts.collectAsStateWithLifecycle()
    val orders by vm.vendorOrders.collectAsStateWithLifecycle()
    val transactions by vm.myTransactions.collectAsStateWithLifecycle()
    val withdrawals by vm.myWithdrawals.collectAsStateWithLifecycle()
    val supportTickets by vm.mySupportTickets.collectAsStateWithLifecycle()
    val notifications by vm.myNotifications.collectAsStateWithLifecycle()
    val mapsConfig by vm.mapsConfigSettings.collectAsStateWithLifecycle()
    val deliverySettings by vm.deliverySettings.collectAsStateWithLifecycle()
    val commissionEngine by vm.commissionEngineSettings.collectAsStateWithLifecycle()
    val vendorCommissionConfig by vm.vendorCommissionConfig.collectAsStateWithLifecycle()
    val activeChatMessages by vm.activeChatMessages.collectAsStateWithLifecycle()
    val activeSessionUid by vm.activeSessionUid.collectAsStateWithLifecycle()
    val preferredLanguage by vm.preferredLanguage.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var chatOrder by remember { mutableStateOf<Order?>(null) }
    var showSupport by remember { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var disputeTarget by remember { mutableStateOf<Pair<String?, String?>?>(null) }
    var dismissedIncomingOrderIds by remember { mutableStateOf(setOf<String>()) }
    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    val incomingPlacedOrder = remember(orders, dismissedIncomingOrderIds) {
        orders.firstOrNull { it.status == "PLACED" && it.id !in dismissedIncomingOrderIds }
    }

    DisposableEffect(Unit) {
        onDispose { OrderAlertRinger.stopRinging() }
    }

    if (selectedTab != 0) BackHandler { selectedTab = 0 }

    val lifecycleStatus = vendor?.effectiveLifecycleStatus()
        ?: if (account.blocked) "SUSPENDED" else if (account.approved) "ACTIVE" else "PENDING_APPROVAL"

    if (lifecycleStatus != "ACTIVE" || !account.approved || account.blocked || (vendor != null && (!vendor.approved || vendor.blocked))) {
        val isRejected = lifecycleStatus == "REJECTED"
        val isSuspended = lifecycleStatus == "SUSPENDED" || account.blocked || vendor?.blocked == true
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isRejected || isSuspended) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
                )
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(
                        if (isRejected || isSuspended) Icons.Rounded.Block else Icons.Rounded.HourglassTop,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = if (isRejected || isSuspended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
                    )
                    Text(
                        when {
                            isRejected -> "Vendor Application Rejected"
                            isSuspended -> "Store Suspended by Admin"
                            else -> "Store Pending Admin Approval"
                        },
                        style = MaterialTheme.typography.headlineSmall
                    )
                    Text(
                        when {
                            isRejected -> "Your application for ${vendor?.shopName ?: account.fullName} was rejected.${vendor?.rejectionReason?.let { "\nReason: $it" } ?: ""}"
                            isSuspended -> "Your store (${vendor?.shopName ?: account.fullName}) is temporarily suspended by Platform Admin.${vendor?.complianceNotes?.let { "\nNote: $it" } ?: ""}"
                            else -> "Your Vendor account (${account.fullName}) is waiting for Admin verification. Once approved, your store and approved dishes will go live in PIN ${account.pinCode}."
                        },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(onClick = { vm.logoutRoleSession() }) {
                        Text("Back to Portal Login")
                    }
                }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!vendor?.logoData.isNullOrBlank()) {
                        ProductOrVendorImage(
                            vendor.logoData,
                            vendor.category,
                            vendor.shopName,
                            Modifier.size(40.dp).clip(CircleShape)
                        )
                    } else {
                        Image(
                            painter = painterResource(id = R.drawable.ic_aaharee_logo),
                            contentDescription = "Aaharee Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(40.dp).clip(CircleShape)
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        val effectiveRule = remember(vendor, vendorCommissionConfig) {
                            vendor?.let { VendorCommissionCalculator.resolveRule(it, vendorCommissionConfig) }
                        }
                        val ruleLabel = when (effectiveRule?.model) {
                            "FLAT" -> "${FormatUtils.inr(effectiveRule.flatFeePerOrder)}/ord"
                            "HYBRID" -> "${effectiveRule.commissionPercent}%+${FormatUtils.inr(effectiveRule.flatFeePerOrder)}"
                            else -> "${effectiveRule?.commissionPercent ?: vendor?.commissionRate ?: 12.0}%"
                        }
                        val pinCount = vendor?.effectiveServicePinCodes()?.size ?: 1
                        val pinSummary = if (pinCount > 1) {
                            "PIN ${vendor?.pinCode ?: account.pinCode} (+${pinCount - 1} areas)"
                        } else {
                            "PIN ${vendor?.pinCode ?: account.pinCode}"
                        }
                        Text(
                            text = vendor?.shopName?.ifBlank { account.fullName } ?: account.fullName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Vendor • Comm $ruleLabel (${if (effectiveRule?.isCustomOverride == true) "Custom" else "Global"}) • $pinSummary",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    IconButton(onClick = { showNotifications = true }, modifier = Modifier.testTag("vendor_notifications_button")) {
                        BadgedBox(badge = { if (unreadCount > 0) Badge { Text("$unreadCount") } }) {
                            Icon(Icons.Rounded.Notifications, contentDescription = "Notifications")
                        }
                    }
                    Box {
                        IconButton(
                            onClick = { showMoreMenu = true },
                            modifier = Modifier.testTag("vendor_more_menu_button")
                        ) {
                            Icon(Icons.Rounded.MoreVert, contentDescription = "More vendor options")
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Theme (${themeMode.label})") },
                                leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showThemePicker = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("App Language") },
                                leadingIcon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
                                    showLanguagePicker = true
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Help & Support") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null) },
                                onClick = {
                                    showMoreMenu = false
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
                                    showMoreMenu = false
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
                NavigationBarItem(selected = selectedTab == 0, onClick = { selectedTab = 0 }, icon = { Icon(Icons.Rounded.Dashboard, contentDescription = "Dashboard") }, label = { Text("Dashboard", maxLines = 1, overflow = TextOverflow.Ellipsis) })
                NavigationBarItem(selected = selectedTab == 1, onClick = { selectedTab = 1 }, icon = { Icon(Icons.Rounded.RestaurantMenu, contentDescription = "Menu") }, label = { Text("Menu", maxLines = 1, overflow = TextOverflow.Ellipsis) })
                NavigationBarItem(selected = selectedTab == 2, onClick = { selectedTab = 2 }, icon = { Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = "Payouts") }, label = { Text("Payouts", maxLines = 1, overflow = TextOverflow.Ellipsis) })
                NavigationBarItem(selected = selectedTab == 3, onClick = { selectedTab = 3 }, icon = { Icon(Icons.Rounded.Storefront, contentDescription = "Profile") }, label = { Text("Profile", maxLines = 1, overflow = TextOverflow.Ellipsis) })
            }
        }
    ) { innerPadding ->
        val unreadSuspiciousAlerts = remember(notifications) {
            notifications.filter { !it.read && it.type == "SUSPICIOUS_CANCEL_ALERT" }
        }
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (unreadSuspiciousAlerts.isNotEmpty()) {
                SuspiciousCancelAlertBanner(
                    alerts = unreadSuspiciousAlerts,
                    onAcknowledge = { vm.markNotificationRead(it) },
                    onOpenAll = { showNotifications = true },
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
            }
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> VendorDashboardQueueTab(
                    vm = vm,
                    vendor = vendor,
                    orders = orders,
                    withdrawals = withdrawals,
                    defaultPackagingCharge = deliverySettings.defaultPackagingCharge,
                    onOpenChat = { order ->
                        if (OrderChatChannel.isOrderEligibleForFreeChat(order)) {
                            chatOrder = order
                            vm.openOrderChat(order.id)
                        } else {
                            vm.showMessage(OrderChatChannel.ineligibleReasonFor(order), true)
                        }
                    },
                    onFlagDispute = { ordId -> disputeTarget = ordId to null }
                )

                1 -> VendorMenuAndInventoryTab(vm = vm, vendor = vendor, products = products)

                2 -> VendorEarningsTab(
                    vm = vm,
                    account = account,
                    vendor = vendor,
                    vendorCommissionConfig = vendorCommissionConfig,
                    commissionEngine = commissionEngine,
                    orders = orders,
                    transactions = transactions,
                    withdrawals = withdrawals,
                    onFlagDispute = { ordId, txId -> disputeTarget = ordId to txId }
                )

                3 -> VendorStoreProfileTab(
                    vm = vm,
                    account = account,
                    vendor = vendor,
                    deliverySettings = deliverySettings,
                    googleMapsApiKey = mapsConfig.googleMapsApiKey,
                    onOpenSupport = { showSupport = true }
                )
            }
            }
        }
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

    if (showThemePicker) {
        ThemePickerDialog(
            selectedMode = themeMode,
            onSelectMode = { vm.setThemeMode(it) },
            onDismiss = { showThemePicker = false }
        )
    }

    if (showLanguagePicker) {
        IndianLanguagePickerDialog(
            currentLanguageCode = preferredLanguage,
            onSelectLanguage = { vm.setPreferredLanguage(it) },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showSupport) {
        HelpSupportDialog(tickets = supportTickets, onSubmitTicket = { s, m -> vm.submitSupportTicket(s, m) }, onDismiss = { showSupport = false })
    }

    disputeTarget?.let { (ordId, txId) ->
        FlagDisputeDialog(
            orderId = ordId,
            ledgerEntryId = txId,
            defaultDisputeType = "CONTESTED_DEDUCTION",
            disputeTypes = listOf(
                "CONTESTED_DEDUCTION" to "Commission / Tax Deduction",
                "REFUND_DISPUTE" to "Contested Refund Clawback",
                "MISSING_PAYOUT" to "Settlement Discrepancy"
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
        val liveOrd = orders.firstOrNull { it.id == selectedOrd.id } ?: selectedOrd
        OrderChatDialog(
            order = liveOrd,
            viewerRole = "VENDOR",
            messages = activeChatMessages,
            currentAuthUid = activeSessionUid,
            onSendMessage = { channel, text -> vm.sendChatMessage(liveOrd, channel, text) },
            onDismiss = {
                chatOrder = null
                vm.openOrderChat(null)
            }
        )
    }

    if (incomingPlacedOrder != null && chatOrder == null) {
        VendorIncomingOrderAlertModal(
            order = incomingPlacedOrder,
            soundEnabled = account.notificationsEnabled,
            defaultPrepMinutes = vendor?.defaultPrepTimeMinutes ?: VendorScheduleUtils.DEFAULT_PREP_MINUTES,
            onAccept = { prepMinutes ->
                OrderAlertRinger.stopRinging()
                dismissedIncomingOrderIds = dismissedIncomingOrderIds + incomingPlacedOrder.id
                vm.vendorAdvanceOrder(incomingPlacedOrder, "ACCEPTED", prepMinutes)
            },
            onReject = {
                OrderAlertRinger.stopRinging()
                dismissedIncomingOrderIds = dismissedIncomingOrderIds + incomingPlacedOrder.id
                vm.vendorAdvanceOrder(incomingPlacedOrder, "CANCELLED")
            },
            onDismissToQueue = {
                OrderAlertRinger.stopRinging()
                dismissedIncomingOrderIds = dismissedIncomingOrderIds + incomingPlacedOrder.id
            }
        )
    }
}


@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VendorEarningsTab(
    vm: EmoKartViewModel,
    account: Account,
    vendor: Vendor?,
    vendorCommissionConfig: VendorCommissionConfig,
    commissionEngine: CommissionEngineSettings,
    orders: List<Order>,
    transactions: List<com.example.model.LedgerTransaction>,
    withdrawals: List<com.example.model.WithdrawalRequest>,
    onFlagDispute: (orderId: String?, ledgerEntryId: String?) -> Unit
) {
    val activeRule = remember(vendor, vendorCommissionConfig) {
        if (vendor != null) {
            VendorCommissionCalculator.resolveRule(vendor, vendorCommissionConfig)
        } else {
            VendorCommissionCalculator.resolveRule(
                Vendor(useGlobalCommission = true),
                vendorCommissionConfig
            )
        }
    }
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.getDefault()) }

    val deliveredOrders = remember(orders) { orders.filter { it.status == "DELIVERED" } }
    val grossSales = remember(deliveredOrders) { deliveredOrders.sumOf { it.subtotal + it.packagingFee } }
    val totalComm = remember(deliveredOrders) { deliveredOrders.sumOf { it.commissionAmount } }
    val totalTaxes = remember(deliveredOrders) { deliveredOrders.sumOf { it.gstAmount + it.tcsAmount + it.vendorTdsAmount } }
    val totalRefunds = remember(deliveredOrders) { deliveredOrders.sumOf { it.vendorRefundAmount } }
    val deliveredNet = remember(deliveredOrders) { deliveredOrders.sumOf { it.vendorNetAmount } }

    val committedWithdrawals = remember(withdrawals) {
        withdrawals.filter { it.status != "REJECTED" && it.status != "FAILED" }.sumOf { it.amount }
    }
    val pendingWithdrawals = remember(withdrawals) {
        withdrawals.filter { it.status in listOf("PENDING", "PROCESSING", "APPROVED") }.sumOf { it.amount }
    }
    val totalPaidOut = remember(withdrawals) {
        withdrawals.filter { it.status == "PAID" }.sumOf { it.amount }
    }
    val available = (deliveredNet - committedWithdrawals).coerceAtLeast(0.0)
    val minThreshold = activeRule.minPayoutThreshold

    var withdrawAmount by remember { mutableStateOf("") }
    var upiOrBank by remember(account.payoutUpiOrBank, vendor?.payoutUpiOrBank) {
        mutableStateOf(account.payoutUpiOrBank?.takeIf { it.isNotBlank() } ?: vendor?.payoutUpiOrBank.orEmpty())
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Read-Only Active Commission Rate & Payout Schedule Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().testTag("vendor_active_commission_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Active Commission & Payout Terms",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            color = if (activeRule.isCustomOverride) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                if (activeRule.isCustomOverride) "Custom Override" else "Global Default",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (activeRule.isCustomOverride) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    val rateSummary = when (activeRule.model) {
                        "FLAT" -> "Flat ${FormatUtils.inr(activeRule.flatFeePerOrder)} per order"
                        "HYBRID" -> "${activeRule.commissionPercent}% + ${FormatUtils.inr(activeRule.flatFeePerOrder)} flat per order"
                        else -> "${activeRule.commissionPercent}% of ${if (activeRule.calculationBase == "GROSS_ORDER_VALUE") "Gross Order Value" else "Item Subtotal"}"
                    }
                    Text(
                        rateSummary,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "Payout Schedule: ${activeRule.payoutCycle} • Min Payout Threshold: ${FormatUtils.inr(minThreshold)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Calculation Base: ${if (activeRule.calculationBase == "GROSS_ORDER_VALUE") "Gross Order Value" else "Item Subtotal"} • GST on Comm: ${commissionEngine.gstOnCommissionPercent}% • TCS: ${commissionEngine.tcsPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (activeRule.effectiveFromMillis != null || activeRule.effectiveToMillis != null) {
                        val fromTxt = activeRule.effectiveFromMillis?.let { dateFmt.format(Date(it)) } ?: "Immediate"
                        val toTxt = activeRule.effectiveToMillis?.let { dateFmt.format(Date(it)) } ?: "Ongoing"
                        Text(
                            "Effective Window: $fromTxt → $toTxt (Read-Only • Admin Managed)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    } else {
                        Text(
                            "Read-Only • Rate is locked onto each order at placement time.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 2. Vendor Wallet & Tax Summary Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                modifier = Modifier.fillMaxWidth().testTag("vendor_wallet_summary_card")
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Vendor Wallet & Earnings Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Available to Withdraw: ${FormatUtils.inr(available)}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ZomatoEmerald,
                        fontWeight = FontWeight.ExtraBold
                    )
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
                        "Gross Sales: ${FormatUtils.inr(grossSales)} • Commission: -${FormatUtils.inr(totalComm)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        "GST/TCS/TDS: -${FormatUtils.inr(totalTaxes)}${if (totalRefunds > 0) " • Refunds: -${FormatUtils.inr(totalRefunds)}" else ""} • Lifetime Net: ${FormatUtils.inr(deliveredNet)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    val ctx = LocalContext.current
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                val csv = VendorDashboardMetricsCalculator.buildVendorStatementCsv(vendor, orders, withdrawals)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/csv"
                                    putExtra(Intent.EXTRA_SUBJECT, "Aaharee Statement - ${vendor?.shopName ?: account.fullName}")
                                    putExtra(Intent.EXTRA_TEXT, csv)
                                }
                                runCatching {
                                    ctx.startActivity(Intent.createChooser(sendIntent, "Export Payout Statement (CSV)"))
                                }.onFailure {
                                    vm.showMessage("No export app found. Use Copy CSV instead.", true)
                                }
                            },
                            modifier = Modifier.weight(1f).testTag("vendor_export_statement_button")
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export CSV", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(
                            onClick = {
                                val csv = VendorDashboardMetricsCalculator.buildVendorStatementCsv(vendor, orders, withdrawals)
                                val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                cm?.setPrimaryClip(ClipData.newPlainText("Aaharee Payout Statement", csv))
                                vm.showMessage("CSV payout statement copied to clipboard!")
                            },
                            modifier = Modifier.testTag("vendor_copy_statement_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy CSV", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Copy CSV", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // 3. Withdrawal Request Form
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth().testTag("vendor_withdraw_form_card")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Request Withdrawal (${activeRule.payoutCycle})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text("Min: ${FormatUtils.inr(minThreshold)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary, maxLines = 1, softWrap = false)
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.25 to "25%", 0.50 to "50%", 1.0 to "100% Max").forEach { (pct, lbl) ->
                            val preset = (available * pct).coerceAtLeast(0.0)
                            FilterChip(
                                selected = false,
                                enabled = available > 0.0,
                                onClick = { withdrawAmount = String.format(Locale.US, "%.2f", preset) },
                                label = { Text(lbl) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = withdrawAmount,
                        onValueChange = { withdrawAmount = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Withdrawal Amount (₹)") },
                        supportingText = {
                            Text(
                                if (available < minThreshold)
                                    "Minimum withdrawal is ${FormatUtils.inr(minThreshold)}. Keep delivering orders to unlock payout."
                                else
                                    "Available balance: ${FormatUtils.inr(available)}"
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vendor_withdraw_amount_input")
                    )
                    OutlinedTextField(
                        value = upiOrBank,
                        onValueChange = { upiOrBank = it },
                        label = { Text("UPI ID or Bank Account + IFSC") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vendor_withdraw_upi_input")
                    )
                    Button(
                        onClick = {
                            vm.requestWithdrawal(withdrawAmount.toDoubleOrNull() ?: 0.0, upiOrBank, available)
                            withdrawAmount = ""
                        },
                        enabled = available >= minThreshold && available > 0.0,
                        modifier = Modifier.fillMaxWidth().testTag("vendor_withdraw_submit_button")
                    ) { Text("Request Payout") }
                }
            }
        }

        // 4. Per-Order Earnings Breakdown
        item {
            Text("Per-Order Earnings Breakdown (${deliveredOrders.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
        if (deliveredOrders.isEmpty()) {
            item {
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Delivered orders will show itemized Gross/Subtotal, Commission deduction, Taxes, Refunds, and Net Payout here.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(deliveredOrders, key = { "vend_ord_${it.id}" }) { ord ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "Order #${ord.id.takeLast(6)} • ${ord.customerName}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(FormatUtils.inr(ord.vendorNetAmount), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, color = ZomatoEmerald, maxLines = 1, softWrap = false)
                        }
                        val commTag = when (ord.vendorCommissionModel) {
                            "FLAT" -> "Flat ${FormatUtils.inr(ord.vendorFlatCommissionFee)}"
                            "HYBRID" -> "${ord.commissionPercent}% + ${FormatUtils.inr(ord.vendorFlatCommissionFee)}"
                            else -> "${ord.commissionPercent}%"
                        }
                        Text(
                            "Subtotal: ${FormatUtils.inr(ord.subtotal)} • Packaging: ${FormatUtils.inr(ord.packagingFee)} • Rule: ${if (ord.vendorUsedCustomOverride) "Custom" else "Global"} ($commTag)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Platform Commission: -${FormatUtils.inr(ord.commissionAmount)} • Taxes (GST/TCS/TDS): -${FormatUtils.inr(ord.gstAmount + ord.tcsAmount + ord.vendorTdsAmount)}${if (ord.vendorRefundAmount > 0) " • Refund: -${FormatUtils.inr(ord.vendorRefundAmount)}" else ""}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onFlagDispute(ord.id, null) }) {
                                Icon(Icons.Rounded.Flag, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Flag Deduction")
                            }
                        }
                    }
                }
            }
        }

        // 5. Payout & Withdrawal History
        item { Text("Payout & Withdrawal History (${withdrawals.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        if (withdrawals.isEmpty()) {
            item {
                Text("No withdrawal requests yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            items(withdrawals, key = { it.id }) { w ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "${FormatUtils.inr(w.amount)} • ${w.settlementCycle ?: activeRule.payoutCycle}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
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

        // 6. Transaction Ledger
        item { Text("Transaction Ledger (${transactions.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(transactions, key = { it.id }) { tx ->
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun VendorStoreProfileTab(
    vm: EmoKartViewModel,
    account: Account,
    vendor: Vendor?,
    deliverySettings: DeliverySettings,
    googleMapsApiKey: String,
    onOpenSupport: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tracker = remember(context) { LocationTracker(context) }

    val dynamicCategories by vm.activeCategories.collectAsStateWithLifecycle()
    val categoryOptions = remember(dynamicCategories) {
        if (dynamicCategories.isNotEmpty()) {
            dynamicCategories.sortedBy { it.sortOrder }.map { it.code to it.name }
        } else {
            StoreCategory.entries.map { it.name to it.label }
        }
    }

    var shopName by remember(vendor) { mutableStateOf(vendor?.shopName ?: account.fullName) }
    var selectedCategories by remember(vendor) { mutableStateOf((vendor?.effectiveCategories() ?: listOf("FOOD")).toSet()) }
    var dietaryType by remember(vendor) { mutableStateOf(vendor?.dietaryType ?: "BOTH") }
    var cuisineTagsCsv by remember(vendor) { mutableStateOf(vendor?.cuisineTags?.joinToString(", ").orEmpty()) }
    var fssaiLicense by remember(vendor) { mutableStateOf(vendor?.fssaiLicenseNumber.orEmpty()) }
    var payoutUpiOrBank by remember(vendor, account.payoutUpiOrBank) {
        mutableStateOf(vendor?.payoutUpiOrBank?.takeIf { it.isNotBlank() } ?: account.payoutUpiOrBank.orEmpty())
    }
    var operatingHours by remember(vendor) { mutableStateOf(vendor?.operatingHours ?: "09:00 AM - 11:00 PM") }
    var autoScheduleEnabled by remember(vendor) { mutableStateOf(vendor?.autoScheduleEnabled ?: false) }
    var openingTimeMinutes by remember(vendor) {
        mutableIntStateOf(vendor?.openingTimeMinutes ?: VendorScheduleUtils.DEFAULT_OPENING_MINUTES)
    }
    var closingTimeMinutes by remember(vendor) {
        mutableIntStateOf(vendor?.closingTimeMinutes ?: VendorScheduleUtils.DEFAULT_CLOSING_MINUTES)
    }
    var openDaysOfWeek by remember(vendor) {
        mutableStateOf(vendor?.effectiveOpenDays() ?: VendorScheduleUtils.ALL_DAYS)
    }
    var deliveryRadiusText by remember(vendor) { mutableStateOf((vendor?.deliveryRadiusKm ?: 8.0).toString()) }
    var defaultPrepMinutes by remember(vendor) {
        mutableIntStateOf(vendor?.defaultPrepTimeMinutes ?: VendorScheduleUtils.DEFAULT_PREP_MINUTES)
    }
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    var pinCode by remember(vendor) { mutableStateOf(vendor?.pinCode ?: account.pinCode) }
    var lastAutoPin by remember(vendor) { mutableStateOf(vendor?.pinCode ?: account.pinCode) }
    var deliveryPinList by remember(vendor) {
        mutableStateOf(
            vendor?.effectiveServicePinCodes()
                ?: VendorDeliveryPinUtils.mergeDeliveryPins(account.pinCode, emptyList())
        )
    }
    var gpsActionAddsDeliveryPin by remember { mutableStateOf(false) }
    var locality by remember(vendor) { mutableStateOf(vendor?.locality ?: (account.address ?: "")) }
    var minOrderText by remember(vendor) { mutableStateOf((vendor?.minOrderAmount ?: 0.0).toString()) }
    var packagingText by remember(vendor) { mutableStateOf((vendor?.packagingFee ?: 0.0).toString()) }
    var active by remember(vendor) { mutableStateOf(vendor?.active ?: true) }
    var ordersPaused by remember(vendor) { mutableStateOf(vendor?.ordersPaused ?: false) }
    var pauseReason by remember(vendor) { mutableStateOf(vendor?.pauseReason.orEmpty()) }
    var storeImageBase64 by remember(vendor) { mutableStateOf(vendor?.imageData) }
    var storeLogoBase64 by remember(vendor) { mutableStateOf(vendor?.logoData) }
    var confirmDelete by remember { mutableStateOf(false) }
    var showGpsRationale by remember { mutableStateOf(false) }
    var legalDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    val legalSettings by vm.legalSettings.collectAsStateWithLifecycle()

    val isAdminLocked = vendor?.isAdminOverrideLocked() == true

    LaunchedEffect(pinCode) {
        if (pinCode.length == 6 && pinCode.all(Char::isDigit) && pinCode != lastAutoPin) {
            tracker.lookupLocationFromPin(pinCode)
                .onSuccess { loc ->
                    lastAutoPin = loc.pinCode
                    locality = loc.fullAddress.take(200)
                    vm.applyDetectedLocation(loc)
                }
        }
    }

    val bannerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            storeImageBase64 = ImageUtils.encodeUriToBase64(context, it)
            vm.showMessage("Store banner image selected!")
        }
    }

    val logoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let {
            storeLogoBase64 = ImageUtils.encodeUriToBase64(context, it)
            vm.showMessage("Restaurant logo selected!")
        }
    }

    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true || perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true) {
            scope.launch {
                tracker.detectCurrentLocation().onSuccess { loc ->
                    if (gpsActionAddsDeliveryPin) {
                        gpsActionAddsDeliveryPin = false
                        if (VendorDeliveryPinUtils.isValidPin(loc.pinCode)) {
                            deliveryPinList = VendorDeliveryPinUtils.mergeDeliveryPins(pinCode, deliveryPinList + loc.pinCode)
                            vm.showMessage("Added GPS delivery PIN ${loc.pinCode}!")
                        } else {
                            vm.showMessage("Could not detect a 6-digit PIN from GPS. Please enter it manually.", true)
                        }
                    } else {
                        lastAutoPin = loc.pinCode
                        pinCode = loc.pinCode
                        deliveryPinList = VendorDeliveryPinUtils.mergeDeliveryPins(loc.pinCode, deliveryPinList)
                        locality = loc.locality
                        vm.applyDetectedLocation(loc)
                    }
                }
            }
        } else {
            gpsActionAddsDeliveryPin = false
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Restaurant Identity & Storefront", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        VendorDietaryBadge(dietaryType = dietaryType)
                    }

                    // Banner + Logo Visual Header
                    ProductOrVendorImage(
                        storeImageBase64,
                        selectedCategories.firstOrNull() ?: "FOOD",
                        shopName,
                        Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(14.dp))
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProductOrVendorImage(
                            storeLogoBase64,
                            selectedCategories.firstOrNull() ?: "FOOD",
                            shopName,
                            Modifier.size(56.dp).clip(CircleShape)
                        )
                        OutlinedButton(
                            onClick = { logoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f).testTag("vendor_pick_store_logo")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (storeLogoBase64 == null) "Upload Logo" else "Logo ✓")
                        }
                        OutlinedButton(
                            onClick = { bannerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            modifier = Modifier.weight(1f).testTag("vendor_pick_store_image")
                        ) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (storeImageBase64 == null) "Banner" else "Banner ✓")
                        }
                    }

                    OutlinedTextField(
                        value = shopName,
                        onValueChange = { shopName = it },
                        label = { Text("Brand / Restaurant Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vendor_profile_shop_name")
                    )

                    OutlinedTextField(
                        value = cuisineTagsCsv,
                        onValueChange = { cuisineTagsCsv = it },
                        label = { Text("Cuisine Tags (comma-separated, e.g. North Indian, Biryani, Chinese)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vendor_profile_cuisine_tags")
                    )
                    val parsedCuisines = cuisineTagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() }.distinct()
                    if (parsedCuisines.isNotEmpty()) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            parsedCuisines.forEach { tag ->
                                Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = RoundedCornerShape(999.dp)) {
                                    Text(tag, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp))
                                }
                            }
                        }
                    }

                    Text("Store Categories (Multi-select):", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        categoryOptions.forEach { (code, label) ->
                            val isSel = code in selectedCategories
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    selectedCategories = if (isSel && selectedCategories.size > 1) selectedCategories - code else selectedCategories + code
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Dietary Classification:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VendorDietaryType.entries.forEach { dtype ->
                            FilterChip(
                                selected = dietaryType == dtype.name,
                                onClick = { dietaryType = dtype.name },
                                leadingIcon = {
                                    if (dtype != VendorDietaryType.BOTH) {
                                        DietaryTypeBadge(foodType = if (dtype == VendorDietaryType.NON_VEG) "NON_VEG" else "VEG")
                                    }
                                },
                                label = { Text(dtype.label) }
                            )
                        }
                    }

                    // Compliance & Payout Details
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Compliance & Bank / Payout Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Surface(
                            color = if (vendor?.fssaiVerified == true) ZomatoEmerald.copy(alpha = 0.16f) else MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.VerifiedUser,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = if (vendor?.fssaiVerified == true) ZomatoEmerald else ZomatoAmber
                                )
                                Text(
                                    if (vendor?.fssaiVerified == true) "Admin Verified" else "Pending Admin Verification",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = fssaiLicense,
                        onValueChange = { fssaiLicense = it },
                        label = { Text("FSSAI / Business License Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vendor_profile_fssai")
                    )
                    OutlinedTextField(
                        value = payoutUpiOrBank,
                        onValueChange = { payoutUpiOrBank = it },
                        label = { Text("Bank Account + IFSC or Settlement UPI ID") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vendor_profile_payout_bank")
                    )

                    // Operations: Auto Schedule, Weekly Open/Close Days, Prep Time, Radius, Location
                    HorizontalDivider()
                    Text("Store Schedule, Prep Time & Delivery Zone", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    VendorScheduleAndPrepSection(
                        autoScheduleEnabled = autoScheduleEnabled,
                        onAutoScheduleEnabledChange = { autoScheduleEnabled = it },
                        openingTimeMinutes = openingTimeMinutes,
                        onOpeningTimeChange = { openingTimeMinutes = it },
                        closingTimeMinutes = closingTimeMinutes,
                        onClosingTimeChange = { closingTimeMinutes = it },
                        openDaysOfWeek = openDaysOfWeek,
                        onOpenDaysChange = { openDaysOfWeek = it },
                        prepTimeMinutes = defaultPrepMinutes,
                        onPrepTimeMinutesChange = { defaultPrepMinutes = it },
                        nowMillis = nowMillis
                    )
                    if (!autoScheduleEnabled) {
                        OutlinedTextField(
                            value = operatingHours,
                            onValueChange = { operatingHours = it },
                            label = { Text("Display Operating Hours Note (e.g. 09:00 AM - 11:00 PM)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("vendor_profile_hours")
                        )
                    }
                    OutlinedTextField(
                        value = deliveryRadiusText,
                        onValueChange = { deliveryRadiusText = it.filter { c -> c.isDigit() || c == '.' } },
                        label = { Text("Delivery Radius (km)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vendor_profile_radius")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = pinCode,
                            onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinCode = it },
                            label = { Text("Primary PIN (auto-fetches)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedButton(onClick = {
                            gpsActionAddsDeliveryPin = false
                            if (tracker.hasLocationPermission()) {
                                scope.launch {
                                    tracker.detectCurrentLocation().onSuccess { loc ->
                                        if (loc.pinCode.length == 6 && loc.pinCode.all(Char::isDigit)) {
                                            lastAutoPin = loc.pinCode
                                            pinCode = loc.pinCode
                                            deliveryPinList = VendorDeliveryPinUtils.mergeDeliveryPins(loc.pinCode, deliveryPinList)
                                        }
                                        locality = loc.fullAddress.take(200)
                                        vm.applyDetectedLocation(loc)
                                    }
                                }
                            } else showGpsRationale = true
                        }) {
                            Icon(Icons.Rounded.GpsFixed, contentDescription = "GPS", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("GPS")
                        }
                    }
                    VendorMultiPinDeliverySection(
                        primaryPin = pinCode,
                        deliveryPins = deliveryPinList,
                        onDeliveryPinsChange = { deliveryPinList = it },
                        onRequestAddCurrentGpsPin = {
                            if (tracker.hasLocationPermission()) {
                                scope.launch {
                                    tracker.detectCurrentLocation().onSuccess { loc ->
                                        if (VendorDeliveryPinUtils.isValidPin(loc.pinCode)) {
                                            deliveryPinList = VendorDeliveryPinUtils.mergeDeliveryPins(pinCode, deliveryPinList + loc.pinCode)
                                            vm.showMessage("Added GPS delivery PIN ${loc.pinCode}!")
                                        } else {
                                            vm.showMessage("Could not detect a 6-digit PIN from GPS. Please enter it manually.", true)
                                        }
                                    }.onFailure {
                                        vm.showMessage(it.localizedMessage ?: "Enable GPS to detect current PIN.", true)
                                    }
                                }
                            } else {
                                gpsActionAddsDeliveryPin = true
                                showGpsRationale = true
                            }
                        },
                        testTagPrefix = "vendor_profile_multi_pin"
                    )
                    GoogleAddressAutocompleteField(
                        value = locality,
                        onValueChange = { locality = it.take(200) },
                        googleMapsApiKey = googleMapsApiKey,
                        label = "Store Locality / Address (Google suggestions)",
                        onSuggestionSelected = { resolved ->
                            if (resolved.pinCode.length == 6 && resolved.pinCode.all(Char::isDigit)) {
                                lastAutoPin = resolved.pinCode
                                pinCode = resolved.pinCode
                            }
                            locality = resolved.fullAddress.take(200)
                            vm.applyDetectedLocation(resolved)
                        },
                        testTag = "vendor_address_autocomplete"
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = minOrderText,
                            onValueChange = { minOrderText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Shop Min Order (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("vendor_min_order_input")
                        )
                        OutlinedTextField(
                            value = packagingText,
                            onValueChange = { packagingText = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Packaging Charges (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("vendor_packaging_fee_input")
                        )
                    }
                    Text(
                        if (deliverySettings.enableShopWiseMinOrder)
                            "Shop-wise Minimum Order is ON • Tier: ${vendor?.merchantTier ?: "STANDARD"}"
                        else
                            "Global Min Order (${FormatUtils.inr(deliverySettings.globalMinOrderAmount)}) is active • Tier: ${vendor?.merchantTier ?: "STANDARD"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    HorizontalDivider()
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (isAdminLocked) Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.error)
                                Text("Store Open & Accepting Orders", fontWeight = FontWeight.SemiBold)
                            }
                            if (isAdminLocked) {
                                Text(
                                    "Locked by Admin (${vendor.adminStatusOverride})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                        Switch(
                            checked = active,
                            enabled = !isAdminLocked,
                            onCheckedChange = { active = it },
                            modifier = Modifier.testTag("vendor_profile_open_switch")
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Pause Orders (Rush Hour)", fontWeight = FontWeight.SemiBold)
                            Text("Temporarily pause new incoming orders", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = ordersPaused,
                            onCheckedChange = { ordersPaused = it },
                            modifier = Modifier.testTag("vendor_profile_pause_switch")
                        )
                    }
                    if (ordersPaused) {
                        OutlinedTextField(
                            value = pauseReason,
                            onValueChange = { pauseReason = it },
                            label = { Text("Pause Reason (shown internally)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Button(
                        onClick = {
                            vendor?.let {
                                vm.updateVendorStore(
                                    vendor = it,
                                    shopName = shopName,
                                    categories = selectedCategories.toList(),
                                    dietaryType = dietaryType,
                                    pinCode = pinCode,
                                    extraPinsCsv = VendorDeliveryPinUtils.mergeDeliveryPins(pinCode, deliveryPinList).joinToString(", "),
                                    locality = locality,
                                    imageData = storeImageBase64,
                                    logoData = storeLogoBase64,
                                    cuisineTags = parsedCuisines,
                                    fssaiLicenseNumber = fssaiLicense,
                                    operatingHours = if (autoScheduleEnabled) {
                                        VendorScheduleUtils.formatOperatingHoursSummary(
                                            openingTimeMinutes,
                                            closingTimeMinutes,
                                            openDaysOfWeek
                                        )
                                    } else {
                                        operatingHours
                                    },
                                    autoScheduleEnabled = autoScheduleEnabled,
                                    openingTimeMinutes = openingTimeMinutes,
                                    closingTimeMinutes = closingTimeMinutes,
                                    openDaysOfWeek = openDaysOfWeek,
                                    deliveryRadiusKm = deliveryRadiusText.toDoubleOrNull() ?: it.deliveryRadiusKm,
                                    defaultPrepTimeMinutes = defaultPrepMinutes,
                                    payoutUpiOrBank = payoutUpiOrBank,
                                    ordersPaused = ordersPaused,
                                    pauseReason = pauseReason,
                                    active = active,
                                    minOrderAmount = minOrderText.toDoubleOrNull() ?: it.minOrderAmount,
                                    packagingFee = packagingText.toDoubleOrNull() ?: it.packagingFee
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("vendor_save_store_profile_button")
                    ) { Text("Save Storefront & Settings") }

                    HorizontalDivider()
                    OutlinedButton(onClick = onOpenSupport, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Help & Support")
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { legalDialog = "Terms & Conditions" to legalSettings.termsAndConditions }) {
                            Text("Terms")
                        }
                        TextButton(onClick = { legalDialog = "Privacy Policy" to legalSettings.privacyPolicy }) {
                            Text("Privacy Policy")
                        }
                        TextButton(onClick = { legalDialog = "Refund Policy" to legalSettings.refundRules }) {
                            Text("Refunds")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { vm.logoutRoleSession() }, modifier = Modifier.weight(1f)) { Text("Logout") }
                        OutlinedButton(onClick = { confirmDelete = true }, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error), modifier = Modifier.weight(1f)) {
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
            title = { Text("Use Location for Store Coordinates?") },
            text = {
                Text(
                    "Aaharee uses your foreground location only when you tap GPS to set your store's accurate pickup coordinates and 6-digit PIN code. You can also enter your PIN and store address manually."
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
            title = { Text("Delete Account & Store Data?") },
            text = {
                Text(
                    "Confirming submits permanent account deletion for @${account.username} and immediately signs you out.\n\n" +
                        "Data deleted: your merchant profile, phone/WhatsApp number, store address, payout info, and active login session.\n\n" +
                        "Note: Completed tax invoices and settlement ledger records may be retained strictly as required by applicable law."
                )
            },
            confirmButton = {
                OutlinedButton(onClick = { confirmDelete = false; vm.requestDeleteProfile() }, colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)) { Text("Delete Account") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Keep Account") } }
        )
    }

    legalDialog?.let { (t, b) ->
        LegalDocumentDialog(title = t, body = b, onDismiss = { legalDialog = null })
    }
}
