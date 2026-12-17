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
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HelpOutline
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
import androidx.compose.material3.Button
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
    account: Account?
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
    val googlePayConfig by vm.googlePayConfigSettings.collectAsStateWithLifecycle()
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

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.background,
                shadowElevation = 2.dp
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
                                painter = painterResource(R.drawable.ic_emokart_logo),
                                contentDescription = "EmoKart Logo",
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
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("header_admin_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.AdminPanelSettings,
                                        contentDescription = "Admin Login",
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text("Admin", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                }
                            } else {
                                IconButton(
                                    onClick = { showSupportDialog = true }
                                ) {
                                    Icon(Icons.Rounded.HelpOutline, contentDescription = "Help and support", modifier = Modifier.size(22.dp))
                                }
                                IconButton(
                                    onClick = { showNotificationsDialog = true }
                                ) {
                                    BadgedBox(
                                        badge = {
                                            if (unreadCount > 0) Badge { Text("$unreadCount") }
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
                                            .padding(end = 6.dp)
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                            .clickable { showFilterSheet = true }
                                            .testTag("header_filter_icon_button"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BadgedBox(
                                            badge = {
                                                if (activeFilterCount > 0) {
                                                    Badge(
                                                        containerColor = MaterialTheme.colorScheme.onPrimary,
                                                        contentColor = MaterialTheme.colorScheme.primary
                                                    ) {
                                                        Text("$activeFilterCount", fontWeight = FontWeight.Bold)
                                                    }
                                                }
                                            }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Tune,
                                                contentDescription = "Open customer filters",
                                                tint = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(26.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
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
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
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
                    onOpenFilterSheet = { showFilterSheet = true },
                    onToggleFilterOption = { vm.toggleCustomerFilterOption(it) },
                    onClearAllFilters = { vm.clearAllCustomerFilters() },
                    onToggleCustomerVegMode = { vm.setCustomerVegModeOn(it) },
                    onToggleVegMode = { vm.setVegMode(it) },
                    onToggleNonVegMode = { vm.setNonVegMode(it) },
                    onApplyCouponCode = { vm.applyCouponCode(it) },
                    onAddToCart = { vm.addToCart(it) },
                    onUpdateQty = { id, d -> vm.updateCartQuantity(id, d) },
                    onChangeLocation = { showLocationDialog = true }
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
                        googlePayConfig = googlePayConfig,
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
                        chatOrder = ord
                        vm.openOrderChat(ord.id)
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
                        chatOrder = ord
                        vm.openOrderChat(ord.id)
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
            onDismiss = { showNotificationsDialog = false }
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
            userName = account?.fullName ?: "EmoKart Guest",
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

    chatOrder?.let { ord ->
        OrderChatDialog(
            order = ord,
            viewerRole = "CUSTOMER",
            messages = activeChatMessages,
            currentAuthUid = activeSessionUid,
            onSendMessage = { channel, text -> vm.sendChatMessage(ord, channel, text) },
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
        var adminUser by remember { mutableStateOf("EmoKart@Admin") }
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
                Text(if (isResetMode) "Reset Admin Password" else "EmoKart Admin Login")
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
                                "Sign in with Google for live Admin access, or enter Demo Admin credentials directly below without Google Sign-In."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        GoogleSignInButton(
                            onAuthSuccess = {
                                resetError = null
                                vm.showMessage(
                                    if (isResetMode) "Google verified! Enter your new Admin password below."
                                    else "Google verified! Enter Admin credentials."
                                )
                            },
                            onAuthError = {
                                resetError = it
                                vm.showMessage(it, true)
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
                    }

                    OutlinedTextField(
                        value = adminUser,
                        onValueChange = {
                            adminUser = it
                            resetError = null
                        },
                        label = { Text("Admin Username") },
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
                                    vm.loginAdmin(adminUser, adminPass)
                                    showAdminLoginDialog = false
                                }
                                PasswordHasher.isDeveloperBypassUserId(adminUser) -> {
                                    vm.loginAdmin(adminUser, adminPass)
                                }
                                authUser == null -> {
                                    vm.showMessage("Please verify with Google first", true)
                                }
                                else -> {
                                    vm.loginAdmin(adminUser, adminPass)
                                    showAdminLoginDialog = false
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
    onOpenFilterSheet: () -> Unit,
    onToggleFilterOption: (CustomerFilterOption) -> Unit,
    onClearAllFilters: () -> Unit,
    onToggleCustomerVegMode: (Boolean) -> Unit,
    onToggleVegMode: (Boolean) -> Unit,
    onToggleNonVegMode: (Boolean) -> Unit,
    onApplyCouponCode: (String) -> Unit,
    onAddToCart: (Product) -> Unit,
    onUpdateQty: (String, Int) -> Unit,
    onChangeLocation: () -> Unit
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
        // Post-Login Veg Mode ON/OFF Switch (restricts hotels, restaurants & shops to Vegetarian only)
        if (isLoggedIn) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (vegModeOn) ZomatoEmerald.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.5.dp,
                        if (vegModeOn) ZomatoEmerald else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleCustomerVegMode(!vegModeOn) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            DietaryTypeBadge(foodType = "VEG")
                            Column {
                                Text(
                                    if (vegModeOn) "VEG MODE IS ON" else "Veg Mode",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = if (vegModeOn) ZomatoEmerald else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    if (vegModeOn) "Showing Pure Veg & Veg hotels, restaurants & shops only"
                                    else "Turn ON to see only vegetarian restaurants & shops",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Switch(
                            checked = vegModeOn,
                            onCheckedChange = onToggleCustomerVegMode,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = ZomatoEmerald
                            ),
                            modifier = Modifier.testTag("customer_veg_mode_switch")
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
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(164.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    if (!banner.targetCategoryCode.isNullOrBlank()) {
                                        onSelectCategoryCode(banner.targetCategoryCode)
                                    } else {
                                        onChangeLocation()
                                    }
                                }
                                .testTag("app_banner_${banner.id}")
                        ) {
                            if (decodedBanner != null) {
                                Image(
                                    bitmap = decodedBanner,
                                    contentDescription = banner.title,
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.img_hero_delivery),
                                    contentDescription = banner.title,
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
                                        Surface(color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(8.dp)) {
                                            Text(
                                                cleanBadge,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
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
                        .clip(RoundedCornerShape(20.dp))
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(20.dp))
                        .clickable { onChangeLocation() }
                        .testTag("default_hero_banner")
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_hero_delivery),
                        contentDescription = "EmoKart Express Delivery",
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
                            fallbackResId = R.drawable.ic_emokart_logo,
                            selected = selectedCategoryCode == null,
                            onClick = { onSelectCategoryCode(null) }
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
                            onClick = {
                                onSelectCategoryCode(
                                    if (selectedCategoryCode.equals(cat.code, ignoreCase = true)) null else cat.code
                                )
                            }
                        )
                    }
                }
            }
        }

        // Location-Based Coupons & Offers Carousel for Customer
        if (eligibleCoupons.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = ZomatoRed, modifier = Modifier.size(18.dp))
                            Text(
                                strings.offersForYou,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            "${eligibleCoupons.size} active",
                            style = MaterialTheme.typography.labelMedium,
                            color = ZomatoEmerald,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(eligibleCoupons, key = { "offer_${it.id}" }) { coupon ->
                            val isSelected = appliedCouponCode.equals(coupon.code, ignoreCase = true)
                            Card(
                                modifier = Modifier
                                    .width(248.dp)
                                    .testTag("customer_offer_card_${coupon.code}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) ZomatoEmerald.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface
                                ),
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) ZomatoEmerald else ZomatoRed.copy(alpha = 0.35f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(color = ZomatoRed, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                coupon.headlineBenefit(),
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                coupon.code,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        coupon.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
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
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        OutlinedButton(
                                            onClick = { onApplyCouponCode(coupon.code) },
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                                            modifier = Modifier
                                                .height(32.dp)
                                                .testTag("customer_apply_offer_${coupon.code}")
                                        ) {
                                            Text(
                                                if (isSelected) "Applied ✓" else strings.applyCoupon,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold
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

        // Dish-level Veg / Non-Veg Mode Toggles (shown when strict Post-Login Veg Mode is OFF & Admin enabled dietary filters)
        if ((!isLoggedIn || !vegModeOn) && filterConfig.showDietarySection) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (vegModeEnabled) ZomatoEmerald.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (vegModeEnabled) ZomatoEmerald else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onToggleVegMode(!vegModeEnabled) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DietaryTypeBadge(foodType = "VEG")
                                Column {
                                    Text("Veg Items", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (vegModeEnabled) "ON" else "OFF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (vegModeEnabled) ZomatoEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Switch(
                                checked = vegModeEnabled,
                                onCheckedChange = onToggleVegMode,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = ZomatoEmerald
                                ),
                                modifier = Modifier.testTag("veg_mode_switch")
                            )
                        }
                    }

                    val nonVegRed = Color(0xFFD32F2F)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (nonVegModeEnabled) nonVegRed.copy(alpha = 0.10f) else MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(
                            1.dp,
                            if (nonVegModeEnabled) nonVegRed else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onToggleNonVegMode(!nonVegModeEnabled) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                DietaryTypeBadge(foodType = "NON_VEG")
                                Column {
                                    Text("Non-Veg", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    Text(
                                        if (nonVegModeEnabled) "ON" else "OFF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (nonVegModeEnabled) nonVegRed else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Switch(
                                checked = nonVegModeEnabled,
                                onCheckedChange = onToggleNonVegMode,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = Color.White,
                                    checkedTrackColor = nonVegRed
                                ),
                                modifier = Modifier.testTag("non_veg_mode_switch")
                            )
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
                            if (isLoggedIn && vegModeOn) {
                                "No Pure Veg or Vegetarian shops found in PIN $currentPin right now."
                            } else {
                                "Service is not available in your area (PIN $currentPin), we are coming soon!"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (isLoggedIn && vegModeOn) {
                                "Turn OFF Veg Mode above to see all stores, or switch to another PIN code."
                            } else {
                                "No active approved vendors currently serve PIN $currentPin. Tap below to enter another PIN code, use Google Address suggestions, or switch on GPS."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = onChangeLocation) {
                                Text("Change Location / PIN")
                            }
                            if (isLoggedIn && vegModeOn) {
                                OutlinedButton(onClick = { onToggleCustomerVegMode(false) }) {
                                    Text("Turn Off Veg Mode")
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
                                Card(
                                    modifier = Modifier
                                        .width(214.dp)
                                        .testTag("order_again_card_${prod.id}"),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                    if (isLoggedIn && vegModeOn) "Vegetarian Hotels, Restaurants & Shops (${filteredVendors.size})"
                    else "Popular Shops Around You (${filteredVendors.size})",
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
                                "No stores match your active filters.",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onClearAllFilters) {
                                Text("Reset Filters")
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
                        Card(
                            modifier = Modifier.width(248.dp),
                            shape = RoundedCornerShape(18.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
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
                                            color = ZomatoEmerald,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                                        ) {
                                            Text(
                                                vendorBestOffer,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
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
                                if (!vegModeEnabled && !nonVegModeEnabled && !vegModeOn) {
                                    "Veg & Non-Veg item filters are both OFF. Turn ON an item filter above to view Food & Bakery items."
                                } else {
                                    "No approved products match your filter in PIN $currentPin yet."
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                            if (activeFilters.isAnyActive(filterConfig, sortOption)) {
                                OutlinedButton(onClick = onClearAllFilters) {
                                    Text("Clear Active Filters")
                                }
                            }
                        }
                    }
                }
            } else {
                items(products, key = { it.id }) { prod ->
                    val qty = cartQuantities[prod.id] ?: 0
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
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
                                        color = LocalEmoKartExtendedColors.current.priceHighlight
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
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                "$effectiveDisc% OFF",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.ExtraBold,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                if (!prod.offerTag.isNullOrBlank()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(6.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Icon(Icons.Rounded.LocalOffer, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(11.dp))
                                            Text(
                                                prod.offerTag,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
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
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .size(66.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 2.5.dp else 1.2.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                    shape = CircleShape
                )
                .padding(3.dp)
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
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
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
    if (quantity <= 0) {
        Button(
            onClick = onAdd,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = modifier
        ) {
            Text("ADD +", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold)
        }
    } else {
        Surface(
            color = MaterialTheme.colorScheme.primary,
            shape = RoundedCornerShape(10.dp),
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
    googlePayConfig: com.example.model.GooglePayConfigSettings,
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
        googlePayConfig.isReadyForCheckout() -> "GOOGLE_PAY"
        isCodAllowedForAccount -> "COD"
        googlePayConfig.googlePayEnabled -> "GOOGLE_PAY"
        else -> "ONLINE"
    }

    var paymentMethod by remember { mutableStateOf(resolveDefaultOption()) }
    var selectedGatewaySubMethod by remember { mutableStateOf(GatewayPaymentMethod.UPI) }

    LaunchedEffect(selectableGateways, googlePayConfig.googlePayEnabled, isCodAllowedForAccount) {
        val allowed = buildList {
            selectableGateways.forEach { add(it.code) }
            if (googlePayConfig.googlePayEnabled) add("GOOGLE_PAY")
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

    var googlePayRef by remember { mutableStateOf("") }
    var googlePayStatusMsg by remember { mutableStateOf<String?>(null) }
    var showGooglePayModal by remember { mutableStateOf(false) }
    var pendingGooglePayCoupon by remember { mutableStateOf<CouponOffer?>(null) }
    var pendingGooglePayAmount by remember { mutableStateOf(0.0) }

    fun launchGooglePayApp(amountInr: Double) {
        val tn = "${googlePayConfig.transactionNotePrefix} #${System.currentTimeMillis() % 100000}"
        val uri = Uri.parse("upi://pay").buildUpon()
            .appendQueryParameter("pa", googlePayConfig.merchantVpa.trim())
            .appendQueryParameter("pn", googlePayConfig.merchantName.ifBlank { "EmoKart Marketplace" })
            .appendQueryParameter("mc", googlePayConfig.merchantCategoryCode.ifBlank { "5411" })
            .appendQueryParameter("tn", tn)
            .appendQueryParameter("am", "%.2f".format(amountInr))
            .appendQueryParameter("cu", "INR")
            .build()
        val gpayIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.nbu.paisa.user")
        }
        val launchedDirect = runCatching {
            context.startActivity(gpayIntent)
            true
        }.getOrDefault(false)
        if (launchedDirect) {
            googlePayStatusMsg = "Google Pay opened. Complete payment in Google Pay and enter the Transaction Ref / UTR ID below to confirm your order."
        } else {
            val fallbackChooser = Intent.createChooser(
                Intent(Intent.ACTION_VIEW, uri),
                "Pay ${FormatUtils.inr(amountInr)} with Google Pay"
            )
            runCatching {
                context.startActivity(fallbackChooser)
                googlePayStatusMsg = "Google Pay app was not found directly; payment app chooser opened. Complete payment and enter the Transaction Ref / UTR ID below."
            }.onFailure {
                googlePayStatusMsg = "Google Pay app is not installed on this device. Copy the Google Pay Business VPA above to pay from another device, then enter your Transaction Ref / UTR ID below."
            }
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
                        Text("Your EmoKart basket is empty", style = MaterialTheme.typography.titleMedium)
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
                val couponEval = remember(selectedCoupon, subtotal, prelimDeliveryFee, currentPin, currentLocality, primaryCategory) {
                    selectedCoupon?.let {
                        CouponCalculator.evaluate(
                            coupon = it,
                            subtotal = subtotal,
                            deliveryFee = prelimDeliveryFee,
                            pinCode = currentPin,
                            locality = currentLocality,
                            primaryCategory = primaryCategory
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
                    pendingCancellationFeeDue = account?.pendingCancellationFee?.coerceAtLeast(0.0) ?: 0.0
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
                                if (googlePayConfig.googlePayEnabled) {
                                    FilterChip(
                                        selected = paymentMethod == "GOOGLE_PAY",
                                        onClick = { paymentMethod = "GOOGLE_PAY" },
                                        label = {
                                            Text(
                                                if (googlePayConfig.environment == "TEST" && googlePayConfig.isReadyForCheckout()) {
                                                    "Google Pay (Test)"
                                                } else {
                                                    "Google Pay"
                                                }
                                            )
                                        },
                                        modifier = Modifier.testTag("payment_google_pay_chip")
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
                                        label = { Text("Card / NetBanking") },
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
                                            "Card / NetBanking Gateway Not Active",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                        Text(
                                            "Online Card & NetBanking checkout requires Razorpay or Paytm to be enabled in Admin -> Payment Gateways. Please choose Google Pay or Cash on Delivery, or ask Admin to configure a payment gateway.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }

                            if (paymentMethod == "GOOGLE_PAY" && googlePayConfig.googlePayEnabled) {
                                if (googlePayConfig.isReadyForCheckout()) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_google_pay_ready_card")
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    "Pay with Google Pay (${googlePayConfig.merchantName})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (googlePayConfig.environment == "TEST") {
                                                    Surface(
                                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            "TEST",
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                "Google Pay VPA: ${googlePayConfig.merchantVpa} • Amount: ${FormatUtils.inr(breakdown.totalAmount)}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                            Text(
                                                "Tap Pay with Google Pay below to open Google Pay and verify your Transaction Ref / UTR ID before confirming the order.",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                } else {
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.75f),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary),
                                        modifier = Modifier.fillMaxWidth().testTag("checkout_google_pay_unconfigured_notice")
                                    ) {
                                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                "Google Pay Integration Pending Setup",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                            Text(
                                                "Google Pay merchant credentials have not been configured yet. Admin can activate Google Pay anytime under Admin -> Payment Gateways. Please select Cash on Delivery or another active payment option.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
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
                            if (breakdown.packagingFee > 0) {
                                BillRow("Packaging Fee", FormatUtils.inr(breakdown.packagingFee))
                            }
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
                                ?: if (paymentMethod == "GOOGLE_PAY") "Google Pay" else paymentMethod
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
                                val isGooglePayReady = paymentMethod != "GOOGLE_PAY" || googlePayConfig.isReadyForCheckout()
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
                                            paymentMethod == "GOOGLE_PAY" -> {
                                                pendingGooglePayCoupon = validCoupon
                                                pendingGooglePayAmount = breakdown.totalAmount
                                                googlePayStatusMsg = null
                                                showGooglePayModal = true
                                                launchGooglePayApp(breakdown.totalAmount)
                                            }
                                            paymentMethod == "COD" -> {
                                                onPlaceOrder(deliveryAddress, "COD", useWallet, null, validCoupon)
                                            }
                                        }
                                    },
                                    enabled = breakdown.meetsMinOrder &&
                                        breakdown.withinRadius &&
                                        !gatewayCheckoutBusy &&
                                        !placingOrder &&
                                        checkoutLegalAccepted &&
                                        !isOrderingBlocked &&
                                        !isUnconfiguredOnline &&
                                        isGooglePayReady,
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
                                    } else if (paymentMethod == "GOOGLE_PAY" && !googlePayConfig.isReadyForCheckout()) {
                                        Text("Google Pay Not Configured Yet")
                                    } else if (selectedGatewayProvider != null) {
                                        Text("Pay via ${selectedGatewayProvider.displayName} • ${FormatUtils.inr(breakdown.totalAmount)}")
                                    } else if (paymentMethod == "GOOGLE_PAY") {
                                        Text("Pay with Google Pay • ${FormatUtils.inr(breakdown.totalAmount)}")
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

    if (showGooglePayModal) {
        val cleanRef = googlePayRef.trim()
        val refTooShort = cleanRef.isNotEmpty() && cleanRef.length < 8
        val refInvalidChars = cleanRef.isNotEmpty() && !cleanRef.all { it.isLetterOrDigit() || it == '-' || it == '_' }
        val canConfirmGooglePay = cleanRef.length >= 8 && !refInvalidChars && !placingOrder

        AlertDialog(
            onDismissRequest = { if (!placingOrder) showGooglePayModal = false },
            icon = {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("Complete Google Pay Payment") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Amount Payable: ${FormatUtils.inr(pendingGooglePayAmount)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Merchant: ${googlePayConfig.merchantName}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Google Pay VPA: ${googlePayConfig.merchantVpa}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("EmoKart Google Pay VPA", googlePayConfig.merchantVpa))
                                        googlePayStatusMsg = "Google Pay Business VPA copied to clipboard."
                                    },
                                    modifier = Modifier.testTag("copy_google_pay_vpa_button")
                                ) {
                                    Icon(
                                        Icons.Rounded.ContentCopy,
                                        contentDescription = "Copy Google Pay VPA",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { launchGooglePayApp(pendingGooglePayAmount) },
                        modifier = Modifier.fillMaxWidth().testTag("launch_google_pay_app_button")
                    ) {
                        Text("Open Google Pay App")
                    }

                    if (!googlePayStatusMsg.isNullOrBlank()) {
                        Text(
                            text = googlePayStatusMsg!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    OutlinedTextField(
                        value = googlePayRef,
                        onValueChange = { googlePayRef = it.take(32) },
                        label = { Text("Google Pay Transaction Ref / UTR ID *") },
                        placeholder = { Text("e.g. 412345678901") },
                        singleLine = true,
                        isError = refTooShort || refInvalidChars,
                        supportingText = {
                            Text(
                                when {
                                    refInvalidChars -> "Use letters, numbers, '-' or '_' only"
                                    refTooShort -> "Enter at least 8 characters from your Google Pay receipt"
                                    else -> "Required: Enter the Transaction Ref / UTR ID shown after paying in Google Pay"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("google_pay_ref_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showGooglePayModal = false
                        onPlaceOrder(deliveryAddress, "GOOGLE_PAY", useWallet, cleanRef, pendingGooglePayCoupon)
                    },
                    enabled = canConfirmGooglePay,
                    modifier = Modifier.testTag("confirm_google_pay_paid_order_button")
                ) {
                    Text("Confirm Paid Order")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showGooglePayModal = false },
                    enabled = !placingOrder
                ) {
                    Text("Cancel")
                }
            }
        )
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

