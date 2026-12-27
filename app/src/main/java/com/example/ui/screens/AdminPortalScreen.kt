package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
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
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.location.LocationTracker
import com.example.model.Account
import com.example.model.Order
import com.example.model.OrderChatChannel
import com.example.model.StoreCategory
import com.example.model.Vendor
import com.example.model.VendorDeliveryPinUtils
import com.example.model.VendorDietaryType
import com.example.ui.components.AdminAppReleaseAndSyncTab
import com.example.ui.components.DietaryTypeBadge
import com.example.ui.components.GoogleAddressAutocompleteField
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.OrderChatDialog
import com.example.ui.components.ProductOrVendorImage
import com.example.ui.components.ThemePickerDialog
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.components.VendorDietaryBadge
import com.example.ui.components.VendorMultiPinDeliverySection
import com.example.ui.theme.ZomatoEmerald
import com.example.update.PlayUpdateUiState
import com.example.util.FormatUtils
import com.example.viewmodel.EmoKartViewModel

@Composable
fun AdminPortalScreen(
    vm: EmoKartViewModel,
    updateUiState: PlayUpdateUiState = PlayUpdateUiState(),
    onCheckLivePlayUpdate: () -> Unit = {},
    onLaunchPlayUpdate: (Boolean) -> Unit = {},
    onCompleteFlexibleUpdate: () -> Unit = {},
    onOpenPlayStoreListing: (String) -> Unit = {},
    onPreviewUpdateOverlay: (String) -> Unit = {},
    onGoogleAdminSignInStarted: () -> Unit = {},
    onGoogleAdminSignInCancelled: () -> Unit = {}
) {
    val accounts by vm.adminAllAccounts.collectAsStateWithLifecycle()
    val vendors by vm.adminAllVendors.collectAsStateWithLifecycle()
    val products by vm.adminAllProducts.collectAsStateWithLifecycle()
    val orders by vm.adminAllOrders.collectAsStateWithLifecycle()
    val withdrawals by vm.adminAllWithdrawals.collectAsStateWithLifecycle()
    val transactions by vm.adminAllTransactions.collectAsStateWithLifecycle()
    val tickets by vm.adminAllSupportTickets.collectAsStateWithLifecycle()
    val referrals by vm.adminAllReferrals.collectAsStateWithLifecycle()
    val adminCategories by vm.adminCategories.collectAsStateWithLifecycle()
    val adminSubCategories by vm.adminSubCategories.collectAsStateWithLifecycle()
    val adminBanners by vm.adminAppBanners.collectAsStateWithLifecycle()
    val bannerDisplaySettings by vm.bannerDisplaySettings.collectAsStateWithLifecycle()
    val adminCoupons by vm.adminAllCoupons.collectAsStateWithLifecycle()
    val legalSettings by vm.legalSettings.collectAsStateWithLifecycle()
    val referSettings by vm.referEarnSettings.collectAsStateWithLifecycle()
    val mapsConfig by vm.mapsConfigSettings.collectAsStateWithLifecycle()
    val whatsAppAuthConfig by vm.whatsAppAuthConfig.collectAsStateWithLifecycle()
    val deliverySettings by vm.deliverySettings.collectAsStateWithLifecycle()
    val paymentGatewayConfig by vm.paymentGatewayConfig.collectAsStateWithLifecycle()
    val paymentGatewaySecrets by vm.adminPaymentGatewaySecrets.collectAsStateWithLifecycle()
    val paymentVaultSecretMask by vm.adminPaymentVaultSecretMask.collectAsStateWithLifecycle()
    val paymentLogs by vm.adminPaymentLogs.collectAsStateWithLifecycle()
    val commissionEngine by vm.commissionEngineSettings.collectAsStateWithLifecycle()
    val partnerPayoutSettings by vm.partnerPayoutSettings.collectAsStateWithLifecycle()
    val vendorCommissionConfig by vm.vendorCommissionConfig.collectAsStateWithLifecycle()
    val commissionAuditLogs by vm.adminCommissionAuditLogs.collectAsStateWithLifecycle()
    val adminAuditLogs by vm.adminAuditLogs.collectAsStateWithLifecycle()
    val customerFilterConfig by vm.customerFilterConfig.collectAsStateWithLifecycle()
    val cancellationFeePolicy by vm.cancellationFeePolicy.collectAsStateWithLifecycle()
    val selectedFlaggedAccountLogs by vm.selectedFlaggedAccountCancellationLogs.collectAsStateWithLifecycle()
    val notifications by vm.myNotifications.collectAsStateWithLifecycle()
    val activeChatMessages by vm.activeChatMessages.collectAsStateWithLifecycle()
    val activeSessionUid by vm.activeSessionUid.collectAsStateWithLifecycle()
    val isPlayReviewAdmin by vm.isDemoAdminMode.collectAsStateWithLifecycle()
    val playReviewEditedScopes by vm.playReviewEditedScopes.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val appReleaseConfig by vm.appReleaseConfig.collectAsStateWithLifecycle()
    val liveCloudReleaseConfig by vm.liveCloudReleaseConfig.collectAsStateWithLifecycle()
    val syncHealth by vm.syncHealth.collectAsStateWithLifecycle()
    val adminSyncEvents by vm.adminSyncEvents.collectAsStateWithLifecycle()
    val authorizedReviewAdmins by vm.authorizedReviewAdmins.collectAsStateWithLifecycle()

    var selectedTab by remember { mutableIntStateOf(0) }
    var chatOrder by remember { mutableStateOf<Order?>(null) }
    var showNotifications by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    val flaggedUsersCount = remember(accounts) { accounts.count { it.isFlaggedOrBlocked() } }

    if (selectedTab != 0) BackHandler { selectedTab = 0 }

    val flaggedTabLabel = if (flaggedUsersCount > 0) "Flagged Users ($flaggedUsersCount)" else "Flagged Users"
    val tabs = listOf(
        "Vendor Directory",
        "Fees, GST & Delivery",
        "Payment Gateways",
        "Coupons & Offers",
        flaggedTabLabel,
        "Users & Approvals",
        "Vendor Commissions",
        "Categories",
        "Customer Filters",
        "Delivery Partners",
        "Partner Payouts",
        "Catalog & Banners",
        "Product Queue",
        "Commission Engine",
        "Commissions",
        "Payouts & Ledger",
        "Orders & Support",
        "Refer & Earn",
        "Maps & Security",
        "Legal Rules",
        "App Release & Sync"
    )

    Scaffold(
        topBar = {
            var showAdminMenu by remember { mutableStateOf(false) }
            Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 2.dp) {
                Column(modifier = Modifier.fillMaxWidth().statusBarsPadding()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_aaharee_logo),
                            contentDescription = "Aaharee Logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "Aaharee Admin Console",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = if (isPlayReviewAdmin) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        ZomatoEmerald.copy(alpha = 0.14f)
                                    },
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .testTag(if (isPlayReviewAdmin) "play_review_admin_mode_badge" else "live_admin_mode_badge")
                                ) {
                                    Text(
                                        if (isPlayReviewAdmin) "PLAY REVIEW" else "LIVE SYNC",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isPlayReviewAdmin) MaterialTheme.colorScheme.onSecondaryContainer else ZomatoEmerald,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    "${accounts.size} Users • ${vendors.size} Stores • ${orders.size} Orders",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                        IconButton(onClick = { showNotifications = true }, modifier = Modifier.testTag("admin_notifications_button")) {
                            BadgedBox(badge = { if (unreadCount > 0) Badge { Text("$unreadCount") } }) {
                                Icon(Icons.Rounded.Notifications, contentDescription = "Admin Notifications")
                            }
                        }
                        Box {
                            IconButton(
                                onClick = { showAdminMenu = true },
                                modifier = Modifier.testTag("admin_more_menu_button")
                            ) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More admin options")
                            }
                            DropdownMenu(
                                expanded = showAdminMenu,
                                onDismissRequest = { showAdminMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Theme (${themeMode.label})") },
                                    leadingIcon = { Icon(Icons.Rounded.Palette, contentDescription = null) },
                                    onClick = {
                                        showAdminMenu = false
                                        showThemePicker = true
                                    }
                                )
                                HorizontalDivider()
                                DropdownMenuItem(
                                    text = { Text("Logout Admin", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.AutoMirrored.Rounded.Logout,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showAdminMenu = false
                                        vm.logoutRoleSession()
                                    },
                                    modifier = Modifier.testTag("admin_logout_button")
                                )
                            }
                        }
                    }
                    ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title, maxLines = 1, softWrap = false) }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> AdminVendorDirectoryTab(
                    vm = vm,
                    vendors = vendors,
                    products = products,
                    orders = orders,
                    withdrawals = withdrawals,
                    globalCommissionConfig = vendorCommissionConfig,
                    auditLogs = adminAuditLogs
                )
                1 -> AdminDeliverySettingsTab(vm = vm, settings = deliverySettings)
                2 -> AdminPaymentGatewaysTab(
                    vm = vm,
                    publicConfig = paymentGatewayConfig,
                    secretVault = paymentGatewaySecrets,
                    vaultSecretMask = paymentVaultSecretMask,
                    paymentLogs = paymentLogs,
                    codEnabled = deliverySettings.codEnabled
                )
                3 -> AdminCouponsAndOffersTab(
                    vm = vm,
                    coupons = adminCoupons,
                    categories = adminCategories
                )
                4 -> AdminFlaggedUsersTab(
                    vm = vm,
                    accounts = accounts,
                    selectedAccountLogs = selectedFlaggedAccountLogs,
                    cancellationPolicy = cancellationFeePolicy
                )
                5 -> AdminUsersAndApprovalsTab(
                    vm = vm,
                    accounts = accounts,
                    vendors = vendors,
                    dynamicCategories = adminCategories,
                    googleMapsApiKey = mapsConfig.googleMapsApiKey
                )
                6 -> AdminVendorCommissionTab(
                    vm = vm,
                    config = vendorCommissionConfig,
                    commissionEngine = commissionEngine,
                    vendors = vendors,
                    orders = orders,
                    withdrawals = withdrawals,
                    auditLogs = commissionAuditLogs,
                    deliverySettings = deliverySettings
                )
                7 -> AdminCategoriesManagementTab(
                    vm = vm,
                    categories = adminCategories,
                    subCategories = adminSubCategories,
                    products = products
                )
                8 -> AdminCustomerFiltersTab(
                    vm = vm,
                    config = customerFilterConfig,
                    categories = adminCategories
                )
                9 -> AdminDeliveryPartnersTab(
                    vm = vm,
                    accounts = accounts,
                    orders = orders,
                    codLimitAmount = commissionEngine.codLimitAmount
                )
                10 -> AdminPartnerPayoutTab(
                    vm = vm,
                    settings = partnerPayoutSettings,
                    commissionEngine = commissionEngine,
                    orders = orders
                )
                11 -> AdminCatalogAndBannersTab(
                    vm = vm,
                    vendors = vendors,
                    products = products,
                    categories = adminCategories,
                    subCategories = adminSubCategories,
                    banners = adminBanners,
                    bannerDisplaySettings = bannerDisplaySettings
                )
                12 -> AdminProductsTab(vm = vm, vendors = vendors, products = products)
                13 -> AdminCommissionEngineTab(
                    vm = vm,
                    settings = commissionEngine,
                    vendors = vendors,
                    accounts = accounts,
                    orders = orders,
                    deliverySettings = deliverySettings
                )
                14 -> AdminCommissionsTab(vm = vm, vendors = vendors, accounts = accounts)
                15 -> AdminPayoutsAndLedgerTab(vm = vm, withdrawals = withdrawals, transactions = transactions)
                16 -> AdminOrdersAndSupportTab(
                    vm = vm,
                    orders = orders,
                    tickets = tickets,
                    onOpenChat = { ord ->
                        if (OrderChatChannel.isOrderEligibleForFreeChat(ord)) {
                            chatOrder = ord
                            vm.openOrderChat(ord.id)
                        } else {
                            vm.showMessage(OrderChatChannel.ineligibleReasonFor(ord), true)
                        }
                    }
                )
                17 -> AdminReferEarnTab(vm = vm, settings = referSettings, referrals = referrals)
                18 -> AdminMapsAndSecurityTab(
                    vm = vm,
                    mapsConfig = mapsConfig,
                    whatsAppAuthConfig = whatsAppAuthConfig
                )
                19 -> AdminLegalPoliciesTab(vm = vm, legal = legalSettings)
                20 -> AdminAppReleaseAndSyncTab(
                    releaseConfig = appReleaseConfig,
                    liveCloudReleaseConfig = liveCloudReleaseConfig,
                    updateUiState = updateUiState,
                    syncHealth = syncHealth,
                    recentSyncEvents = adminSyncEvents,
                    isPlayReviewSession = isPlayReviewAdmin,
                    playReviewEditedCount = playReviewEditedScopes.size,
                    authorizedReviewAdmins = authorizedReviewAdmins,
                    onAddAuthorizedReviewAdmin = { email, label -> vm.addAuthorizedReviewAdmin(email, label) },
                    onRemoveAuthorizedReviewAdmin = { emailKey -> vm.removeAuthorizedReviewAdmin(emailKey) },
                    onUpgradeToLiveGoogleAdmin = { vm.loginAdminWithGoogle() },
                    onGoogleAdminSignInStarted = onGoogleAdminSignInStarted,
                    onGoogleAdminSignInCancelled = onGoogleAdminSignInCancelled,
                    onSyncLiveCloudIntoReview = { vm.syncLiveCloudDataIntoPlayReview(silent = false, resetLocalOverrides = false) },
                    onResetPlayReviewOverrides = { vm.syncLiveCloudDataIntoPlayReview(silent = false, resetLocalOverrides = true) },
                    onSaveReleaseConfig = { vm.saveAppReleaseConfig(it) },
                    onCheckLivePlayUpdate = onCheckLivePlayUpdate,
                    onLaunchPlayUpdate = onLaunchPlayUpdate,
                    onCompleteFlexibleUpdate = onCompleteFlexibleUpdate,
                    onOpenPlayStoreListing = onOpenPlayStoreListing,
                    onPreviewUpdateOverlay = onPreviewUpdateOverlay
                )
            }
        }
    }

    if (showThemePicker) {
        ThemePickerDialog(
            selectedMode = themeMode,
            onSelectMode = { vm.setThemeMode(it) },
            onDismiss = { showThemePicker = false }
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

    chatOrder?.let { selectedOrd ->
        val liveOrd = orders.firstOrNull { it.id == selectedOrd.id } ?: selectedOrd
        OrderChatDialog(
            order = liveOrd,
            viewerRole = "ADMIN",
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
private fun AdminUsersAndApprovalsTab(
    vm: EmoKartViewModel,
    accounts: List<Account>,
    vendors: List<Vendor>,
    dynamicCategories: List<com.example.model.CatalogCategory>,
    googleMapsApiKey: String
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var editingVendor by remember { mutableStateOf<Vendor?>(null) }

    val categoryOptions = remember(dynamicCategories) {
        val base = StoreCategory.entries.map { it.name to it.label }.toMutableList()
        dynamicCategories.forEach { cat ->
            if (base.none { it.first.equals(cat.code, ignoreCase = true) }) {
                base.add(cat.code to cat.name)
            }
        }
        base
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Users, Vendors & Partners",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Button(onClick = { showAddDialog = true }, modifier = Modifier.testTag("admin_add_user_button")) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Add User", maxLines = 1, softWrap = false)
                }
            }
        }

        if (accounts.isEmpty()) {
            item { Text("No registered accounts yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }

        items(accounts, key = { it.id }) { acc ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${acc.fullName} (@${acc.username})", style = MaterialTheme.typography.titleSmall)
                            Text("${acc.role} • ${acc.phone} • PIN ${acc.pinCode}", style = MaterialTheme.typography.bodySmall)
                        }
                        Surface(
                            color = when {
                                acc.blocked -> MaterialTheme.colorScheme.errorContainer
                                acc.approved -> MaterialTheme.colorScheme.secondaryContainer
                                else -> MaterialTheme.colorScheme.tertiaryContainer
                            },
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                when {
                                    acc.blocked -> "BLOCKED"
                                    acc.approved -> "APPROVED"
                                    else -> "PENDING"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (acc.deletionRequested == true) {
                        Text("User requested profile deletion!", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (!acc.approved) {
                            Button(
                                onClick = {
                                    vm.adminUpdateAccount(acc, acc.fullName, acc.phone, acc.pinCode, approved = true, blocked = acc.blocked, walletBalance = acc.walletBalance)
                                },
                                modifier = Modifier.testTag("admin_approve_${acc.id}")
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Approve", maxLines = 1, softWrap = false)
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                vm.adminUpdateAccount(acc, acc.fullName, acc.phone, acc.pinCode, approved = acc.approved, blocked = !acc.blocked, walletBalance = acc.walletBalance)
                            }
                        ) {
                            Icon(Icons.Rounded.Block, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (acc.blocked) "Unblock" else "Block", maxLines = 1, softWrap = false)
                        }
                        OutlinedButton(onClick = { editingAccount = acc }) {
                            Icon(Icons.Rounded.Edit, contentDescription = "Edit user", modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Edit", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        if (vendors.isNotEmpty()) {
            item { Text("Multi-Type Vendor Storefronts (${vendors.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            items(vendors, key = { "vnd_${it.id}" }) { v ->
                Surface(color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = v.shopName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            VendorDietaryBadge(dietaryType = v.dietaryType)
                        }
                        Text(
                            "${v.effectiveCategories().joinToString(" • ")} • PINs: ${v.servicePinCodes.joinToString()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { editingVendor = v },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit vendor", modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit Store", maxLines = 1, softWrap = false)
                            }
                            Button(
                                onClick = { vm.adminApproveVendor(v, !v.approved, v.blocked) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (v.approved) "Live ✓" else "Approve", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AdminAddUserDialog(
            categoryOptions = categoryOptions,
            googleMapsApiKey = googleMapsApiKey,
            onDismiss = { showAddDialog = false },
            onAdd = { username, fullName, phone, pass, role, pin, addr, shopName, cats, diet, vType, vNum ->
                vm.adminAddUserVendorPartner(username, fullName, phone, pass, role, pin, addr, shopName, cats, diet, vType, vNum)
                showAddDialog = false
            }
        )
    }

    editingVendor?.let { v ->
        AdminEditVendorDialog(
            vendor = v,
            categoryOptions = categoryOptions,
            onDismiss = { editingVendor = null },
            onSave = { shopName, cats, diet, pin, extraPins, locality, comm, tier, minOrd, packFee, approved, blocked, active ->
                vm.adminSaveVendorDetails(
                    vendor = v,
                    shopName = shopName,
                    categories = cats,
                    dietaryType = diet,
                    pinCode = pin,
                    extraPinsCsv = extraPins,
                    locality = locality,
                    commissionRate = comm,
                    approved = approved,
                    blocked = blocked,
                    active = active,
                    merchantTier = tier,
                    minOrderAmount = minOrd,
                    packagingFee = packFee
                )
                editingVendor = null
            }
        )
    }

    editingAccount?.let { acc ->
        var name by remember { mutableStateOf(acc.fullName) }
        var phone by remember { mutableStateOf(acc.phone) }
        var pin by remember { mutableStateOf(acc.pinCode) }
        var wallet by remember { mutableStateOf(acc.walletBalance.toString()) }
        var approved by remember { mutableStateOf(acc.approved) }
        var blocked by remember { mutableStateOf(acc.blocked) }

        AlertDialog(
            onDismissRequest = { editingAccount = null },
            title = { Text("Edit @${acc.username}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone") }, singleLine = true)
                    OutlinedTextField(value = pin, onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it }, label = { Text("PIN Code") }, singleLine = true)
                    OutlinedTextField(value = wallet, onValueChange = { wallet = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Wallet Balance (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Approved")
                        Switch(checked = approved, onCheckedChange = { approved = it })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text("Blocked")
                        Switch(checked = blocked, onCheckedChange = { blocked = it })
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    vm.adminUpdateAccount(acc, name, phone, pin, approved, blocked, wallet.toDoubleOrNull() ?: acc.walletBalance)
                    editingAccount = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingAccount = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminEditVendorDialog(
    vendor: Vendor,
    categoryOptions: List<Pair<String, String>>,
    onDismiss: () -> Unit,
    onSave: (
        shopName: String,
        categories: List<String>,
        dietaryType: String,
        pinCode: String,
        extraPinsCsv: String,
        locality: String,
        commissionRate: Double,
        merchantTier: String,
        minOrderAmount: Double,
        packagingFee: Double,
        approved: Boolean,
        blocked: Boolean,
        active: Boolean
    ) -> Unit
) {
    var shopName by remember(vendor) { mutableStateOf(vendor.shopName) }
    var selectedCategories by remember(vendor) { mutableStateOf(vendor.effectiveCategories().toSet()) }
    var dietaryType by remember(vendor) { mutableStateOf(vendor.dietaryType) }
    var pinCode by remember(vendor) { mutableStateOf(vendor.pinCode) }
    var deliveryPinList by remember(vendor) { mutableStateOf(vendor.effectiveServicePinCodes()) }
    var locality by remember(vendor) { mutableStateOf(vendor.locality) }
    var commission by remember(vendor) { mutableStateOf(vendor.commissionRate.toString()) }
    var merchantTier by remember(vendor) { mutableStateOf(vendor.merchantTier) }
    var minOrder by remember(vendor) { mutableStateOf(vendor.minOrderAmount.toString()) }
    var packagingFee by remember(vendor) { mutableStateOf(vendor.packagingFee.toString()) }
    var approved by remember(vendor) { mutableStateOf(vendor.approved) }
    var blocked by remember(vendor) { mutableStateOf(vendor.blocked) }
    var active by remember(vendor) { mutableStateOf(vendor.active) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Vendor: ${vendor.shopName}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Store Name") }, singleLine = true)
                Text("Multi-Type Categories:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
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
                Text("Hotel / Restaurant / Shop Food Type:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    VendorDietaryType.entries.forEach { dtype ->
                        FilterChip(
                            selected = dietaryType == dtype.name,
                            onClick = { dietaryType = dtype.name },
                            label = { Text(dtype.label) }
                        )
                    }
                }
                Text("Merchant Volume Tier:", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("STANDARD", "GOLD", "PLATINUM").forEach { tier ->
                        FilterChip(
                            selected = merchantTier == tier,
                            onClick = { merchantTier = tier },
                            label = { Text(tier) }
                        )
                    }
                }
                OutlinedTextField(value = pinCode, onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinCode = it }, label = { Text("Primary PIN") }, singleLine = true)
                VendorMultiPinDeliverySection(
                    primaryPin = pinCode,
                    deliveryPins = deliveryPinList,
                    onDeliveryPinsChange = { deliveryPinList = it },
                    testTagPrefix = "admin_vendor_multi_pin"
                )
                OutlinedTextField(value = locality, onValueChange = { locality = it }, label = { Text("Locality") }, singleLine = true)
                OutlinedTextField(value = commission, onValueChange = { commission = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Commission %") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = minOrder, onValueChange = { minOrder = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Shop Min Order ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = packagingFee, onValueChange = { packagingFee = it.filter { c -> c.isDigit() || c == '.' } }, label = { Text("Packaging ₹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Approved")
                    Switch(checked = approved, onCheckedChange = { approved = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Active")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Blocked")
                    Switch(checked = blocked, onCheckedChange = { blocked = it })
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onSave(
                    shopName,
                    selectedCategories.toList(),
                    dietaryType,
                    pinCode,
                    VendorDeliveryPinUtils.mergeDeliveryPins(pinCode, deliveryPinList).joinToString(", "),
                    locality,
                    commission.toDoubleOrNull() ?: vendor.commissionRate,
                    merchantTier,
                    minOrder.toDoubleOrNull() ?: vendor.minOrderAmount,
                    packagingFee.toDoubleOrNull() ?: vendor.packagingFee,
                    approved,
                    blocked,
                    active
                )
            }) { Text("Save Store") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminAddUserDialog(
    categoryOptions: List<Pair<String, String>>,
    googleMapsApiKey: String,
    onDismiss: () -> Unit,
    onAdd: (String, String, String, String, String, String, String, String?, List<String>, String, String?, String?) -> Unit
) {
    val context = LocalContext.current
    val tracker = remember(context) { LocationTracker(context) }

    var role by remember { mutableStateOf("CUSTOMER") }
    var username by remember { mutableStateOf("") }
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var pinCode by remember { mutableStateOf("400001") }
    var lastAutoPin by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var shopName by remember { mutableStateOf("") }
    var shopCats by remember { mutableStateOf(setOf("FOOD")) }
    var vendorDietary by remember { mutableStateOf("BOTH") }
    var vehicleType by remember { mutableStateOf("Bike") }
    var vehicleNumber by remember { mutableStateOf("") }

    LaunchedEffect(pinCode) {
        if (pinCode.length == 6 && pinCode.all(Char::isDigit) && pinCode != lastAutoPin) {
            tracker.lookupLocationFromPin(pinCode)
                .onSuccess { loc ->
                    lastAutoPin = loc.pinCode
                    address = loc.fullAddress
                }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Admin: Add User / Vendor / Partner") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CUSTOMER", "VENDOR", "PARTNER").forEach { r ->
                        FilterChip(selected = role == r, onClick = { role = r }, label = { Text(r) })
                    }
                }
                OutlinedTextField(value = username, onValueChange = { username = it }, label = { Text("Username") }, singleLine = true)
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Indian WhatsApp Number (+91) *") }, singleLine = true)
                OutlinedTextField(
                    value = pinCode,
                    onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pinCode = it },
                    label = { Text("6-Digit PIN (auto-fetches area)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )
                GoogleAddressAutocompleteField(
                    value = address,
                    onValueChange = { address = it },
                    googleMapsApiKey = googleMapsApiKey,
                    label = "Address (Google suggestions)",
                    onSuggestionSelected = { resolved ->
                        if (resolved.pinCode.length == 6 && resolved.pinCode.all(Char::isDigit)) {
                            lastAutoPin = resolved.pinCode
                            pinCode = resolved.pinCode
                        }
                        address = resolved.fullAddress
                    },
                    testTag = "admin_add_address_autocomplete"
                )
                OutlinedTextField(value = password, onValueChange = { password = it }, label = { Text("Password (6+ chars)") }, visualTransformation = PasswordVisualTransformation(), singleLine = true)
                if (role == "VENDOR") {
                    OutlinedTextField(value = shopName, onValueChange = { shopName = it }, label = { Text("Shop Name") }, singleLine = true)
                    Text("Multi-Type Categories:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        categoryOptions.forEach { (code, label) ->
                            val isSel = code in shopCats
                            FilterChip(
                                selected = isSel,
                                onClick = {
                                    shopCats = if (isSel && shopCats.size > 1) shopCats - code else shopCats + code
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                    Text("Hotel / Restaurant / Shop Food Type:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        VendorDietaryType.entries.forEach { dtype ->
                            FilterChip(
                                selected = vendorDietary == dtype.name,
                                onClick = { vendorDietary = dtype.name },
                                label = { Text(dtype.label) }
                            )
                        }
                    }
                }
                if (role == "PARTNER") {
                    OutlinedTextField(value = vehicleType, onValueChange = { vehicleType = it }, label = { Text("Vehicle Type") }, singleLine = true)
                    OutlinedTextField(value = vehicleNumber, onValueChange = { vehicleNumber = it }, label = { Text("Vehicle Number") }, singleLine = true)
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onAdd(username, fullName, phone, password, role, pinCode, address, shopName, shopCats.toList(), vendorDietary, vehicleType, vehicleNumber)
            }) { Text("Create & Approve") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminProductsTab(
    vm: EmoKartViewModel,
    vendors: List<Vendor>,
    products: List<com.example.model.Product>
) {
    var selectedCatFilter by remember { mutableStateOf<StoreCategory?>(null) }
    var vegFilterOn by remember { mutableStateOf(true) }
    var nonVegFilterOn by remember { mutableStateOf(true) }
    var showAddProductDialog by remember { mutableStateOf(false) }

    val filtered = remember(products, selectedCatFilter, vegFilterOn, nonVegFilterOn) {
        products.filter { prod ->
            val matchesCat = selectedCatFilter == null || prod.category == selectedCatFilter?.name
            val matchesDiet = if (prod.category == "FOOD" || prod.category == "BAKERY") {
                val ft = if (prod.foodType.equals("NON_VEG", ignoreCase = true)) "NON_VEG" else "VEG"
                (ft == "VEG" && vegFilterOn) || (ft == "NON_VEG" && nonVegFilterOn)
            } else true
            matchesCat && matchesDiet
        }
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Starter Catalog Setup", style = MaterialTheme.typography.titleSmall)
                    Text("Seed 4 verified Indian stores (Food, Bakery, Grocery, Sabzi) for PINs 400001, 110001, and 560001.", style = MaterialTheme.typography.bodySmall)
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(onClick = { vm.adminSeedStarterCatalog() }, modifier = Modifier.testTag("admin_seed_catalog_button")) {
                            Text("Initialize Starter Stores", maxLines = 1, softWrap = false)
                        }
                        if (vendors.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showAddProductDialog = true },
                                modifier = Modifier.testTag("admin_add_product_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Item", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCatFilter == null,
                            onClick = { selectedCatFilter = null },
                            label = { Text("All (${products.size})") }
                        )
                    }
                    items(StoreCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCatFilter == cat,
                            onClick = { selectedCatFilter = if (selectedCatFilter == cat) null else cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DietaryTypeBadge("VEG")
                                Text("Veg", style = MaterialTheme.typography.labelLarge)
                            }
                            Switch(
                                checked = vegFilterOn,
                                onCheckedChange = { vegFilterOn = it },
                                modifier = Modifier.testTag("admin_veg_mode_switch")
                            )
                        }
                    }
                    val nonVegRed = com.example.ui.theme.LocalEmoKartExtendedColors.current.nonVegRed
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DietaryTypeBadge("NON_VEG")
                                Text("Non-Veg", style = MaterialTheme.typography.labelLarge)
                            }
                            Switch(
                                checked = nonVegFilterOn,
                                onCheckedChange = { nonVegFilterOn = it },
                                modifier = Modifier.testTag("admin_nonveg_mode_switch")
                            )
                        }
                    }
                }
            }
        }

        item { Text("Product Approval & Dietary Queue (${filtered.size})", style = MaterialTheme.typography.titleMedium) }
        items(filtered, key = { it.id }) { prod ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ProductOrVendorImage(prod.imageData, prod.category, prod.name, Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)))
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (prod.category == "FOOD" || prod.category == "BAKERY") {
                                    DietaryTypeBadge(prod.foodType, showLabel = true)
                                }
                                Text(
                                    prod.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Text(
                                "${prod.vendorName} • ${prod.category} • ${FormatUtils.inr(prod.price)}",
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                if (prod.approved) "Live" else "Pending Approval",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (prod.approved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Button(onClick = { vm.adminApproveProduct(prod.id, !prod.approved) }) {
                            Text(if (prod.approved) "Hide" else "Approve", maxLines = 1, softWrap = false)
                        }
                        if (prod.category == "FOOD" || prod.category == "BAKERY") {
                            val nextFoodType = if (prod.foodType.equals("NON_VEG", ignoreCase = true)) "VEG" else "NON_VEG"
                            OutlinedButton(
                                onClick = { vm.adminSetProductFoodType(prod.id, nextFoodType) }
                            ) {
                                Text("Set ${if (nextFoodType == "NON_VEG") "Non-Veg" else "Veg"}", maxLines = 1, softWrap = false)
                            }
                        }
                        OutlinedButton(
                            onClick = { vm.adminDeleteProduct(prod.id) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete product", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delete", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }
    }

    if (showAddProductDialog && vendors.isNotEmpty()) {
        var selectedVendor by remember { mutableStateOf(vendors.first()) }
        var name by remember { mutableStateOf("") }
        var category by remember { mutableStateOf(selectedVendor.category) }
        var foodType by remember { mutableStateOf("VEG") }
        var price by remember { mutableStateOf("") }
        var unit by remember { mutableStateOf("1 pack") }
        var desc by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddProductDialog = false },
            title = { Text("Admin: Add Live Product") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select Store:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        vendors.take(8).forEach { v ->
                            FilterChip(
                                selected = selectedVendor.id == v.id,
                                onClick = {
                                    selectedVendor = v
                                    category = v.category
                                },
                                label = { Text(v.shopName) }
                            )
                        }
                    }
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") }, singleLine = true)
                    Text("Category:", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StoreCategory.entries.forEach { cat ->
                            FilterChip(selected = category == cat.name, onClick = { category = cat.name }, label = { Text(cat.label) })
                        }
                    }
                    if (category == "FOOD" || category == "BAKERY") {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = foodType == "VEG",
                                onClick = { foodType = "VEG" },
                                leadingIcon = { DietaryTypeBadge("VEG") },
                                label = { Text("Veg") }
                            )
                            FilterChip(
                                selected = foodType == "NON_VEG",
                                onClick = { foodType = "NON_VEG" },
                                leadingIcon = { DietaryTypeBadge("NON_VEG") },
                                label = { Text("Non-Veg") }
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = price,
                            onValueChange = { price = it.filter { c -> c.isDigit() || c == '.' } },
                            label = { Text("Price (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit") }, singleLine = true, modifier = Modifier.weight(1f))
                    }
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    val resolvedFoodType = if (category == "FOOD" || category == "BAKERY") foodType else "VEG"
                    vm.adminAddProduct(
                        vendor = selectedVendor,
                        name = name,
                        category = category,
                        foodType = resolvedFoodType,
                        description = desc,
                        price = price.toDoubleOrNull() ?: 0.0,
                        unit = unit
                    )
                    showAddProductDialog = false
                }) { Text("Publish Live") }
            },
            dismissButton = { TextButton(onClick = { showAddProductDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminCommissionsTab(
    vm: EmoKartViewModel,
    vendors: List<Vendor>,
    accounts: List<Account>
) {
    val partners = remember(accounts) { accounts.filter { it.role == "PARTNER" } }
    var filterSection by remember { mutableStateOf("ALL") }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Separate Commission Systems", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Set an individual platform commission % separately for every Store Vendor (on item subtotal) and every Delivery Partner (on delivery fee).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ALL" to "All", "VENDORS" to "Vendors (${vendors.size})", "PARTNERS" to "Partners (${partners.size})").forEach { (key, label) ->
                        FilterChip(
                            selected = filterSection == key,
                            onClick = { filterSection = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        if (filterSection == "ALL" || filterSection == "VENDORS") {
            item {
                Text("Vendor Commission Rates (%)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            }
            if (vendors.isEmpty()) {
                item { Text("No vendors onboarded yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(vendors, key = { "vcomm_${it.id}" }) { vendor ->
                var rateText by remember(vendor.id, vendor.commissionRate) { mutableStateOf(vendor.commissionRate.toString()) }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${vendor.shopName} (${vendor.category})", style = MaterialTheme.typography.titleSmall)
                        Text("PIN ${vendor.pinCode} • Current Vendor Commission: ${vendor.commissionRate}%", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = rateText,
                                onValueChange = { rateText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Vendor Commission %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("vendor_commission_input_${vendor.id}")
                            )
                            Button(
                                onClick = {
                                    vm.adminUpdateVendorCommission(vendor, rateText.toDoubleOrNull() ?: vendor.commissionRate)
                                },
                                modifier = Modifier.testTag("save_vendor_commission_${vendor.id}")
                            ) { Text("Save %") }
                        }
                    }
                }
            }
        }

        if (filterSection == "ALL" || filterSection == "PARTNERS") {
            item {
                Text("Delivery Partner Commission Rates (%)", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
            }
            if (partners.isEmpty()) {
                item { Text("No delivery partners registered yet.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            items(partners, key = { "pcomm_${it.id}" }) { partner ->
                var partnerRateText by remember(partner.id, partner.partnerCommissionRate) {
                    mutableStateOf(partner.partnerCommissionRate.toString())
                }
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${partner.fullName} (@${partner.username})", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${partner.vehicleType ?: "Rider"} • PIN ${partner.pinCode} • Partner Commission: ${partner.partnerCommissionRate}%",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = partnerRateText,
                                onValueChange = { partnerRateText = it.filter { c -> c.isDigit() || c == '.' } },
                                label = { Text("Partner Commission %") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f).testTag("partner_commission_input_${partner.id}")
                            )
                            Button(
                                onClick = {
                                    vm.adminUpdatePartnerCommission(partner, partnerRateText.toDoubleOrNull() ?: partner.partnerCommissionRate)
                                },
                                modifier = Modifier.testTag("save_partner_commission_${partner.id}")
                            ) { Text("Save %") }
                        }
                    }
                }
            }
        }
    }
}
