package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LockReset
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import com.example.ui.theme.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.example.ui.theme.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.location.LocationTracker
import com.example.model.Account
import com.example.model.LegalSettings
import com.example.model.Vendor
import com.example.model.VendorDeliveryPinUtils
import com.example.model.VendorDietaryType
import com.example.ui.components.DeliveryLocationBanner
import com.example.ui.components.DeliveryLocationPageDialog
import com.example.ui.components.DietaryTypeBadge
import com.example.ui.components.GoogleAddressAutocompleteField
import com.example.ui.components.LegalDocumentDialog
import com.example.ui.components.ServiceableAreaCard
import com.example.ui.components.ThemePickerDialog
import com.example.ui.components.ThemeToggleIconButton
import com.example.ui.components.VendorMultiPinDeliverySection
import com.example.ui.theme.ZomatoEmerald
import com.example.util.FormatUtils
import com.example.util.IndianLanguage
import com.example.util.LocalAppStrings
import com.example.viewmodel.EmoKartViewModel
import kotlinx.coroutines.launch

@Composable
fun LandingPortalScreen(
    vm: EmoKartViewModel,
    currentPin: String,
    currentLocality: String,
    hasValidatedPin: Boolean,
    serviceableVendors: List<Vendor>,
    allApprovedVendors: List<Vendor>,
    myAccounts: List<Account>,
    legalSettings: LegalSettings
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tracker = remember(context) { LocationTracker(context) }

    val mapsConfig by vm.mapsConfigSettings.collectAsStateWithLifecycle()
    val liveGpsEnabled by vm.liveGpsTrackingEnabled.collectAsStateWithLifecycle()
    val currentFullAddress by vm.selectedFullAddress.collectAsStateWithLifecycle()
    val dynamicCategories by vm.activeCategories.collectAsStateWithLifecycle()
    val authBusy by vm.authBusy.collectAsStateWithLifecycle()
    val preferredLanguage by vm.preferredLanguage.collectAsStateWithLifecycle()
    val themeMode by vm.themeMode.collectAsStateWithLifecycle()
    var showThemeDialog by remember { mutableStateOf(false) }
    val strings = LocalAppStrings.current

    val categoryOptions = remember(dynamicCategories) {
        dynamicCategories.sortedBy { it.sortOrder }.map { it.code to it.name }
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var activeLegalModal by remember { mutableStateOf<Pair<String, String>?>(null) }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    var showLocationPicker by remember { mutableStateOf(false) }

    // Login state
    var loginRole by remember { mutableStateOf("CUSTOMER") }
    var loginUsername by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var showLoginPass by remember { mutableStateOf(false) }

    // Registration state (no Google Auth required for Users)
    var regRole by remember { mutableStateOf("CUSTOMER") }
    var regUsername by remember { mutableStateOf("") }
    var regFullName by remember { mutableStateOf("") }
    var regWhatsApp by remember { mutableStateOf("") }
    var regEmail by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var showRegPass by remember { mutableStateOf(false) }
    var regPin by remember { mutableStateOf(currentPin) }
    var lastAutoPinFetched by remember { mutableStateOf(currentPin) }
    var regAddress by remember { mutableStateOf(currentFullAddress.ifBlank { currentLocality }) }
    var regPinLoading by remember { mutableStateOf(false) }
    var regReferral by remember { mutableStateOf("") }
    var regShopName by remember { mutableStateOf("") }
    var regShopCategories by remember { mutableStateOf<Set<String>>(emptySet()) }
    var regVendorDietaryType by remember { mutableStateOf("") }
    var regVendorDeliveryPins by remember { mutableStateOf<List<String>>(emptyList()) }
    var regVehicleType by remember { mutableStateOf("Two-Wheeler") }
    var regVehicleNumber by remember { mutableStateOf("") }
    var regPreferredLanguage by remember(preferredLanguage) { mutableStateOf(preferredLanguage) }
    var acceptedTerms by remember { mutableStateOf(false) }
    var acceptedPrivacy by remember { mutableStateOf(false) }
    var acceptedRefund by remember { mutableStateOf(false) }

    LaunchedEffect(categoryOptions) {
        val validCodes = categoryOptions.map { it.first }.toSet()
        val retained = regShopCategories.filter { it in validCodes }.toSet()
        regShopCategories = when {
            retained.isNotEmpty() -> retained
            categoryOptions.isNotEmpty() -> setOf(categoryOptions.first().first)
            else -> emptySet()
        }
    }

    LaunchedEffect(currentPin, currentFullAddress) {
        if (currentPin.length == 6 && regPin.isBlank()) {
            lastAutoPinFetched = currentPin
            regPin = currentPin
        }
        if (currentFullAddress.isNotBlank() && regAddress.isBlank()) {
            regAddress = currentFullAddress
        }
    }

    // Auto-fetch location when user types a 6-digit PIN during registration
    LaunchedEffect(regPin) {
        if (regPin.length == 6 && regPin.all(Char::isDigit) && regPin != lastAutoPinFetched) {
            regPinLoading = true
            tracker.lookupLocationFromPin(regPin)
                .onSuccess { loc ->
                    lastAutoPinFetched = loc.pinCode
                    regAddress = loc.fullAddress
                    vm.applyDetectedLocation(loc)
                }
            regPinLoading = false
        }
    }

    fun autoFillGpsForRegistration() {
        scope.launch {
            tracker.detectCurrentLocation()
                .onSuccess { loc ->
                    if (loc.pinCode.length == 6 && loc.pinCode.all(Char::isDigit)) {
                        lastAutoPinFetched = loc.pinCode
                        regPin = loc.pinCode
                    }
                    regAddress = loc.fullAddress
                    vm.applyDetectedLocation(loc)
                    if (loc.pinCode.length == 6) {
                        vm.showMessage("GPS updated: PIN ${loc.pinCode}")
                    }
                }
                .onFailure { vm.showMessage(it.localizedMessage ?: "Enable GPS", true) }
        }
    }

    val gpsPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        if (perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            autoFillGpsForRegistration()
        } else {
            vm.showMessage("Location permission denied. You can still enter your 6-digit PIN manually.", true)
        }
    }
    var showGpsRationale by remember { mutableStateOf(false) }

    val whatsAppError = regWhatsApp.isNotBlank() && !FormatUtils.isValidIndianWhatsApp(regWhatsApp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar with Aaharee Logo & Back to Explore
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Image(
                        painter = painterResource(R.drawable.ic_aaharee_logo),
                        contentDescription = "Aaharee Logo",
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "Aaharee",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                        Text(
                            "Food, Grocery & Fresh Sabzi",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
                ThemeToggleIconButton(
                    currentMode = themeMode,
                    onClick = { showThemeDialog = true }
                )
                OutlinedButton(
                    onClick = { vm.openAuthPortal(false) },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("back_to_explore_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Explore", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Explore", maxLines = 1, softWrap = false)
                }
            }

            // 1. Sleek Delivery Location Banner -> opens full-screen Location Page
            DeliveryLocationBanner(
                currentPin = currentPin,
                currentLocality = currentLocality,
                currentFullAddress = currentFullAddress,
                serviceableCount = serviceableVendors.size,
                liveGpsEnabled = false,
                onOpenLocationPicker = { showLocationPicker = true }
            )

            if (showLocationPicker) {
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
                    onDismiss = { showLocationPicker = false }
                )
            }

            // Quick switch existing accounts for the current active session
            if (myAccounts.isNotEmpty()) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Your Registered Aaharee Profiles", style = MaterialTheme.typography.titleSmall)
                        myAccounts.forEach { acc ->
                            Surface(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { vm.quickEnterAccount(acc) }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("${acc.fullName} (@${acc.username})", style = MaterialTheme.typography.titleSmall)
                                        Text(
                                            "${acc.role} • PIN ${acc.pinCode} • " +
                                                when {
                                                    acc.blocked -> "Blocked"
                                                    acc.approved -> "Active"
                                                    else -> "Pending Admin Approval"
                                                },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (acc.blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text("Open →", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            }

            // 2. Role Portal Tabs: Login | Register (No Google Auth needed for Users)
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column {
                    TabRow(selectedTabIndex = selectedTab) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = { Text(strings.login) },
                            icon = { Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("auth_tab_login")
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = { Text(strings.register) },
                            icon = { Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            modifier = Modifier.testTag("auth_tab_register")
                        )
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        when (selectedTab) {
                            0 -> {
                                Text("Login to Customer, Vendor or Partner", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Choose your login option and sign in with your Username or Indian WhatsApp Number.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Text(
                                    "Select Login Option *",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        "CUSTOMER" to "Customer",
                                        "VENDOR" to "Vendor",
                                        "PARTNER" to "Partner"
                                    ).forEach { (roleCode, label) ->
                                        FilterChip(
                                            selected = loginRole == roleCode,
                                            onClick = { loginRole = roleCode },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("login_role_$roleCode")
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = loginUsername,
                                    onValueChange = { loginUsername = it },
                                    label = { Text("Username or Indian WhatsApp Number") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("login_username_input")
                                )
                                OutlinedTextField(
                                    value = loginPassword,
                                    onValueChange = { loginPassword = it },
                                    label = { Text("Password") },
                                    singleLine = true,
                                    visualTransformation = if (showLoginPass) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showLoginPass = !showLoginPass }) {
                                            Icon(
                                                if (showLoginPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Toggle password"
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("login_password_input")
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    TextButton(
                                        onClick = { showForgotPasswordDialog = true },
                                        modifier = Modifier.testTag("forgot_password_button")
                                    ) {
                                        Icon(
                                            Icons.Rounded.LockReset,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Forgot Password?")
                                    }
                                }

                                Button(
                                    onClick = { vm.loginWithUsernamePassword(loginUsername, loginPassword, loginRole) },
                                    enabled = !authBusy,
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("login_submit_button")
                                ) {
                                    if (authBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Signing in...")
                                    } else {
                                        val roleTitle = when (loginRole) {
                                            "VENDOR" -> "Vendor"
                                            "PARTNER" -> "Partner"
                                            else -> "Customer"
                                        }
                                        Text("${strings.login} as $roleTitle")
                                    }
                                }

                                HorizontalDivider(modifier = Modifier.padding(top = 4.dp))
                                Text(
                                    text = "By continuing, you agree to Aaharee's policies:",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                @OptIn(ExperimentalLayoutApi::class)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    TextButton(
                                        onClick = { activeLegalModal = "Terms & Conditions" to legalSettings.termsAndConditions },
                                        modifier = Modifier.testTag("login_terms_link")
                                    ) {
                                        Text("Terms & Conditions")
                                    }
                                    TextButton(
                                        onClick = { activeLegalModal = "Privacy Policy" to legalSettings.privacyPolicy },
                                        modifier = Modifier.testTag("login_privacy_link")
                                    ) {
                                        Text("Privacy Policy")
                                    }
                                    TextButton(
                                        onClick = { activeLegalModal = "Refund Policy" to legalSettings.refundRules },
                                        modifier = Modifier.testTag("login_refund_link")
                                    ) {
                                        Text("Refund Policy")
                                    }
                                }
                            }

                            1 -> {
                                Text("Create New Aaharee Account", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Register directly with your Indian WhatsApp number — no Google account required.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(
                                        "CUSTOMER" to "Customer",
                                        "VENDOR" to "Vendor",
                                        "PARTNER" to "Partner"
                                    ).forEach { (roleCode, label) ->
                                        FilterChip(
                                            selected = regRole == roleCode,
                                            onClick = { regRole = roleCode },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("reg_role_$roleCode")
                                        )
                                    }
                                }

                                // Preferred Indian Language Selector (changeable anytime in Profile/Header)
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.30f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(
                                                Icons.Rounded.Translate,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                "${strings.preferredLanguage} *",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            "Use Aaharee in your Indian language (you can change it anytime later).",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        @OptIn(ExperimentalLayoutApi::class)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            IndianLanguage.entries.forEach { lang ->
                                                FilterChip(
                                                    selected = regPreferredLanguage == lang.code,
                                                    onClick = {
                                                        regPreferredLanguage = lang.code
                                                        vm.setPreferredLanguage(lang.code)
                                                    },
                                                    label = { Text(lang.nativeName) },
                                                    modifier = Modifier.testTag("reg_lang_${lang.code}")
                                                )
                                            }
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = regFullName,
                                    onValueChange = { regFullName = it },
                                    label = { Text("Full Name *") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_fullname_input")
                                )
                                OutlinedTextField(
                                    value = regUsername,
                                    onValueChange = { regUsername = it },
                                    label = { Text("Username (min 3 chars) *") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_username_input")
                                )
                                OutlinedTextField(
                                    value = regWhatsApp,
                                    onValueChange = { raw ->
                                        val filtered = raw.filter { it.isDigit() || it == '+' || it == ' ' || it == '-' }
                                        if (filtered.length <= 14) regWhatsApp = filtered
                                    },
                                    label = { Text("Indian WhatsApp Number (+91) *") },
                                    prefix = { Text("+91 ") },
                                    isError = whatsAppError,
                                    supportingText = {
                                        Text(
                                            if (whatsAppError) {
                                                "Enter a valid 10-digit Indian WhatsApp number (starts with 6–9)"
                                            } else {
                                                "Mandatory Indian WhatsApp number (10 digits, e.g. 9876543210)"
                                            }
                                        )
                                    },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("reg_whatsapp_input")
                                )
                                OutlinedTextField(
                                    value = regEmail,
                                    onValueChange = { regEmail = it },
                                    label = { Text("Email (optional)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = regPin,
                                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) regPin = it },
                                        label = { Text("6-Digit PIN (auto-fetches area) *") },
                                        trailingIcon = {
                                            if (regPinLoading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp)
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f).testTag("reg_pin_input")
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            if (tracker.hasLocationPermission()) autoFillGpsForRegistration()
                                            else showGpsRationale = true
                                        },
                                        modifier = Modifier.height(54.dp)
                                    ) {
                                        Icon(Icons.Rounded.GpsFixed, contentDescription = "Detect GPS", modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("GPS")
                                    }
                                }

                                GoogleAddressAutocompleteField(
                                    value = regAddress,
                                    onValueChange = { regAddress = it },
                                    googleMapsApiKey = mapsConfig.googleMapsApiKey,
                                    label = "Address / Locality (Google suggestions)",
                                    onSuggestionSelected = { resolved ->
                                        if (resolved.pinCode.length == 6 && resolved.pinCode.all(Char::isDigit)) {
                                            lastAutoPinFetched = resolved.pinCode
                                            regPin = resolved.pinCode
                                        }
                                        regAddress = resolved.fullAddress
                                        vm.applyDetectedLocation(resolved)
                                    },
                                    testTag = "reg_address_autocomplete"
                                )

                                if (regRole == "VENDOR") {
                                    OutlinedTextField(
                                        value = regShopName,
                                        onValueChange = { regShopName = it },
                                        label = { Text("Hotel / Restaurant / Store Name *") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Text(
                                        "Store Categories (multi-select supported):",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                    if (categoryOptions.isEmpty()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier.fillMaxWidth().testTag("reg_vendor_no_categories_notice")
                                        ) {
                                            Text(
                                                "No store categories have been created by Admin yet. Please ask Admin to add categories first.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(12.dp)
                                            )
                                        }
                                    } else {
                                        @OptIn(ExperimentalLayoutApi::class)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            categoryOptions.forEach { (code, label) ->
                                                val selected = code in regShopCategories
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = {
                                                        val next = if (selected && regShopCategories.size > 1) {
                                                            regShopCategories - code
                                                        } else {
                                                            regShopCategories + code
                                                        }
                                                        regShopCategories = next
                                                    },
                                                    label = { Text(label) },
                                                    modifier = Modifier.testTag("reg_vendor_cat_$code")
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        "Select Hotel / Restaurant / Shop Food Type *:",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (regVendorDietaryType.isBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                    @OptIn(ExperimentalLayoutApi::class)
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        VendorDietaryType.entries.forEach { dtype ->
                                            FilterChip(
                                                selected = regVendorDietaryType == dtype.name,
                                                onClick = { regVendorDietaryType = dtype.name },
                                                leadingIcon = {
                                                    if (dtype != VendorDietaryType.BOTH) {
                                                        DietaryTypeBadge(
                                                            foodType = if (dtype == VendorDietaryType.NON_VEG) "NON_VEG" else "VEG"
                                                        )
                                                    }
                                                },
                                                label = { Text(dtype.label) },
                                                modifier = Modifier.testTag("reg_vendor_diet_${dtype.name}")
                                            )
                                        }
                                    }
                                    VendorMultiPinDeliverySection(
                                        primaryPin = regPin,
                                        deliveryPins = regVendorDeliveryPins,
                                        onDeliveryPinsChange = { regVendorDeliveryPins = it },
                                        testTagPrefix = "reg_vendor_multi_pin"
                                    )
                                }

                                if (regRole == "PARTNER") {
                                    OutlinedTextField(
                                        value = regVehicleType,
                                        onValueChange = { regVehicleType = it },
                                        label = { Text("Vehicle Type (Bike / Scooter / EV)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = regVehicleNumber,
                                        onValueChange = { regVehicleNumber = it },
                                        label = { Text("Vehicle Registration (e.g. MH-01-AB-1234)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                OutlinedTextField(
                                    value = regPassword,
                                    onValueChange = { regPassword = it },
                                    label = { Text("Create Password (min 6 chars) *") },
                                    singleLine = true,
                                    visualTransformation = if (showRegPass) VisualTransformation.None else PasswordVisualTransformation(),
                                    trailingIcon = {
                                        IconButton(onClick = { showRegPass = !showRegPass }) {
                                            Icon(
                                                if (showRegPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                                contentDescription = "Toggle password"
                                            )
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().testTag("reg_password_input")
                                )
                                OutlinedTextField(
                                    value = regConfirmPassword,
                                    onValueChange = { regConfirmPassword = it },
                                    label = { Text("Confirm Password *") },
                                    singleLine = true,
                                    visualTransformation = if (showRegPass) VisualTransformation.None else PasswordVisualTransformation(),
                                    modifier = Modifier.fillMaxWidth().testTag("reg_confirm_password_input")
                                )

                                OutlinedTextField(
                                    value = regReferral,
                                    onValueChange = { regReferral = it },
                                    label = { Text("Referral Code (optional)") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )

                                // Mandatory Legal Rules Read & Accept
                                Text("Mandatory Policy Acceptance", style = MaterialTheme.typography.titleSmall)
                                LegalConsentRow(
                                    label = "I have read & accept Terms & Conditions",
                                    checked = acceptedTerms,
                                    onCheckedChange = { acceptedTerms = it },
                                    onReadClick = { activeLegalModal = "Terms & Conditions" to legalSettings.termsAndConditions }
                                )
                                LegalConsentRow(
                                    label = "I have read & accept Privacy Policy",
                                    checked = acceptedPrivacy,
                                    onCheckedChange = { acceptedPrivacy = it },
                                    onReadClick = { activeLegalModal = "Privacy Policy" to legalSettings.privacyPolicy }
                                )
                                LegalConsentRow(
                                    label = "I have read & accept Refund Rules",
                                    checked = acceptedRefund,
                                    onCheckedChange = { acceptedRefund = it },
                                    onReadClick = { activeLegalModal = "Refund Rules" to legalSettings.refundRules }
                                )

                                Button(
                                    onClick = {
                                        if (!FormatUtils.isValidIndianWhatsApp(regWhatsApp)) {
                                            vm.showMessage("Indian WhatsApp number is mandatory (10 digits starting with 6–9).", true)
                                        } else if (regRole == "VENDOR" && categoryOptions.isEmpty()) {
                                            vm.showMessage("No active store categories created by Admin yet.", true)
                                        } else if (regRole == "VENDOR" && regShopCategories.isEmpty()) {
                                            vm.showMessage("Please select at least one store category.", true)
                                        } else {
                                            vm.registerAccount(
                                                username = regUsername,
                                                fullName = regFullName,
                                                phone = regWhatsApp,
                                                email = regEmail,
                                                password = regPassword,
                                                confirmPassword = regConfirmPassword,
                                                role = regRole,
                                                pinCode = regPin,
                                                address = regAddress,
                                                referredByCode = regReferral,
                                                acceptedLegal = acceptedTerms && acceptedPrivacy && acceptedRefund,
                                                shopName = regShopName,
                                                shopCategories = regShopCategories.toList(),
                                                vendorDietaryType = regVendorDietaryType,
                                                servicePinCodes = VendorDeliveryPinUtils.mergeDeliveryPins(regPin, regVendorDeliveryPins),
                                                vehicleType = regVehicleType,
                                                vehicleNumber = regVehicleNumber,
                                                preferredLanguage = regPreferredLanguage
                                            )
                                        }
                                    },
                                    enabled = !authBusy,
                                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("register_submit_button")
                                ) {
                                    if (authBusy) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(20.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.onPrimary
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Creating Account...")
                                    } else {
                                        Text(strings.register)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showThemeDialog) {
        ThemePickerDialog(
            selectedMode = themeMode,
            onSelectMode = { vm.setThemeMode(it) },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showForgotPasswordDialog) {
        ForgotPasswordDialog(
            initialIdentifier = loginUsername,
            busy = authBusy,
            onVerify = { id, pin, onOk, onErr ->
                vm.verifyAccountForPasswordReset(id, pin, onOk, onErr)
            },
            onReset = { accountId, newPass, confirmPass, onOk, onErr ->
                vm.resetAccountPassword(accountId, newPass, confirmPass, onOk, onErr)
            },
            onDismiss = { showForgotPasswordDialog = false },
            onPasswordResetComplete = { username ->
                loginUsername = username
                loginPassword = ""
                showForgotPasswordDialog = false
            }
        )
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
            title = { Text("Use Location to Auto-Fill Address?") },
            text = {
                Text(
                    "Aaharee uses your foreground location only when you tap GPS to auto-fill your 6-digit PIN code and locality. Location access is optional — you can always type your 6-digit PIN and address manually."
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
                ) {
                    Text("Continue")
                }
            },
            dismissButton = {
                TextButton(onClick = { showGpsRationale = false }) {
                    Text("Enter Manually")
                }
            }
        )
    }

    activeLegalModal?.let { (title, body) ->
        LegalDocumentDialog(title = title, body = body, onDismiss = { activeLegalModal = null })
    }
}

@Composable
private fun ForgotPasswordDialog(
    initialIdentifier: String,
    busy: Boolean,
    onVerify: (identifier: String, pinCode: String, onOk: (Account) -> Unit, onErr: (String) -> Unit) -> Unit,
    onReset: (accountId: String, newPassword: String, confirmPassword: String, onOk: () -> Unit, onErr: (String) -> Unit) -> Unit,
    onDismiss: () -> Unit,
    onPasswordResetComplete: (username: String) -> Unit
) {
    var identifier by remember { mutableStateOf(initialIdentifier) }
    var pinCode by remember { mutableStateOf("") }
    var verifiedAccount by remember { mutableStateOf<Account?>(null) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showNewPass by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Rounded.LockReset,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(if (verifiedAccount == null) "Forgot Password" else "Set New Password")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val acc = verifiedAccount
                if (acc == null) {
                    Text(
                        "Enter your registered Username or Indian WhatsApp Number along with your registered 6-digit PIN code to verify your account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = identifier,
                        onValueChange = {
                            identifier = it
                            errorMessage = null
                        },
                        label = { Text("Username or Indian WhatsApp Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("forgot_identifier_input")
                    )
                    OutlinedTextField(
                        value = pinCode,
                        onValueChange = {
                            if (it.length <= 6 && it.all(Char::isDigit)) {
                                pinCode = it
                                errorMessage = null
                            }
                        },
                        label = { Text("Registered 6-Digit PIN Code") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("forgot_pin_input")
                    )
                } else {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(
                                "Verified: ${acc.fullName} (@${acc.username})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "${acc.role} • WhatsApp ${FormatUtils.formatIndianWhatsAppDisplay(acc.whatsappNumber ?: acc.phone)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                    OutlinedTextField(
                        value = newPassword,
                        onValueChange = {
                            newPassword = it
                            errorMessage = null
                        },
                        label = { Text("New Password (min 6 chars)") },
                        singleLine = true,
                        visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showNewPass = !showNewPass }) {
                                Icon(
                                    if (showNewPass) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = "Toggle password"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().testTag("forgot_new_password_input")
                    )
                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = {
                            confirmPassword = it
                            errorMessage = null
                        },
                        label = { Text("Confirm New Password") },
                        singleLine = true,
                        visualTransformation = if (showNewPass) VisualTransformation.None else PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth().testTag("forgot_confirm_password_input")
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            val acc = verifiedAccount
            if (acc == null) {
                Button(
                    onClick = {
                        errorMessage = null
                        onVerify(
                            identifier,
                            pinCode,
                            { matched -> verifiedAccount = matched },
                            { err -> errorMessage = err }
                        )
                    },
                    enabled = !busy,
                    modifier = Modifier.testTag("forgot_verify_button")
                ) {
                    Text(if (busy) "Verifying..." else "Verify Account")
                }
            } else {
                Button(
                    onClick = {
                        errorMessage = null
                        onReset(
                            acc.id,
                            newPassword,
                            confirmPassword,
                            { onPasswordResetComplete(acc.username) },
                            { err -> errorMessage = err }
                        )
                    },
                    enabled = !busy,
                    modifier = Modifier.testTag("forgot_reset_submit_button")
                ) {
                    Text(if (busy) "Updating..." else "Update Password")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun LegalConsentRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onReadClick: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(
            width = 1.dp,
            color = if (checked) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onCheckedChange(!checked) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = checked, onCheckedChange = onCheckedChange)
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
            TextButton(onClick = onReadClick) {
                Text(
                    text = "Read",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}
