package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import com.example.ui.theme.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.example.ui.theme.Switch
import com.example.ui.theme.AahareeControlDefaults
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.rememberCoroutineScope
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.auth.GoogleSignInButton
import com.example.auth.authStateFlow
import com.example.auth.signOutGoogle
import com.example.location.LocationTracker
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.example.model.Account
import com.example.model.AppBanner
import com.example.model.CancellationAbuseEngine
import com.example.model.CartItem
import com.example.model.CatalogCategory
import com.example.model.CatalogSubCategory
import com.example.model.CommissionEngineSettings
import com.example.model.CouponCalculator
import com.example.model.CouponOffer
import com.example.model.CustomerActiveFilters
import com.example.model.CustomerFilterConfig
import com.example.model.CustomerFilterOption
import com.example.model.DeliverySettings
import com.example.model.OrderChatChannel
import com.example.model.OrderFinancialCalculator
import com.example.model.Product
import com.example.model.ProductSortOption
import com.example.model.StoreCategory
import com.example.model.Vendor
import com.example.payment.ActiveGatewayCheckoutSession
import com.example.payment.GatewayEnvironmentMode
import com.example.payment.GatewayPaymentMethod
import com.example.payment.PaymentGatewayProvider
import com.example.payment.PaymentGatewayPublicConfig
import com.example.ui.components.CategoryVisualAvatar
import com.example.ui.components.CheckoutLegalConsentFooter
import com.example.ui.components.DeliveryLocationPageDialog
import com.example.ui.components.DietaryTypeBadge
import com.example.ui.components.GatewayCheckoutWebViewDialog
import com.example.ui.components.GoogleAddressAutocompleteField
import com.example.ui.components.HelpSupportDialog
import com.example.ui.components.IndianLanguagePickerDialog
import com.example.ui.components.IndianSosDialog
import com.example.ui.components.LanguagePickerIconButton
import com.example.ui.components.LegalDocumentDialog
import com.example.ui.components.NotificationsDialog
import com.example.ui.components.OrderChatDialog
import com.example.ui.components.ProductOrVendorImage
import com.example.ui.components.ServiceableAreaCard
import com.example.ui.components.SosEmergencyPillButton
import com.example.ui.components.StarRatingBadge
import com.example.ui.components.ThemePickerDialog
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.components.VendorDietaryBadge
import com.example.ui.theme.LocalEmoKartExtendedColors
import com.example.ui.theme.ZomatoEmerald
import com.example.ui.theme.ZomatoRed
import kotlinx.coroutines.delay
import com.example.util.FormatUtils
import com.example.util.GeoUtils
import com.example.util.ImageUtils
import com.example.util.LocalAppStrings
import com.example.util.OrderBillPdfGenerator
import com.example.util.PasswordHasher
import com.example.viewmodel.EmoKartViewModel

@Composable
fun CustomerPortalScreen(
    vm: EmoKartViewModel,
    account: Account?,
    onGoogleAdminSignInStarted: () -> Unit = {},
    onGoogleAdminSignInCancelled: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val tracker = remember(context) { LocationTracker(context) }
    val authUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val strings = LocalAppStrings.current
    var selectedTab by remember(account?.id) { mutableIntStateOf(0) }
    var showLocationDialog by remember { mutableStateOf(false) }
    var showNotificationsDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showAdminLoginDialog by remember { mutableStateOf(false) }
    var showFilterSheet by remember { mutableStateOf(false) }
    var showSosDialog by remember { mutableStateOf(false) }
    var showLanguageDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var homeLegalDialog by remember { mutableStateOf<Pair<String, String>?>(null) }
    var catalogDestination by remember { mutableStateOf<com.example.model.CustomerCatalogDestination?>(null) }

    val currentPin by vm.selectedPinCode.collectAsStateWithLifecycle()
    val currentLocality by vm.selectedLocality.collectAsStateWithLifecycle()
    val currentFullAddress by vm.selectedFullAddress.collectAsStateWithLifecycle()
    val hasValidatedPin by vm.hasValidatedPin.collectAsStateWithLifecycle()
    val liveGpsEnabled by vm.liveGpsTrackingEnabled.collectAsStateWithLifecycle()
    val searchQuery by vm.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryCode by vm.selectedCategoryCode.collectAsStateWithLifecycle()
    val selectedSubCategoryName by vm.selectedSubCategoryName.collectAsStateWithLifecycle()
    val highRatingsOnly by vm.highRatingsOnly.collectAsStateWithLifecycle()
    val sortOption by vm.sortOption.collectAsStateWithLifecycle()
    val vegModeOn by vm.vegModeOn.collectAsStateWithLifecycle()
    val vegModeEnabled by vm.vegModeEnabled.collectAsStateWithLifecycle()
    val nonVegModeEnabled by vm.nonVegModeEnabled.collectAsStateWithLifecycle()
    val customerFilterConfig by vm.customerFilterConfig.collectAsStateWithLifecycle()
    val customerActiveFilters by vm.customerActiveFilters.collectAsStateWithLifecycle()

    val activeCategories by vm.activeCategories.collectAsStateWithLifecycle()
    val activeSubCategories by vm.activeSubCategories.collectAsStateWithLifecycle()
    val activeAppBanners by vm.activeAppBanners.collectAsStateWithLifecycle()
    val activeCoupons by vm.activeCoupons.collectAsStateWithLifecycle()
    val locationEligibleCoupons by vm.locationEligibleCoupons.collectAsStateWithLifecycle()
    val appliedCouponCode by vm.appliedCouponCode.collectAsStateWithLifecycle()
    val preferredLanguage by vm.preferredLanguage.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    val allApprovedVendors by vm.approvedVendors.collectAsStateWithLifecycle()
    val allApprovedProducts by vm.approvedProducts.collectAsStateWithLifecycle()
    val serviceableVendors by vm.serviceableVendors.collectAsStateWithLifecycle()
    val filteredServiceableVendors by vm.filteredServiceableVendors.collectAsStateWithLifecycle()
    val filteredProducts by vm.filteredProducts.collectAsStateWithLifecycle()
    val recentlyOrdered by vm.recentlyOrderedProducts.collectAsStateWithLifecycle()
    val cart by vm.cart.collectAsStateWithLifecycle()
    val tipAmount by vm.tipAmount.collectAsStateWithLifecycle()
    val orders by vm.customerOrders.collectAsStateWithLifecycle()
    val ratings by vm.myRatings.collectAsStateWithLifecycle()
    val transactions by vm.myTransactions.collectAsStateWithLifecycle()
    val notifications by vm.myNotifications.collectAsStateWithLifecycle()
    val supportTickets by vm.mySupportTickets.collectAsStateWithLifecycle()
    val referrals by vm.myReferrals.collectAsStateWithLifecycle()
    val mapsConfig by vm.mapsConfigSettings.collectAsStateWithLifecycle()
    val deliverySettings by vm.deliverySettings.collectAsStateWithLifecycle()
    val cancellationFeePolicy by vm.cancellationFeePolicy.collectAsStateWithLifecycle()
    val paymentGatewayConfig by vm.paymentGatewayConfig.collectAsStateWithLifecycle()
    val activeGatewaySession by vm.activeGatewaySession.collectAsStateWithLifecycle()
    val gatewayCheckoutBusy by vm.gatewayCheckoutBusy.collectAsStateWithLifecycle()
    val placingOrder by vm.placingOrder.collectAsStateWithLifecycle()
    val adminResetBusy by vm.adminResetBusy.collectAsStateWithLifecycle()
    val commissionEngine by vm.commissionEngineSettings.collectAsStateWithLifecycle()
    val currentLat by vm.currentLat.collectAsStateWithLifecycle()
    val currentLng by vm.currentLng.collectAsStateWithLifecycle()
    val legalSettings by vm.legalSettings.collectAsStateWithLifecycle()
    val referSettings by vm.referEarnSettings.collectAsStateWithLifecycle()
    val activeChatMessages by vm.activeChatMessages.collectAsStateWithLifecycle()
    val activeSessionUid by vm.activeSessionUid.collectAsStateWithLifecycle()

    var chatOrder by remember { mutableStateOf<com.example.model.Order?>(null) }

    // One-time foreground GPS detect ONLY if user has not set a location yet and already granted permission
    LaunchedEffect(Unit) {
        if (currentPin.isBlank() && tracker.hasLocationPermission() && tracker.isDeviceLocationEnabled()) {
            tracker.detectCurrentLocation().onSuccess { loc ->
                vm.applyDetectedLocation(loc, silent = true)
            }
        }
    }

    if (selectedTab != 0) {
        BackHandler { selectedTab = 0 }
    }

    val unreadCount = remember(notifications) { notifications.count { !it.read } }
    val cartCount = remember(cart) { cart.sumOf { it.quantity } }
    val cartSubtotal = remember(cart) { cart.sumOf { it.product.price * it.quantity } }
    val cartQuantities = remember(cart) { cart.associate { it.product.id to it.quantity } }

    val ext = LocalEmoKartExtendedColors.current

    // Dedicated full-page Category / Shop catalog screen (with Buy Now & Checkout support)
    catalogDestination?.let { dest ->
        val vegOnlyInitial = (account != null && vegModeOn) || (vegModeEnabled && !nonVegModeEnabled)
        val nonVegOnlyInitial = !vegOnlyInitial && !vegModeEnabled && nonVegModeEnabled
        CustomerCatalogBrowseScreen(
            destination = dest,
            currentPin = currentPin,
            currentLocality = currentLocality,
            allApprovedProducts = allApprovedProducts,
            allApprovedVendors = allApprovedVendors,
            serviceableVendors = serviceableVendors,
            dynamicCategories = activeCategories,
            cart = cart,
            initialVegOnly = vegOnlyInitial,
            initialNonVegOnly = nonVegOnlyInitial,
            onBack = { catalogDestination = null },
            onOpenShop = { vendorId ->
                catalogDestination = com.example.model.CustomerCatalogDestination.ShopPage(vendorId)
            },
            onAddToCart = { vm.addToCart(it) },
            onUpdateQty = { id, d -> vm.updateCartQuantity(id, d) },
            onBuyNow = { prod ->
                vm.prepareBuyNow(prod)
                catalogDestination = null
                selectedTab = 1
            },
            onProceedToCheckout = {
                catalogDestination = null
                selectedTab = 1
            }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = if (ext.isDark) 0.dp else 2.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 36.dp, start = 14.dp, end = 14.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showLocationDialog = true }
                                .padding(vertical = 2.dp)
                                .testTag("header_location_button"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_aaharee_logo),
                                contentDescription = "Aaharee Logo",
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Rounded.LocationOn,
                                        contentDescription = "Change location",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = if (currentPin.length == 6) {
                                            "${currentLocality.ifBlank { "PIN $currentPin" }} ▾"
                                        } else {
                                            "Set Delivery Location ▾"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                }
                                Text(
                                    text = if (currentPin.length == 6) {
                                        "PIN $currentPin • ${currentFullAddress.ifBlank { currentLocality }}"
                                    } else {
                                        "Tap to detect GPS or enter 6-digit PIN"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            SosEmergencyPillButton(
                                onClick = { showSosDialog = true },
                                modifier = Modifier.testTag("header_sos_button")
                            )
                            ThemeToggleIconButton(
                                currentMode = themeMode,
                                onClick = { showThemeDialog = true }
                            )
                            LanguagePickerIconButton(
                                onClick = { showLanguageDialog = true },
                                modifier = Modifier.testTag("header_language_button")
                            )
                            if (account == null) {
                                OutlinedButton(
                                    onClick = { showAdminLoginDialog = true },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("header_admin_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Admin Login",
                                        modifier = Modifier.size(16.dp),
                                        tint = ext.statusSuccess
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text("Admin", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = ext.statusSuccess)
                                }
                            } else {
                                IconButton(
                                    onClick = { showSupportDialog = true }
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "Help and support", modifier = Modifier.size(22.dp))
                                }
                                IconButton(
                                    onClick = { showNotificationsDialog = true }
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadCount > 0) Badge(
                                                containerColor = ext.sosRed,
                                                contentColor = Color.White
                                            ) { Text("$unreadCount") }
                                        }
                                    ) {
                                        Icon(Icons.Rounded.Notifications, contentDescription = "Notifications", modifier = Modifier.size(22.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Persistent Zomato-style Real-Time Search Bar
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { vm.updateSearchQuery(it) },
                        placeholder = {
                            Text(
                                strings.searchHint,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        leadingIcon = {
                            Icon(Icons.Rounded.Search, contentDescription = "Search", tint = MaterialTheme.colorScheme.primary)
                        },
                        trailingIcon = {
                            val activeFilterCount = customerActiveFilters.activeCount(customerFilterConfig, sortOption)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { vm.updateSearchQuery("") }) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                    }
                                }
                                if (customerFilterConfig.filtersBarEnabled && selectedTab == 0) {
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clickable { showFilterSheet = true }
                                            .testTag("header_filter_icon_button")
                                            .padding(end = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(ext.addButtonStart),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            BadgedBox(
                                                badge = {
                                                    if (activeFilterCount > 0) {
                                                        Badge(
                                                            containerColor = ext.sosRed,
                                                            contentColor = Color.White
                                                        ) {
                                                            Text("$activeFilterCount", fontWeight = FontWeight.Bold)
                                                        }
                                                    }
                                                }
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Tune,
                                                    contentDescription = "Open customer filters",
                                                    tint = ext.onAddButton,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(28.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = ext.chipBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("header_search_bar")
                    )
                }
            }
        },
        bottomBar = {
            val navColors = NavigationBarItemDefaults.colors(
                selectedIconColor = MaterialTheme.colorScheme.primary,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(thickness = 1.dp, color = ext.cardGlowBorder.copy(alpha = 0.7f))
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        colors = navColors,
                        icon = { Icon(Icons.Rounded.Storefront, contentDescription = strings.explore) },
                        label = { Text(strings.explore, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    NavigationBarItem(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        colors = navColors,
                        icon = {
                            BadgedBox(badge = {
                                if (cartCount > 0) Badge(
                                    containerColor = ext.sosRed,
                                    contentColor = Color.White
                                ) { Text("$cartCount") }
                            }) {
                                Icon(Icons.Rounded.ShoppingCart, contentDescription = strings.cart)
                            }
                        },
                        label = { Text(strings.cart, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                    )
                    if (account == null) {
                        NavigationBarItem(
                            selected = false,
                            onClick = { vm.openAuthPortal(true) },
                            colors = navColors,
                            icon = { Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = strings.registerLogin) },
                            label = { Text(strings.registerLogin, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    } else {
                        NavigationBarItem(
                            selected = selectedTab == 2,
                            onClick = { selectedTab = 2 },
                            colors = navColors,
                            icon = { Icon(Icons.Rounded.LocalShipping, contentDescription = strings.track) },
                            label = { Text(strings.track, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 3,
                            onClick = { selectedTab = 3 },
                            colors = navColors,
                            icon = { Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = strings.history) },
                            label = { Text(strings.history, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                        NavigationBarItem(
                            selected = selectedTab == 4,
                            onClick = { selectedTab = 4 },
                            colors = navColors,
                            icon = { Icon(Icons.Rounded.Person, contentDescription = strings.profile) },
                            label = { Text(strings.profile, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            when (selectedTab) {
                0 -> CustomerMarketTab(
                    isLoggedIn = account != null,
                    currentPin = currentPin,
                    currentLocality = currentLocality,
                    appBanners = activeAppBanners,
                    eligibleCoupons = locationEligibleCoupons,
                    appliedCouponCode = appliedCouponCode,
                    dynamicCategories = activeCategories,
                    dynamicSubCategories = activeSubCategories,
                    serviceableVendors = serviceableVendors,
                    filteredVendors = filteredServiceableVendors,
                    products = filteredProducts,
                    recentlyOrdered = recentlyOrdered,
                    cartQuantities = cartQuantities,
                    selectedCategoryCode = selectedCategoryCode,
                    selectedSubCategoryName = selectedSubCategoryName,
                    filterConfig = customerFilterConfig,
                    activeFilters = customerActiveFilters,
                    sortOption = sortOption,
                    vegModeOn = vegModeOn,
                    vegModeEnabled = vegModeEnabled,
                    nonVegModeEnabled = nonVegModeEnabled,
                    onSelectCategoryCode = { vm.updateCategoryCode(it) },
                    onSelectSubCategoryName = { vm.updateSubCategoryName(it) },
                    onOpenCategoryPage = { code, title ->
                        catalogDestination = com.example.model.CustomerCatalogDestination.CategoryPage(
                            categoryCode = code,
                            categoryTitle = title
                        )
                    },
                    onOpenShopPage = { vendor ->
                        catalogDestination = com.example.model.CustomerCatalogDestination.ShopPage(
                            vendorId = vendor.id
                        )
                    },
                    onOpenFilterSheet = { showFilterSheet = true },
                    onToggleFilterOption = { vm.toggleCustomerFilterOption(it) },
                    onClearAllFilters = { vm.clearAllCustomerFilters() },
                    onToggleCustomerVegMode = { vm.setCustomerVegModeOn(it) },
                    onSelectAllDietaryMode = { vm.selectAllDietaryMode() },
                    onSelectVegOnlyMode = { vm.selectVegOnlyMode() },
                    onSelectNonVegOnlyMode = { vm.selectNonVegOnlyMode() },
                    onToggleVegMode = { vm.setVegMode(it) },
                    onToggleNonVegMode = { vm.setNonVegMode(it) },
                    onApplyCouponCode = { vm.applyCouponCode(it) },
                    onAddToCart = { vm.addToCart(it) },
                    onUpdateQty = { id, d -> vm.updateCartQuantity(id, d) },
                    onChangeLocation = { showLocationDialog = true },
                    onOpenPrivacyPolicy = { homeLegalDialog = "Privacy Policy" to legalSettings.privacyPolicy },
                    onOpenTerms = { homeLegalDialog = "Terms & Conditions" to legalSettings.termsAndConditions },
                    onOpenRefundRules = { homeLegalDialog = "Refund & Cancellation Policy" to legalSettings.refundRules }
                )

                1 -> {
                    val cartVendor = remember(cart, allApprovedVendors) {
                        val vId = cart.firstOrNull()?.product?.vendorId
                        if (vId != null) allApprovedVendors.firstOrNull { it.id == vId } else null
                    }
                    CustomerCartCheckoutTab(
                        account = account,
                        currentPin = currentPin,
                        currentLocality = currentLocality,
                        currentFullAddress = currentFullAddress,
                        customerLat = currentLat,
                        customerLng = currentLng,
                        cartVendor = cartVendor,
                        deliverySettings = deliverySettings,
                        paymentGatewayConfig = paymentGatewayConfig,
                        activeGatewaySession = activeGatewaySession,
                        gatewayCheckoutBusy = gatewayCheckoutBusy,
                        placingOrder = placingOrder,
                        commissionEngine = commissionEngine,
                        legalSettings = legalSettings,
                        googleMapsApiKey = mapsConfig.googleMapsApiKey,
                        cart = cart,
                        tipAmount = tipAmount,
                        activeCoupons = activeCoupons,
                        eligibleCoupons = locationEligibleCoupons,
                        appliedCouponCode = appliedCouponCode,
                        onApplyCouponCode = { vm.applyCouponCode(it) },
                        onClearCoupon = { vm.clearAppliedCoupon() },
                        onUpdateQty = { id, d -> vm.updateCartQuantity(id, d) },
                        onSetTip = { vm.setTipAmount(it) },
                        onLocationSelected = { vm.applyDetectedLocation(it) },
                        onRequireAuth = { vm.openAuthPortal(true) },
                        onStartGatewayCheckout = { addr, gateway, subMethod, useWallet, coupon ->
                            vm.startMultiGatewayCheckout(
                                deliveryAddress = addr,
                                gateway = gateway,
                                preferredMethod = subMethod,
                                applyWalletDiscount = useWallet,
                                appliedCoupon = coupon
                            )
                        },
                        onDismissPendingSession = { vm.dismissPendingGatewaySession() },
                        onPlaceOrder = { addr, paymentMethod, useWallet, upiRef, coupon ->
                            vm.placeOrder(
                                deliveryAddress = addr,
                                paymentMethod = paymentMethod,
                                applyWalletDiscount = useWallet,
                                upiTransactionRef = upiRef,
                                appliedCoupon = coupon
                            ) { selectedTab = 2 }
                        }
                    )
                }

                2 -> CustomerTrackOrdersTab(
                    orders = orders,
                    googleMapsApiKey = mapsConfig.googleMapsApiKey,
                    paymentGatewayConfig = paymentGatewayConfig,
                    cancellationPolicy = cancellationFeePolicy,
                    onOpenChat = { ord ->
                        if (OrderChatChannel.isOrderEligibleForFreeChat(ord)) {
                            chatOrder = ord
                            vm.openOrderChat(ord.id)
                        } else {
                            vm.showMessage(OrderChatChannel.ineligibleReasonFor(ord), true)
                        }
                    },
                    onCancelOrder = { ord, reason -> vm.cancelCustomerOrder(ord, reason) },
                    onRetryPendingPayment = { ord, gw, method ->
                        vm.resumePendingOrderPayment(ord, gw, method)
                    },
                    onOpenSos = { showSosDialog = true },
                    onMessage = { msg, err -> vm.showMessage(msg, err) }
                )

                3 -> CustomerHistoryAndRatingsTab(
                    orders = orders,
                    transactions = transactions,
                    ratings = ratings,
                    onOpenChat = { ord ->
                        if (OrderChatChannel.isOrderEligibleForFreeChat(ord)) {
                            chatOrder = ord
                            vm.openOrderChat(ord.id)
                        } else {
                            vm.showMessage(OrderChatChannel.ineligibleReasonFor(ord), true)
                        }
                    },
                    onSubmitOrUpdateRating = { existing, order, stars, comment ->
                        vm.submitOrUpdateRating(existing, order, stars, comment)
                    },
                    onMessage = { msg, err -> vm.showMessage(msg, err) }
                )

                4 -> if (account != null) {
                    CustomerProfileTab(
                        vm = vm,
                        account = account,
                        googleMapsApiKey = mapsConfig.googleMapsApiKey,
                        referSettings = referSettings,
                        referrals = referrals,
                        legalSettings = legalSettings,
                        onOpenSupport = { showSupportDialog = true },
                        onOpenLanguagePicker = { showLanguageDialog = true },
                        onOpenSos = { showSosDialog = true }
                    )
                }
            }

            // Adaptive Floating Sticky Cart Bar
            if (cartCount > 0 && selectedTab == 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(16.dp),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .clickable { selectedTab = 1 }
                        .testTag("floating_cart_bar")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                "$cartCount ${if (cartCount == 1) "ITEM" else "ITEMS"} ADDED",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                FormatUtils.inr(cartSubtotal),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                "View Cart",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "View Cart", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    // Multi-gateway Razorpay / Paytm WebView SDK Checkout modal
    val launchingSession = activeGatewaySession
    if (launchingSession != null && launchingSession.isLaunchingCheckout && launchingSession.initResponse != null) {
        GatewayCheckoutWebViewDialog(
            session = launchingSession,
            onPaymentSuccess = { callback ->
                vm.onGatewayCheckoutCallback(callback) {
                    selectedTab = 2
                }
            },
            onPaymentFailed = { reason ->
                vm.onGatewayCheckoutFailedOrCancelled(reason, cancelled = false)
            },
            onPaymentCancelled = {
                vm.onGatewayCheckoutFailedOrCancelled(
                    reason = "${launchingSession.gateway.displayName} checkout cancelled. Your cart is preserved — retry or choose another gateway.",
                    cancelled = true
                )
            }
        )
    }

    if (launchingSession != null && launchingSession.isVerifying) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Verifying ${launchingSession.gateway.displayName} Payment") },
            text = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text("Confirming cryptographic signature with server before placing your order...")
                }
            },
            confirmButton = {}
        )
    }

    if (showLocationDialog) {
        DeliveryLocationPageDialog(
            currentPin = currentPin,
            currentLocality = currentLocality,
            currentFullAddress = currentFullAddress,
            hasValidated = hasValidatedPin,
            serviceableVendors = serviceableVendors,
            allApprovedVendors = allApprovedVendors,
            googleMapsApiKey = mapsConfig.googleMapsApiKey,
            liveGpsEnabled = false,
            onToggleLiveGps = null,
            onValidatePin = { pin, loc -> vm.validatePinCode(pin, loc) },
            onDetectedLocation = { loc -> vm.applyDetectedLocation(loc) },
            onManualLocationUpdate = { pin, loc, addr, lat, lng ->
                vm.updateManualLocation(pin, loc, addr, lat, lng)
            },
            onClearLocation = { vm.clearSelectedLocation() },
            onError = { msg -> vm.showMessage(msg, true) },
            onDismiss = { showLocationDialog = false }
        )
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            selectedMode = themeMode,
            onSelectMode = { vm.setThemeMode(it) },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showNotificationsDialog && account != null) {
        NotificationsDialog(
            notifications = notifications,
            onMarkRead = { vm.markNotificationRead(it) },
            onDismiss = { showNotificationsDialog = false },
            onDismissItem = { vm.dismissNotification(it) },
            onMarkAllRead = { vm.markAllNotificationsRead() }
        )
    }

    if (showSupportDialog) {
        HelpSupportDialog(
            tickets = supportTickets,
            onSubmitTicket = { sub, msg -> vm.submitSupportTicket(sub, msg) },
            onDismiss = { showSupportDialog = false }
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
        val activeOrderId = remember(orders) {
            orders.firstOrNull { it.status !in listOf("DELIVERED", "CANCELLED", "REFUNDED") }?.id
        }
        IndianSosDialog(
            userName = account?.fullName ?: "Aaharee Guest",
            currentLat = currentLat,
            currentLng = currentLng,
            pinCode = currentPin,
            locality = currentLocality,
            activeOrderId = activeOrderId,
            isLoggedIn = account != null,
            onAlertSafetyTeam = { vm.triggerSosSafetyAlert(activeOrderId) },
            onDismiss = { showSosDialog = false }
        )
    }

    homeLegalDialog?.let { (title, body) ->
        LegalDocumentDialog(
            title = title,
            body = body,
            onDismiss = { homeLegalDialog = null }
        )
    }

    chatOrder?.let { selectedOrd ->
        val liveOrd = orders.firstOrNull { it.id == selectedOrd.id } ?: selectedOrd
        OrderChatDialog(
            order = liveOrd,
            viewerRole = "CUSTOMER",
            messages = activeChatMessages,
            currentAuthUid = activeSessionUid,
            onSendMessage = { channel, text -> vm.sendChatMessage(liveOrd, channel, text) },
            onDismiss = {
                chatOrder = null
                vm.openOrderChat(null)
            }
        )
    }

    if (showFilterSheet && customerFilterConfig.filtersBarEnabled) {
        CustomerFilterBottomSheet(
            config = customerFilterConfig,
            activeFilters = customerActiveFilters,
            sortOption = sortOption,
            matchingProductsCount = filteredProducts.size,
            onApply = { newFilters, newSort ->
                vm.updateCustomerActiveFilters(newFilters)
                vm.updateSortOption(newSort)
            },
            onClearAll = { vm.clearAllCustomerFilters() },
            onDismiss = { showFilterSheet = false }
        )
    }

    if (showAdminLoginDialog) {
        var adminUser by remember { mutableStateOf("") }
        var adminPass by remember { mutableStateOf("") }
        var showAdminPass by remember { mutableStateOf(false) }
        var isResetMode by remember { mutableStateOf(false) }
        var resetNewPass by remember { mutableStateOf("") }
        var resetConfirmPass by remember { mutableStateOf("") }
        var showResetPass by remember { mutableStateOf(false) }
        var resetError by remember { mutableStateOf<String?>(null) }

        val resetPassTooShort = resetNewPass.isNotEmpty() && resetNewPass.trim().length < 8
        val resetPassWeak = resetNewPass.trim().length >= 8 &&
            (!resetNewPass.any { it.isLetter() } || !resetNewPass.any { it.isDigit() })
        val resetPassMismatch = resetConfirmPass.isNotEmpty() && resetNewPass.trim() != resetConfirmPass.trim()

        AlertDialog(
            onDismissRequest = { if (!adminResetBusy) showAdminLoginDialog = false },
            icon = {
                Icon(
                    if (isResetMode) Icons.Rounded.LockReset else Icons.Rounded.AdminPanelSettings,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(if (isResetMode) "Reset Admin Password" else "Aaharee Admin Login")
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (authUser == null) {
                        Text(
                            if (isResetMode) {
                                "Sign in with your authorized Admin Google account first to securely reset the Admin Console password."
                            } else {
                                "Sign in with your authorized Admin Google account for live Cloud Firestore access, or use Developer / Play Review Admin credentials below without Google Sign-In."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        GoogleSignInButton(
                            onClickStarted = {
                                resetError = null
                                if (!isResetMode) {
                                    onGoogleAdminSignInStarted()
                                }
                            },
                            onAuthSuccess = {
                                resetError = null
                                if (isResetMode) {
                                    vm.showMessage("Google verified! Enter your new Admin password below.")
                                } else {
                                    onGoogleAdminSignInCancelled()
                                    vm.loginAdminWithGoogle(onSuccess = { showAdminLoginDialog = false })
                                }
                            },
                            onAuthError = {
                                onGoogleAdminSignInCancelled()
                                resetError = it
                                vm.showMessage(it, true)
                            },
                            onAuthCancelled = {
                                onGoogleAdminSignInCancelled()
                            }
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = ZomatoEmerald,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        authUser?.email ?: "Google Verified",
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                TextButton(onClick = { signOutGoogle(credentialManager, scope) }) {
                                    Text("Switch")
                                }
                            }
                        }
                        if (!isResetMode) {
                            Button(
                                onClick = {
                                    vm.loginAdminWithGoogle(onSuccess = { showAdminLoginDialog = false })
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("admin_google_direct_unlock_button")
                            ) {
                                Text("Open Live Admin Console")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = adminUser,
                        onValueChange = {
                            adminUser = it
                            resetError = null
                        },
                        label = { Text("Admin Username") },
                        placeholder = { Text("Enter admin username") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("admin_username_input")
                    )

                    if (!isResetMode) {
                        OutlinedTextField(
                            value = adminPass,
                            onValueChange = { adminPass = it },
                            label = { Text("Admin Password") },
                            singleLine = true,
                            visualTransformation = if (showAdminPass) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showAdminPass = !showAdminPass }) {
                                    Icon(
                                        if (showAdminPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle password"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("admin_password_input")
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = {
                                    isResetMode = true
                                    resetError = null
                                    resetNewPass = ""
                                    resetConfirmPass = ""
                                },
                                modifier = Modifier.testTag("admin_forgot_password_button")
                            ) {
                                Icon(
                                    Icons.Rounded.LockReset,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Forgot Admin Password?")
                            }
                        }
                    } else {
                        OutlinedTextField(
                            value = resetNewPass,
                            onValueChange = {
                                resetNewPass = it
                                resetError = null
                            },
                            label = { Text("New Admin Password (min 8 chars)") },
                            singleLine = true,
                            isError = resetPassTooShort || resetPassWeak,
                            supportingText = {
                                Text(
                                    when {
                                        resetPassTooShort -> "Must be at least 8 characters"
                                        resetPassWeak -> "Include at least one letter and one number"
                                        else -> "Use at least 8 characters with letters & numbers"
                                    }
                                )
                            },
                            visualTransformation = if (showResetPass) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showResetPass = !showResetPass }) {
                                    Icon(
                                        if (showResetPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle new password visibility"
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("admin_reset_new_password_input")
                        )
                        OutlinedTextField(
                            value = resetConfirmPass,
                            onValueChange = {
                                resetConfirmPass = it
                                resetError = null
                            },
                            label = { Text("Confirm New Admin Password") },
                            singleLine = true,
                            isError = resetPassMismatch,
                            supportingText = {
                                if (resetPassMismatch) {
                                    Text("Passwords do not match")
                                }
                            },
                            visualTransformation = if (showResetPass) VisualTransformation.None else PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth().testTag("admin_reset_confirm_password_input")
                        )
                        resetError?.let { err ->
                            Text(
                                text = err,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                                modifier = Modifier.testTag("admin_reset_error_text")
                            )
                        }
                        TextButton(
                            onClick = {
                                isResetMode = false
                                resetError = null
                            },
                            enabled = !adminResetBusy,
                            modifier = Modifier.testTag("admin_back_to_login_button")
                        ) {
                            Text("Back to Admin Login")
                        }
                    }
                }
            },
            confirmButton = {
                if (!isResetMode) {
                    Button(
                        onClick = {
                            when {
                                PasswordHasher.verifyDemoAdminCredentials(adminUser, adminPass) -> {
                                    vm.loginAdmin(
                                        username = adminUser,
                                        password = adminPass,
                                        onSuccess = { showAdminLoginDialog = false }
                                    )
                                }
                                PasswordHasher.isDeveloperBypassUserId(adminUser) -> {
                                    vm.loginAdmin(adminUser, adminPass)
                                }
                                authUser == null -> {
                                    vm.showMessage("Please sign in with your authorized Admin Google account first", true)
                                }
                                adminPass.isBlank() -> {
                                    vm.loginAdminWithGoogle(onSuccess = { showAdminLoginDialog = false })
                                }
                                adminUser.isBlank() -> {
                                    vm.showMessage("Please enter your Admin username", true)
                                }
                                else -> {
                                    vm.loginAdmin(
                                        username = adminUser,
                                        password = adminPass,
                                        onSuccess = { showAdminLoginDialog = false }
                                    )
                                }
                            }
                        },
                        modifier = Modifier.testTag("admin_login_button")
                    ) {
                        Text("Unlock Admin Portal")
                    }
                } else {
                    Button(
                        onClick = {
                            if (authUser == null) {
                                resetError = "Please sign in with your authorized Admin Google account first."
                                return@Button
                            }
                            vm.resetAdminPassword(
                                newPassword = resetNewPass,
                                confirmPassword = resetConfirmPass,
                                targetUsername = adminUser,
                                onSuccess = { resolvedUsername ->
                                    adminUser = resolvedUsername
                                    adminPass = resetNewPass.trim()
                                    resetNewPass = ""
                                    resetConfirmPass = ""
                                    resetError = null
                                    isResetMode = false
                                },
                                onError = { err ->
                                    resetError = err
                                }
                            )
                        },
                        enabled = !adminResetBusy && authUser != null &&
                            resetNewPass.trim().length >= 8 && !resetPassWeak && !resetPassMismatch &&
                            resetConfirmPass.isNotBlank(),
                        modifier = Modifier.testTag("admin_reset_password_submit_button")
                    ) {
                        if (adminResetBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Resetting...")
                        } else {
                            Text("Reset Password")
                        }
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showAdminLoginDialog = false },
                    enabled = !adminResetBusy
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun CustomerMarketTab(
    isLoggedIn: Boolean,
    currentPin: String,
    currentLocality: String,
    appBanners: List<AppBanner>,
    eligibleCoupons: List<CouponOffer>,
    appliedCouponCode: String,
    dynamicCategories: List<CatalogCategory>,
    dynamicSubCategories: List<CatalogSubCategory>,
    serviceableVendors: List<Vendor>,
    filteredVendors: List<Vendor>,
    products: List<Product>,
    recentlyOrdered: List<Product>,
    cartQuantities: Map<String, Int>,
    selectedCategoryCode: String?,
    selectedSubCategoryName: String?,
    filterConfig: CustomerFilterConfig,
    activeFilters: CustomerActiveFilters,
    sortOption: ProductSortOption,
    vegModeOn: Boolean,
    vegModeEnabled: Boolean,
    nonVegModeEnabled: Boolean,
    onSelectCategoryCode: (String?) -> Unit,
    onSelectSubCategoryName: (String?) -> Unit,
    onOpenCategoryPage: (String?, String) -> Unit,
    onOpenShopPage: (Vendor) -> Unit,
    onOpenFilterSheet: () -> Unit,
    onToggleFilterOption: (CustomerFilterOption) -> Unit,
    onClearAllFilters: () -> Unit,
    onToggleCustomerVegMode: (Boolean) -> Unit,
    onSelectAllDietaryMode: () -> Unit,
    onSelectVegOnlyMode: () -> Unit,
    onSelectNonVegOnlyMode: () -> Unit,
    onToggleVegMode: (Boolean) -> Unit,
    onToggleNonVegMode: (Boolean) -> Unit,
    onApplyCouponCode: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onChangeLocation: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenTerms: () -> Unit = {},
    onOpenRefundRules: () -> Unit = {}
) {
    val strings = LocalAppStrings.current
    val categoryDisplayItems = remember(dynamicCategories) {
        if (dynamicCategories.isNotEmpty()) {
            dynamicCategories.sortedBy { it.sortOrder }
        } else {
            StoreCategory.entries.map { sc ->
                CatalogCategory(
                    id = sc.name,
                    code = sc.name,
                    name = sc.label,
                    iconName = "Category",
                    imageData = null,
                    sortOrder = sc.ordinal
                )
            }
        }
    }

    val displayBanners = remember(appBanners) {
        appBanners.sortedBy { it.sortOrder }.take(10)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 92.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Single Category Showcase Row
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.whatsOnMind, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    item {
                        CategoryStoryBubble(
                            label = "All",
                            imageData = null,
                            imageUrl = null,
                            iconName = null,
                            categoryCode = "ALL",
                            fallbackResId = R.drawable.ic_aaharee_logo,
                            selected = selectedCategoryCode == null,
                            onClick = { onOpenCategoryPage(null, "All Categories") }
                        )
                    }
                    items(categoryDisplayItems, key = { it.code }) { cat ->
                        CategoryStoryBubble(
                            label = cat.name,
                            imageData = cat.imageData,
                            imageUrl = cat.imageUrl,
                            iconName = cat.iconName,
                            categoryCode = cat.code,
                            fallbackResId = null,
                            selected = selectedCategoryCode.equals(cat.code, ignoreCase = true),
                            onClick = { onOpenCategoryPage(cat.code, cat.name) }
                        )
                    }
                }
            }
        }

        // Dynamic Admin App Banners Auto-Carousel (shows one by one automatically) or Default Hero
        item {
            if (displayBanners.isNotEmpty()) {
                val pagerState = rememberPagerState(pageCount = { displayBanners.size })
                LaunchedEffect(displayBanners.size, pagerState.isScrollInProgress) {
                    if (displayBanners.size > 1 && !pagerState.isScrollInProgress) {
                        while (true) {
                            delay(3500L)
                            val nextPage = (pagerState.currentPage + 1) % displayBanners.size
                            pagerState.animateScrollToPage(nextPage)
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalPager(
                        state = pagerState,
                        pageSpacing = 12.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("app_banner_auto_pager")
                    ) { page ->
                        val banner = displayBanners[page]
                        val decodedBanner = remember(banner.imageData) { ImageUtils.decodeBase64ToImageBitmap(banner.imageData) }
                        val bannerExt = LocalEmoKartExtendedColors.current
                        val bannerContentDesc = banner.title.ifBlank {
                            banner.subtitle?.takeIf { it.isNotBlank() }
                                ?: banner.badgeText?.takeIf { it.isNotBlank() }
                                ?: "Promotional banner"
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, bannerExt.bannerBorder, RoundedCornerShape(12.dp))
                                .clickable {
                                    if (!banner.targetCategoryCode.isNullOrBlank()) {
                                        val matchedCategoryLabel = categoryDisplayItems.firstOrNull {
                                            it.code.equals(banner.targetCategoryCode, ignoreCase = true)
                                        }?.name
                                        onOpenCategoryPage(
                                            banner.targetCategoryCode,
                                            banner.title.ifBlank { matchedCategoryLabel ?: banner.targetCategoryCode }
                                        )
                                    } else {
                                        onChangeLocation()
                                    }
                                }
                                .testTag("app_banner_${banner.id}")
                        ) {
                            if (decodedBanner != null) {
                                Image(
                                    bitmap = decodedBanner,
                                    contentDescription = bannerContentDesc,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.img_hero_delivery),
                                    contentDescription = bannerContentDesc,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                            val cleanBadge = sanitizeBannerOverlayText(banner.badgeText)
                            val cleanTitle = sanitizeBannerOverlayText(banner.title)
                            val cleanSubtitle = sanitizeBannerOverlayText(banner.subtitle)
                            val hasOverlayText = cleanBadge != null || cleanTitle != null || cleanSubtitle != null
                            val ext = LocalEmoKartExtendedColors.current
                            if (hasOverlayText) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    ext.bannerScrimStart,
                                                    ext.bannerScrimEnd
                                                )
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.CenterStart)
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (cleanBadge != null) {
                                        Surface(color = ext.amberAccent, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                cleanBadge,
                                                color = ext.onAmberAccent,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    if (cleanTitle != null) {
                                        Text(
                                            cleanTitle,
                                            color = Color.White,
                                            style = MaterialTheme.typography.titleLarge,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (cleanSubtitle != null) {
                                        Text(
                                            cleanSubtitle,
                                            color = Color.White.copy(alpha = 0.92f),
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (displayBanners.size > 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(displayBanners.size) { idx ->
                                val isCurrent = pagerState.currentPage == idx
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .height(6.dp)
                                        .width(if (isCurrent) 20.dp else 6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isCurrent) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
                                        )
                                )
                            }
                        }
                    }
                }
            } else {
                val ext = LocalEmoKartExtendedColors.current
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, ext.bannerBorder, RoundedCornerShape(12.dp))
                        .clickable { onChangeLocation() }
                        .testTag("default_hero_banner")
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_hero_delivery),
                        contentDescription = "Aaharee Express Delivery",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        ext.bannerScrimStart,
                                        ext.bannerScrimEnd
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            strings.bannerHeadline,
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            strings.bannerSubtitle,
                            color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Compact Location-Based Coupons & Offers Carousel (shows only offers active at customer's location)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val offerExt = LocalEmoKartExtendedColors.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = offerExt.amberText, modifier = Modifier.size(15.dp))
                        Text(
                            strings.offersForYou,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = if (eligibleCoupons.isNotEmpty()) "${eligibleCoupons.size} active" else "0 active",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (eligibleCoupons.isNotEmpty()) offerExt.statusSuccess else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (eligibleCoupons.isEmpty()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("offers_empty_location_card"),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.LocalOffer,
                                        contentDescription = "No offers available",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.noOffersAtLocation,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (currentPin.isNotBlank()) {
                                        val areaPart = currentLocality.takeIf { it.isNotBlank() && !it.equals("PIN $currentPin", ignoreCase = true) }
                                        if (areaPart != null) "Location: $areaPart ($currentPin)" else "Location PIN: $currentPin"
                                    } else {
                                        "Set your delivery PIN code to check local offers."
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(eligibleCoupons, key = { "offer_${it.id}" }) { coupon ->
                            val isSelected = appliedCouponCode.equals(coupon.code, ignoreCase = true)
                            Card(
                                modifier = Modifier
                                    .width(224.dp)
                                    .testTag("customer_offer_card_${coupon.code}"),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) offerExt.statusSuccessBg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(color = offerExt.amberAccent, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                coupon.headlineBenefit(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = offerExt.onAmberAccent,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                        ) {
                                            Text(
                                                coupon.code,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(1.dp)
                                        ) {
                                            Text(
                                                coupon.title,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                buildString {
                                                    if (coupon.minOrderAmount > 0.0) append("Min ${FormatUtils.inr(coupon.minOrderAmount)} • ")
                                                    append(coupon.locationSummary())
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .minimumInteractiveComponentSize()
                                                .clickable { onApplyCouponCode(coupon.code) }
                                                .testTag("customer_apply_offer_${coupon.code}"),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (isSelected) offerExt.statusSuccess else MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = if (isSelected) "Applied ✓" else "Apply",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Compact Single-Row Dietary Mode Selector: All | Veg | Non-Veg
        val vegOnlyActive = (isLoggedIn && vegModeOn) || (vegModeEnabled && !nonVegModeEnabled)
        val nonVegOnlyActive = !vegOnlyActive && !vegModeEnabled && nonVegModeEnabled
        val allModeActive = !vegOnlyActive && vegModeEnabled && nonVegModeEnabled

        if (filterConfig.showDietarySection) {
            item {
                val ext = LocalEmoKartExtendedColors.current
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // All Mode Pill (shows ALL shops & restaurants)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectAllDietaryMode() }
                            .testTag("all_dietary_mode_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (allModeActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (allModeActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GridView,
                                    contentDescription = "All restaurants and shops",
                                    tint = if (allModeActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "All",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (allModeActive) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Veg Mode Pill (shows ONLY vegetarian shops & restaurants)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable {
                                if (vegOnlyActive) onSelectAllDietaryMode() else onSelectVegOnlyMode()
                            }
                            .testTag("veg_mode_switch"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (vegOnlyActive) ext.vegToggleBg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (vegOnlyActive) 1.5.dp else 1.dp,
                                color = if (vegOnlyActive) ext.vegToggleBorder else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                DietaryTypeBadge(foodType = "VEG")
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Veg",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (vegOnlyActive) ext.onStatusSuccessBg else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    // Non-Veg Mode Pill (shows ONLY non-veg shops & restaurants)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .clickable {
                                if (nonVegOnlyActive) onSelectAllDietaryMode() else onSelectNonVegOnlyMode()
                            }
                            .testTag("non_veg_mode_switch"),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (nonVegOnlyActive) ext.nonVegToggleBg else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (nonVegOnlyActive) 1.5.dp else 1.dp,
                                color = if (nonVegOnlyActive) ext.nonVegToggleBorder else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(38.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                DietaryTypeBadge(foodType = "NON_VEG")
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = "Non-Veg",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (nonVegOnlyActive) ext.onStatusErrorBg else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        if (serviceableVendors.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth().testTag("market_coming_soon_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            when {
                                vegOnlyActive -> "No Vegetarian shops or restaurants found in PIN $currentPin right now."
                                nonVegOnlyActive -> "No Non-Veg shops or restaurants found in PIN $currentPin right now."
                                else -> "Service is not available in your area (PIN $currentPin), we are coming soon!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            when {
                                vegOnlyActive || nonVegOnlyActive ->
                                    "Tap All mode above to view all shops & restaurants, or switch to another PIN code."
                                else ->
                                    "No active approved vendors currently serve PIN $currentPin. Tap below to enter another PIN code, use Google Address suggestions, or switch on GPS."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onChangeLocation) {
                                Text("Change Location / PIN")
                            }
                            if (vegOnlyActive || nonVegOnlyActive) {
                                OutlinedButton(
                                    onClick = onSelectAllDietaryMode,
                                    modifier = Modifier.testTag("empty_state_show_all_shops_button")
                                ) {
                                    Text("Show All")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Admin-Customizable Customer Quick Filter Bar + Filter Sheet Trigger
            if (filterConfig.filtersBarEnabled) {
                item {
                    CustomerQuickFilterBar(
                        config = filterConfig,
                        activeFilters = activeFilters,
                        sortOption = sortOption,
                        onOpenFilterSheet = onOpenFilterSheet,
                        onToggleOption = onToggleFilterOption,
                        onClearAll = onClearAllFilters
                    )
                }
            }

            // Recently Ordered Carousel (Compact Mini-Strip)
            if (recentlyOrdered.isNotEmpty()) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.testTag("order_again_section")
                    ) {
                        Text(
                            "Order Again",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(recentlyOrdered, key = { "recent_${it.id}" }) { prod ->
                                val qty = cartQuantities[prod.id] ?: 0
                                val cardExt = LocalEmoKartExtendedColors.current
                                Card(
                                    modifier = Modifier
                                        .width(214.dp)
                                        .testTag("order_again_card_${prod.id}"),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.2.dp, cardExt.cardGlowBorder)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        ProductOrVendorImage(
                                            imageData = prod.imageData,
                                            category = prod.category,
                                            contentDescription = prod.name,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                if (prod.category == "FOOD" || prod.category == "BAKERY") {
                                                    DietaryTypeBadge(foodType = prod.foodType)
                                                }
                                                Text(
                                                    prod.name,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                FormatUtils.inr(prod.price),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        if (qty <= 0) {
                                            Surface(
                                                onClick = { onAddToCart(prod) },
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier
                                                    .defaultMinSize(minWidth = 48.dp, minHeight = 36.dp)
                                                    .testTag("order_again_add_${prod.id}")
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                                ) {
                                                    Text(
                                                        "+ Add",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = MaterialTheme.colorScheme.onPrimary
                                                    )
                                                }
                                            }
                                        } else {
                                            Surface(
                                                color = MaterialTheme.colorScheme.primary,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.height(34.dp)
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { onUpdateQty(prod.id, -1) },
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .testTag("order_again_dec_${prod.id}")
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Remove,
                                                            contentDescription = "Decrease quantity",
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    Text(
                                                        "$qty",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onPrimary,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    IconButton(
                                                        onClick = { onUpdateQty(prod.id, 1) },
                                                        modifier = Modifier
                                                            .size(30.dp)
                                                            .testTag("order_again_inc_${prod.id}")
                                                    ) {
                                                        Icon(
                                                            Icons.Rounded.Add,
                                                            contentDescription = "Increase quantity",
                                                            tint = MaterialTheme.colorScheme.onPrimary,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Zomato Restaurant/Store Cards
            item {
                Text(
                    when {
                        vegOnlyActive -> "Vegetarian Shops & Restaurants (${filteredVendors.size})"
                        nonVegOnlyActive -> "Non-Veg Shops & Restaurants (${filteredVendors.size})"
                        else -> "Popular Shops Around You (${filteredVendors.size})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            item {
                if (filteredVendors.isEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                when {
                                    vegOnlyActive -> "No vegetarian shops match your active filters."
                                    nonVegOnlyActive -> "No non-veg shops match your active filters."
                                    else -> "No stores match your active filters."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = {
                                onSelectAllDietaryMode()
                                onClearAllFilters()
                            }) {
                                Text(if (!allModeActive) "Show All" else "Reset Filters")
                            }
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(filteredVendors, key = { it.id }) { vendor ->
                        val vendorBestOffer = remember(products, vendor.id) {
                            val vp = products.filter { it.vendorId == vendor.id }
                            vp.firstNotNullOfOrNull { it.offerTag?.takeIf { t -> t.isNotBlank() } }
                                ?: vp.maxOfOrNull { it.effectiveDiscountPercent() }?.takeIf { it > 0 }?.let { "UP TO $it% OFF" }
                        }
                        val shopExt = LocalEmoKartExtendedColors.current
                        Card(
                            modifier = Modifier
                                .width(248.dp)
                                .clickable { onOpenShopPage(vendor) }
                                .testTag("shop_card_${vendor.id}"),
                            shape = RoundedCornerShape(12.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = if (shopExt.isDark) 0.dp else 1.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column {
                                Box {
                                    ProductOrVendorImage(
                                        imageData = vendor.imageData,
                                        category = vendor.category,
                                        contentDescription = vendor.shopName,
                                        modifier = Modifier.fillMaxWidth().height(118.dp)
                                    )
                                    if (vendorBestOffer != null) {
                                        Surface(
                                            color = shopExt.amberAccent,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                                        ) {
                                            Text(
                                                vendorBestOffer,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = shopExt.onAmberAccent,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = Color.White, modifier = Modifier.size(12.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text("25-30 mins", style = MaterialTheme.typography.labelSmall, color = Color.White)
                                        }
                                    }
                                    VendorDietaryBadge(
                                        dietaryType = vendor.dietaryType,
                                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp)
                                    )
                                }
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            vendor.shopName,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        StarRatingBadge(vendor.rating, vendor.ratingCount)
                                    }
                                    Text(
                                        "${vendor.effectiveCategories().joinToString(" • ")} • ${vendor.locality}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "View Menu & Products →",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
                }
            }

            // Zomato Menu / Fresh Products List
            item {
                Text("Recommended Menu & Essentials (${products.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            if (products.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                when {
                                    !vegModeEnabled && !nonVegModeEnabled && !vegModeOn ->
                                        "Dietary filters are OFF. Tap All, Veg, or Non-Veg above to view items."
                                    vegOnlyActive ->
                                        "No vegetarian restaurant items match your filter in PIN $currentPin yet."
                                    nonVegOnlyActive ->
                                        "No non-veg restaurant items match your filter in PIN $currentPin yet."
                                    else ->
                                        "No approved products match your filter in PIN $currentPin yet."
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!allModeActive) {
                                    OutlinedButton(
                                        onClick = onSelectAllDietaryMode,
                                        modifier = Modifier.testTag("empty_products_show_all_button")
                                    ) {
                                        Text("Show All")
                                    }
                                }
                                if (activeFilters.isAnyActive(filterConfig, sortOption)) {
                                    OutlinedButton(onClick = onClearAllFilters) {
                                        Text("Clear Active Filters")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                items(products, key = { it.id }) { prod ->
                    val qty = cartQuantities[prod.id] ?: 0
                    val prodExt = LocalEmoKartExtendedColors.current
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = if (prodExt.isDark) 0.dp else 1.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (prod.category == "FOOD" || prod.category == "BAKERY") {
                                        DietaryTypeBadge(foodType = prod.foodType, showLabel = true)
                                    }
                                    StarRatingBadge(prod.rating, prod.ratingCount)
                                    Text(
                                        prod.vendorName,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    prod.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "${FormatUtils.inr(prod.price)} • ${prod.unit}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = prodExt.priceHighlight
                                    )
                                    if (prod.mrpPrice != null && prod.mrpPrice > prod.price) {
                                        Text(
                                            FormatUtils.inr(prod.mrpPrice),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textDecoration = TextDecoration.LineThrough
                                        )
                                    }
                                    val effectiveDisc = prod.effectiveDiscountPercent()
                                    if (effectiveDisc > 0) {
                                        Surface(
                                            color = prodExt.amberAccent,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                "$effectiveDisc% OFF",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = prodExt.onAmberAccent,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (!prod.offerTag.isNullOrBlank()) {
                                    Surface(
                                        color = prodExt.amberAccent,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = prodExt.onAmberAccent, modifier = Modifier.size(11.dp))
                                            Text(
                                                prod.offerTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = prodExt.onAmberAccent,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                                if (!prod.available || (prod.stockQty != null && prod.stockQty <= 5)) {
                                    com.example.ui.components.StockAvailabilityBadge(
                                        available = prod.available,
                                        stockQty = prod.stockQty
                                    )
                                }
                                if (!prod.description.isNullOrBlank()) {
                                    Text(
                                        prod.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ProductOrVendorImage(
                                    imageData = prod.imageData,
                                    category = prod.category,
                                    contentDescription = prod.name,
                                    modifier = Modifier
                                        .size(92.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                                )
                                ZomatoAddStepper(
                                    quantity = qty,
                                    onAdd = { onAddToCart(prod) },
                                    onDelta = { onUpdateQty(prod.id, it) },
                                    modifier = Modifier.testTag("add_to_cart_${prod.id}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Google Play Policy & Privacy Disclosure Footer (accessible to guests and signed-in users)
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 12.dp)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "Aaharee • Privacy & Policy Compliance",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "Foreground location only for local store discovery • Zero-permission Photo Picker • No personal data sold • In-app Account Deletion available in Profile.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = onOpenPrivacyPolicy,
                            modifier = Modifier.testTag("home_privacy_policy_button")
                        ) {
                            Text("Privacy Policy", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = onOpenTerms,
                            modifier = Modifier.testTag("home_terms_button")
                        ) {
                            Text("Terms", style = MaterialTheme.typography.labelMedium)
                        }
                        TextButton(
                            onClick = onOpenRefundRules,
                            modifier = Modifier.testTag("home_refund_policy_button")
                        ) {
                            Text("Refunds", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CategoryStoryBubble(
    label: String,
    imageData: String?,
    imageUrl: String? = null,
    iconName: String?,
    categoryCode: String,
    fallbackResId: Int?,
    selected: Boolean,
    onClick: () -> Unit
) {
    val ext = LocalEmoKartExtendedColors.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp)
            .testTag("category_bubble_${categoryCode.lowercase()}")
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.surface
                )
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                )
                .padding(4.dp)
        ) {
            if (fallbackResId != null) {
                Image(
                    painter = painterResource(fallbackResId),
                    contentDescription = label,
                    modifier = Modifier.fillMaxSize().clip(CircleShape),
                    contentScale = ContentScale.Crop
                )
            } else {
                CategoryVisualAvatar(
                    imageData = imageData,
                    imageUrl = imageUrl,
                    iconName = iconName,
                    categoryCode = categoryCode,
                    contentDescription = label,
                    modifier = Modifier.fillMaxSize().clip(CircleShape)
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) ext.statusSuccess else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ZomatoAddStepper(
    quantity: Int,
    onAdd: () -> Unit,
    onDelta: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ext = LocalEmoKartExtendedColors.current
    if (quantity <= 0) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(8.dp))
                .background(ext.addButtonStart)
                .clickable(onClick = onAdd)
                .defaultMinSize(minWidth = 80.dp, minHeight = 48.dp)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "ADD +",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.ExtraBold,
                color = ext.onAddButton
            )
        }
    } else {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(8.dp),
            modifier = modifier
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onDelta(-1) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Decrease quantity", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                }
                Text(
                    "$quantity",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
                IconButton(onClick = { onDelta(1) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Increase quantity", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomerCartCheckoutTab(
    account: Account?,
    currentPin: String,
    currentLocality: String,
    currentFullAddress: String = "",
    customerLat: Double,
    customerLng: Double,
    cartVendor: Vendor?,
    deliverySettings: DeliverySettings,
    paymentGatewayConfig: PaymentGatewayPublicConfig,
    activeGatewaySession: ActiveGatewayCheckoutSession?,
    gatewayCheckoutBusy: Boolean,
    placingOrder: Boolean,
    commissionEngine: CommissionEngineSettings,
    legalSettings: com.example.model.LegalSettings = com.example.model.LegalSettings(),
    googleMapsApiKey: String,
    cart: List<CartItem>,
    tipAmount: Double,
    activeCoupons: List<CouponOffer>,
    eligibleCoupons: List<CouponOffer>,
    appliedCouponCode: String,
    onApplyCouponCode: (String) -> Unit,
    onClearCoupon: () -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onSetTip: (Double) -> Unit,
    onLocationSelected: (com.example.location.DetectedLocation) -> Unit,
    onRequireAuth: () -> Unit,
    onStartGatewayCheckout: (address: String, gateway: PaymentGatewayProvider, subMethod: GatewayPaymentMethod, applyWallet: Boolean, appliedCoupon: CouponOffer?) -> Unit,
    onDismissPendingSession: () -> Unit,
    onPlaceOrder: (address: String, paymentMethod: String, applyWallet: Boolean, upiRef: String?, appliedCoupon: CouponOffer?) -> Unit
) {
    val context = LocalContext.current
    val strings = LocalAppStrings.current
    var deliveryAddress by remember {
        mutableStateOf(
            account?.address?.takeIf { it.isNotBlank() }
                ?: currentFullAddress.ifBlank { currentLocality }
        )
    }
    LaunchedEffect(account?.id) {
        val savedAddr = account?.address?.takeIf { it.isNotBlank() }
        if (savedAddr != null && deliveryAddress.isBlank()) {
            deliveryAddress = savedAddr
        }
    }
    var customTipText by remember { mutableStateOf("") }
    var useWallet by remember { mutableStateOf(false) }
    var couponInput by remember(appliedCouponCode) { mutableStateOf(appliedCouponCode) }
    var checkoutLegalAccepted by remember { mutableStateOf(false) }
    var checkoutLegalDialog by remember { mutableStateOf<Pair<String, String>?>(null) }

    val isCodAllowedForAccount = deliverySettings.codEnabled && !(account?.codDisabled == true)
    val isAccountSuspended = account?.blocked == true
    val blockedUntilMs = account?.blockedUntil?.toDate()?.time
    val isAccountTemporarilyBlocked = blockedUntilMs != null && blockedUntilMs > System.currentTimeMillis()
    val isOrderingBlocked = isAccountSuspended || isAccountTemporarilyBlocked

    val selectableGateways = remember(paymentGatewayConfig) {
        paymentGatewayConfig.checkoutSelectableGateways()
    }
    fun resolveDefaultOption(): String = when {
        selectableGateways.isNotEmpty() -> selectableGateways.first().code
        isCodAllowedForAccount -> "COD"
        else -> "ONLINE"
    }

    var paymentMethod by remember { mutableStateOf(resolveDefaultOption()) }
    var selectedGatewaySubMethod by remember { mutableStateOf(GatewayPaymentMethod.UPI) }

    LaunchedEffect(selectableGateways, isCodAllowedForAccount) {
        val allowed = buildList {
            selectableGateways.forEach { add(it.code) }
            if (isCodAllowedForAccount) add("COD")
            if (selectableGateways.isEmpty()) add("ONLINE")
        }
        if (paymentMethod !in allowed) {
            paymentMethod = allowed.firstOrNull() ?: "ONLINE"
        }
    }

    val selectedGatewayProvider = remember(paymentMethod, selectableGateways) {
        selectableGateways.firstOrNull { it.code == paymentMethod }
    }
    val availableSubMethods = remember(selectedGatewayProvider, paymentGatewayConfig) {
        selectedGatewayProvider?.let { paymentGatewayConfig.methodsFor(it) } ?: emptyList()
    }
    LaunchedEffect(availableSubMethods) {
        if (availableSubMethods.isNotEmpty() && selectedGatewaySubMethod !in availableSubMethods) {
            selectedGatewaySubMethod = availableSubMethods.first()
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(strings.cartCheckout, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        if (cart.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ShoppingBag, contentDescription = null, modifier = Modifier.size(40.dp), tint = MaterialTheme.colorScheme.primary)
                        Text("Your Aaharee basket is empty", style = MaterialTheme.typography.titleMedium)
                        Text("Explore local Food, Grocery & Fresh Sabzi on the Explore tab.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        } else {
            items(cart, key = { it.product.id }) { item ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.product.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text("${FormatUtils.inr(item.product.price)} × ${item.quantity}", style = MaterialTheme.typography.bodySmall)
                        }
                        ZomatoAddStepper(
                            quantity = item.quantity,
                            onAdd = { onUpdateQty(item.product.id, 1) },
                            onDelta = { onUpdateQty(item.product.id, it) }
                        )
                    }
                }
            }

            // Tip your Delivery Partner
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Tip your Delivery Partner", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${commissionEngine.tipPassThroughPercent.toInt()}% of your tip goes directly to your delivery partner's payout.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0.0, 20.0, 50.0, 100.0).forEach { preset ->
                                FilterChip(
                                    selected = tipAmount == preset && customTipText.isBlank(),
                                    onClick = {
                                        customTipText = ""
                                        onSetTip(preset)
                                    },
                                    label = { Text(if (preset == 0.0) "None" else "₹${preset.toInt()}") }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = customTipText,
                            onValueChange = { raw ->
                                val filtered = raw.filter { it.isDigit() || it == '.' }
                                customTipText = filtered
                                onSetTip(filtered.toDoubleOrNull() ?: 0.0)
                            },
                            label = { Text("Custom Tip Amount (₹)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("custom_tip_input")
                        )
                    }
                }
            }

            // Payment Method, Coupon Applier, Delivery Threshold Banners, Address & Itemized Bill Summary
            item {
                val subtotal = cart.sumOf { it.product.price * it.quantity }
                val walletDiscount = if (account != null && useWallet) minOf(account.walletBalance, subtotal * 0.25) else 0.0
                val effectiveVendor = cartVendor ?: Vendor(
                    id = cart.first().product.vendorId,
                    shopName = cart.first().product.vendorName,
                    category = cart.first().product.category,
                    latitude = customerLat,
                    longitude = customerLng
                )
                val distKm = GeoUtils.haversineKm(effectiveVendor.latitude, effectiveVendor.longitude, customerLat, customerLng)
                val primaryCategory = cart.first().product.category.ifBlank { effectiveVendor.category }
                val prelimDeliveryFee = if (deliverySettings.freeDeliveryAmount > 0.0 && subtotal >= deliverySettings.freeDeliveryAmount) {
                    0.0
                } else {
                    kotlin.math.round((deliverySettings.baseDeliveryCharge + (kotlin.math.round(distKm.coerceAtLeast(0.0) * 10.0) / 10.0) * deliverySettings.perKmCharge).coerceAtLeast(0.0) * 100.0) / 100.0
                }
                val selectedCoupon = remember(appliedCouponCode, activeCoupons) {
                    appliedCouponCode.takeIf { it.isNotBlank() }?.let { code ->
                        activeCoupons.firstOrNull { it.code.equals(code, ignoreCase = true) }
                    }
                }
                val couponEval = remember(selectedCoupon, subtotal, prelimDeliveryFee, currentPin, currentLocality, currentFullAddress, primaryCategory) {
                    selectedCoupon?.let {
                        CouponCalculator.evaluate(
                            coupon = it,
                            subtotal = subtotal,
                            deliveryFee = prelimDeliveryFee,
                            pinCode = currentPin,
                            locality = currentLocality,
                            primaryCategory = primaryCategory,
                            fullAddress = currentFullAddress
                        )
                    }
                }
                val couponDiscount = if (couponEval?.applicable == true) couponEval.discountAmount else 0.0
                val totalDiscount = walletDiscount + couponDiscount

                val breakdown = OrderFinancialCalculator.compute(
                    vendor = effectiveVendor,
                    primaryCategory = primaryCategory,
                    subtotal = subtotal,
                    distanceKmRaw = distKm,
                    tipAmount = tipAmount,
                    discountAmount = totalDiscount,
                    delivery = deliverySettings,
                    engine = commissionEngine,
                    pendingCancellationFeeDue = account?.pendingCancellationFee?.coerceAtLeast(0.0) ?: 0.0,
                    deliveryPinCode = currentPin
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Apply Coupon / Location Discount Card
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, if (couponEval?.applicable == true) ZomatoEmerald else MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = ZomatoRed, modifier = Modifier.size(18.dp))
                                    Text(strings.applyCoupon, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                if (selectedCoupon != null) {
                                    TextButton(onClick = {
                                        couponInput = ""
                                        onClearCoupon()
                                    }) { Text("Remove") }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = couponInput,
                                    onValueChange = { couponInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(24) },
                                    placeholder = { Text("Enter coupon code") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("checkout_coupon_input")
                                )
                                Button(
                                    onClick = { onApplyCouponCode(couponInput) },
                                    enabled = couponInput.trim().length >= 3,
                                    colors = AahareeControlDefaults.accentButtonColors(),
                                    modifier = Modifier.height(52.dp).testTag("checkout_apply_coupon_button")
                                ) {
                                    Text("Apply")
                                }
                            }
                            if (eligibleCoupons.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(eligibleCoupons, key = { "chk_cpn_${it.id}" }) { c ->
                                        FilterChip(
                                            selected = appliedCouponCode.equals(c.code, ignoreCase = true),
                                            onClick = {
                                                couponInput = c.code
                                                onApplyCouponCode(c.code)
                                            },
                                            label = { Text("${c.code} • ${c.headlineBenefit()}") },
                                            modifier = Modifier.testTag("checkout_coupon_chip_${c.code}")
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("checkout_offers_empty_location")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocalOffer,
                                            contentDescription = "No offers available",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = strings.noOffersAtLocation,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            if (couponEval != null) {
                                Surface(
                                    color = if (couponEval.applicable) ZomatoEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.errorContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        couponEval.reason,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = if (couponEval.applicable) ZomatoEmerald else MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                    // Free Delivery Threshold Banner
                    if (deliverySettings.freeDeliveryAmount > 0) {
                        Surface(
                            color = if (breakdown.isFreeDelivery) ZomatoEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (breakdown.isFreeDelivery)
                                    "Free Delivery Unlocked! (Orders ≥ ${FormatUtils.inr(deliverySettings.freeDeliveryAmount)})"
                                else
                                    "Add ${FormatUtils.inr((deliverySettings.freeDeliveryAmount - subtotal).coerceAtLeast(0.0))} more for FREE Delivery!",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (breakdown.isFreeDelivery) ZomatoEmerald else MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Delivery Radius Warning
                    if (!breakdown.withinRadius) {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("checkout_radius_warning")
                        ) {
                            Text(
                                "Delivery Unavailable: ${effectiveVendor.shopName} is ${breakdown.distanceKm} km away (Max radius ${deliverySettings.deliveryRadiusKm} km).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // Minimum Order Warning
                    if (!breakdown.meetsMinOrder) {
                        val ruleLabel = if (deliverySettings.enableShopWiseMinOrder) "${effectiveVendor.shopName} min order" else "Global min order"
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().testTag("checkout_min_order_warning")
                        ) {
                            Text(
                                "$ruleLabel is ${FormatUtils.inr(breakdown.effectiveMinOrder)}. Add ${FormatUtils.inr((breakdown.effectiveMinOrder - subtotal).coerceAtLeast(0.0))} more to checkout.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GoogleAddressAutocompleteField(
                                value = deliveryAddress,
                                onValueChange = { deliveryAddress = it },
                                googleMapsApiKey = googleMapsApiKey,
                                label = "Delivery Address (PIN $currentPin • Google suggestions)",
                                onSuggestionSelected = { resolved ->
                                    deliveryAddress = resolved.fullAddress
                                    onLocationSelected(resolved)
                                },
                                testTag = "checkout_address_autocomplete"
                            )

                            // Failed or cancelled gateway payment recovery banner (preserves cart & allows retry or switching gateway)
                            if (activeGatewaySession != null && !activeGatewaySession.lastFailureMessage.isNullOrBlank()) {
                                val otherActiveGateways = selectableGateways.filter { it != activeGatewaySession.gateway }
                                Surface(
                                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                    modifier = Modifier.fillMaxWidth().testTag("checkout_payment_retry_banner")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Payment Incomplete — Order Pending",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            IconButton(
                                                onClick = onDismissPendingSession
                                            ) {
                                                Icon(Icons.Rounded.Close, contentDescription = "Dismiss payment alert", modifier = Modifier.size(18.dp))
                                            }
                                        }
                                        Text(
                                            activeGatewaySession.lastFailureMessage,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            "Your cart is untouched. Retry ${activeGatewaySession.gateway.displayName} or switch to another active payment option below.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Button(
                                                onClick = {
                                                    val validCoupon = if (couponEval?.applicable == true) selectedCoupon else null
                                                    onStartGatewayCheckout(
                                                        deliveryAddress,
                                                        activeGatewaySession.gateway,
                                                        activeGatewaySession.preferredMethod,
                                                        useWallet,
                                                        validCoupon
                                                    )
                                                },
                                                enabled = !gatewayCheckoutBusy,
                                                modifier = Modifier.testTag("checkout_retry_same_gateway_button")
                                            ) {
                                                Text("Retry ${activeGatewaySession.gateway.displayName}")
                                            }
                                            otherActiveGateways.forEach { altGw ->
                                                val altMethod = paymentGatewayConfig.methodsFor(altGw).firstOrNull() ?: GatewayPaymentMethod.UPI
                                                OutlinedButton(
                                                    onClick = {
                                                        paymentMethod = altGw.code
                                                        selectedGatewaySubMethod = altMethod
                                                        val validCoupon = if (couponEval?.applicable == true) selectedCoupon else null
                                                        onStartGatewayCheckout(
                                                            deliveryAddress,
                                                            altGw,
                                                            altMethod,
                                                            useWallet,
                                                            validCoupon
                                                        )
                                                    },
                                                    enabled = !gatewayCheckoutBusy,
                                                    modifier = Modifier.testTag("checkout_switch_gateway_${altGw.code.lowercase()}")
                                                ) {
                                                    Text("Switch to ${altGw.displayName}")
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Text("Payment Gateway & Method", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                            if (account?.codDisabled == true) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("checkout_cod_disabled_notice")
                                ) {
                                    Text(
                                        text = "Cash on Delivery is disabled for your account due to repeated cancellations. Please choose an online payment option.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                selectableGateways.forEach { gw ->
                                    val gwMode = paymentGatewayConfig.modeFor(gw)
                                    FilterChip(
                                        selected = paymentMethod == gw.code,
                                        onClick = { paymentMethod = gw.code },
                                        label = {
                                            Text(
                                                if (gwMode == GatewayEnvironmentMode.SANDBOX) "${gw.displayName} (Test)" else gw.displayName
                                            )
                                        },
                                        modifier = Modifier.testTag("payment_gateway_${gw.code.lowercase()}_chip")
                                    )
                                }
                                if (isCodAllowedForAccount) {
                                    FilterChip(
                                        selected = paymentMethod == "COD",
                                        onClick = { paymentMethod = "COD" },
                                        label = { Text("Cash on Delivery") },
                                        modifier = Modifier.testTag("payment_cod_chip")
                                    )
                                }
                                if (selectableGateways.isEmpty()) {
                                    FilterChip(
                                        selected = paymentMethod == "ONLINE",
                                        onClick = { paymentMethod = "ONLINE" },
                                        label = { Text("Card/NetBanking/Wallet/ UPI") },
                                        modifier = Modifier.testTag("payment_online_chip")
                                    )
                                }
                            }

                            if (selectedGatewayProvider != null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "Pay securely via ${selectedGatewayProvider.displayName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            if (paymentGatewayConfig.modeFor(selectedGatewayProvider) == GatewayEnvironmentMode.SANDBOX) {
                                                Surface(
                                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        "SANDBOX",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            "Select payment option (verified server-side before order confirmation):",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            availableSubMethods.forEach { method ->
                                                FilterChip(
                                                    selected = selectedGatewaySubMethod == method,
                                                    onClick = { selectedGatewaySubMethod = method },
                                                    label = { Text(method.label) },
                                                    modifier = Modifier.testTag("gateway_submethod_${method.code.lowercase()}")
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            if (!deliverySettings.codEnabled) {
                                Text(
                                    "Cash on Delivery is currently disabled by Admin.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.testTag("payment_cod_disabled_notice")
                                )
                            }

                            if (paymentMethod == "ONLINE" && selectedGatewayProvider == null) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                                    modifier = Modifier.fillMaxWidth().testTag("checkout_gateway_unconfigured_notice")
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            "Card/NetBanking/Wallet/ UPI Gateway Not Active",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            "Online Card/NetBanking/Wallet/ UPI checkout requires Razorpay or Paytm to be enabled in Admin -> Payment Gateways. Please choose Cash on Delivery or ask Admin to configure a payment gateway.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }

                            if (account != null && account.walletBalance > 0) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable { useWallet = !useWallet }
                                ) {
                                    Checkbox(checked = useWallet, onCheckedChange = { useWallet = it })
                                    Text("Use Referral Wallet (${FormatUtils.inr(account.walletBalance)} available)", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            HorizontalDivider()
                            BillRow("Item Subtotal", FormatUtils.inr(breakdown.subtotal))
                            BillRow(
                                label = "Packaging Charges",
                                value = if (breakdown.packagingFee > 0.0) FormatUtils.inr(breakdown.packagingFee) else "FREE"
                            )
                            BillRow(
                                label = if (breakdown.isFreeDelivery) "Delivery Fee (Free)" else "Delivery Fee (${breakdown.distanceKm} km)",
                                value = if (breakdown.isFreeDelivery) "FREE" else FormatUtils.inr(breakdown.deliveryFee)
                            )
                            if (breakdown.platformFee > 0) {
                                BillRow("Platform Fee", FormatUtils.inr(breakdown.platformFee))
                            }
                            if (breakdown.pendingCancellationFeeDue > 0.0) {
                                BillRow("Pending Cancellation Fee", FormatUtils.inr(breakdown.pendingCancellationFeeDue))
                                Text(
                                    "Unpaid stage-based cancellation fee from an earlier order. Settled automatically with this order.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.testTag("checkout_pending_cancellation_fee_note")
                                )
                            }
                            if (breakdown.orderGstAmount > 0.0) {
                                val gstPct = OrderBillPdfGenerator.formatPercent(breakdown.orderGstPercent)
                                val halfPct = OrderBillPdfGenerator.formatPercent(breakdown.orderGstPercent / 2.0)
                                BillRow(
                                    label = "GST ($gstPct% • CGST $halfPct% + SGST $halfPct%)",
                                    value = FormatUtils.inr(breakdown.orderGstAmount)
                                )
                            }
                            BillRow("Partner Tip", FormatUtils.inr(breakdown.tipAmount))
                            if (couponDiscount > 0 && selectedCoupon != null) {
                                BillRow("Coupon (${selectedCoupon.code})", "-${FormatUtils.inr(couponDiscount)}")
                            }
                            if (walletDiscount > 0) {
                                BillRow("Wallet Discount", "-${FormatUtils.inr(walletDiscount)}")
                            }
                            HorizontalDivider()
                            val displayMethodLabel = selectedGatewayProvider?.let { "${it.displayName} • ${selectedGatewaySubMethod.label}" }
                                ?: if (paymentMethod == "ONLINE") "Card/NetBanking/Wallet/ UPI" else paymentMethod
                            BillRow("Grand Total ($displayMethodLabel)", FormatUtils.inr(breakdown.totalAmount), bold = true)

                            CheckoutLegalConsentFooter(
                                accepted = checkoutLegalAccepted,
                                onAcceptedChange = { checkoutLegalAccepted = it },
                                onReadTerms = { checkoutLegalDialog = "Terms & Conditions" to legalSettings.termsAndConditions },
                                onReadPrivacy = { checkoutLegalDialog = "Privacy Policy" to legalSettings.privacyPolicy },
                                onReadRefund = { checkoutLegalDialog = "Refund Policy" to legalSettings.refundRules }
                            )

                            if (account == null) {
                                Button(
                                    onClick = onRequireAuth,
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("checkout_login_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("${strings.registerLogin} • ${strings.placeOrder}")
                                }
                            } else {
                                if (isOrderingBlocked) {
                                    val blockTitle = if (isAccountSuspended) {
                                        "Account Suspended"
                                    } else {
                                        "Ordering Temporarily Paused"
                                    }
                                    val blockMessage = if (isAccountSuspended) {
                                        "Your account has been suspended by Admin and cannot place new orders. Please contact Support."
                                    } else {
                                        val untilText = blockedUntilMs?.let { CancellationAbuseEngine.formatUnlockTime(it) } ?: "24 hours"
                                        "Due to repeated order cancellations, ordering is paused until $untilText. You can place orders again after this cooldown ends."
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_abuse_block_banner")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Text(
                                                blockTitle,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                            Text(
                                                blockMessage,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer
                                            )
                                        }
                                    }
                                }
                                if (!checkoutLegalAccepted && !isOrderingBlocked) {
                                    Text(
                                        text = "Tick the consent box above to accept the Terms, Privacy & Refund Policy before placing your order.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.testTag("checkout_consent_required_hint")
                                    )
                                }
                                val isUnconfiguredOnline = paymentMethod == "ONLINE" && selectedGatewayProvider == null
                                Button(
                                    onClick = {
                                        val validCoupon = if (couponEval?.applicable == true) selectedCoupon else null
                                        when {
                                            selectedGatewayProvider != null -> {
                                                onStartGatewayCheckout(
                                                    deliveryAddress,
                                                    selectedGatewayProvider,
                                                    selectedGatewaySubMethod,
                                                    useWallet,
                                                    validCoupon
                                                )
                                            }
                                            paymentMethod == "COD" -> {
                                                onPlaceOrder(deliveryAddress, "COD", useWallet, null, validCoupon)
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    enabled = breakdown.meetsMinOrder &&
                                        breakdown.withinRadius &&
                                        !gatewayCheckoutBusy &&
                                        !placingOrder &&
                                        checkoutLegalAccepted &&
                                        !isOrderingBlocked &&
                                        !isUnconfiguredOnline,
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("place_order_button")
                                ) {
                                    if (gatewayCheckoutBusy || placingOrder) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(if (gatewayCheckoutBusy) "Initializing Secure Payment..." else "Placing Order...")
                                    } else if (isOrderingBlocked) {
                                        Text(if (isAccountSuspended) "Account Suspended" else "Ordering Paused (Cooldown Active)")
                                    } else if (isUnconfiguredOnline) {
                                        Text("Payment Gateway Not Configured")
                                    } else if (selectedGatewayProvider != null) {
                                        Text("Pay via ${selectedGatewayProvider.displayName} • ${FormatUtils.inr(breakdown.totalAmount)}")
                                    } else {
                                        Text("${strings.placeOrder} • ${FormatUtils.inr(breakdown.totalAmount)}")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    checkoutLegalDialog?.let { (title, body) ->
        LegalDocumentDialog(
            title = title,
            body = body,
            onDismiss = { checkoutLegalDialog = null }
        )
    }
}

@Composable
private fun BillRow(label: String, value: String, bold: Boolean = false) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium)
        Text(
            value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
        )
    }
}

private fun sanitizeBannerOverlayText(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    val cleaned = raw
        .replace(Regex("(?i)\\bpin\\s*[:#-]?\\s*\\d*\\b"), "")
        .replace(Regex("(?i)\\b(on|for|of)\\s+foods?\\b"), "")
        .replace(Regex("(?i)\\bfoods?\\b"), "")
        .replace(Regex("^\\s*[&•|/,-]+\\s*"), "")
        .replace(Regex("\\s*[&•|/,-]+\\s*$"), "")
        .replace(Regex("\\s{2,}"), " ")
        .trim()
    return cleaned.takeIf { it.isNotBlank() }
}

