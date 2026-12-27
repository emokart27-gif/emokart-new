package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DemoAdminStore
import com.example.data.EmoKartRepository
import com.example.data.LocalNotificationCursor
import com.example.data.UserSessionStore
import com.example.location.DetectedLocation
import com.example.model.Account
import com.example.model.AdminAuditLog
import com.example.model.AppBanner
import com.example.model.AppNotification
import com.example.model.AppReleaseConfig
import com.example.model.AuthorizedReviewAdmin
import com.example.auth.Fast2SmsWhatsAppAuthService
import com.example.auth.WhatsAppOtpPurpose
import com.example.model.BannerDisplaySettings
import com.example.model.BannerScrollMode
import com.example.model.Fast2SmsAuthMode
import com.example.model.WhatsAppAuthConfig
import com.example.model.CancellationAbuseEngine
import com.example.model.CancellationFeePolicy
import com.example.model.CancellationLog
import com.example.model.CartItem
import com.example.model.CatalogCategory
import com.example.model.CatalogSubCategory
import com.example.model.CatalogValidationUtils
import com.example.model.ChatMessage
import com.example.model.CommissionAuditLog
import com.example.model.CommissionEngineSettings
import com.example.model.CouponCalculator
import com.example.model.CouponEvaluation
import com.example.model.CouponOffer
import com.example.model.CustomerActiveFilters
import com.example.model.CustomerFilterConfig
import com.example.model.CustomerFilterEngine
import com.example.model.CustomerFilterOption
import com.example.model.CustomerFilterType
import com.example.model.DeliverySettings
import com.example.model.LegalSettings
import com.example.model.MapsConfigSettings
import com.example.model.Order
import com.example.model.OrderChatChannel
import com.example.model.OrderFinancialCalculator
import com.example.model.PartnerPayoutCalculator
import com.example.model.PartnerPayoutSettings
import com.example.model.PartnerPresence
import com.example.model.Product
import com.example.model.ProductAddon
import com.example.model.ProductSortOption
import com.example.model.Rating
import com.example.model.ReferEarnSettings
import com.example.model.ReferralRecord
import com.example.model.StoreCategory
import com.example.model.SupportTicket
import com.example.model.GooglePayConfigSettings
import com.example.model.UpiConfigSettings
import com.example.model.Vendor
import com.example.model.VendorCommissionCalculator
import com.example.model.VendorCommissionConfig
import com.example.model.VendorDietaryType
import com.example.model.WithdrawalRequest
import com.example.BuildConfig
import com.example.model.LedgerTransaction
import com.example.model.SyncBroadcastEvent
import com.example.model.SyncHealthState
import com.example.notifications.NotificationPopupGuard
import com.example.payment.ActiveGatewayCheckoutSession
import com.example.payment.GatewayEnvironmentMode
import com.example.payment.GatewayPaymentCallbackResult
import com.example.payment.GatewayPaymentMethod
import com.example.payment.PaymentCredentialCipher
import com.example.payment.PaymentGatewayClient
import com.example.sync.FirestoreSyncManager
import com.example.util.PartnerPickupMatcher
import com.example.payment.PaymentGatewayProvider
import com.example.payment.PaymentGatewayPublicConfig
import com.example.payment.PaymentGatewaySecretVault
import com.example.payment.PaymentSignatureVerifier
import com.example.payment.PaymentTransactionLog
import com.example.ui.theme.AppThemeMode
import com.example.util.FormatUtils
import com.example.util.GeoUtils
import com.example.util.IndianLanguage
import com.example.util.PasswordHasher
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PortalUiBanner(
    val message: String,
    val isError: Boolean = false
)

data class WhatsAppOtpUiState(
    val purpose: WhatsAppOtpPurpose? = null,
    val normalizedPhone: String = "",
    val maskedPhone: String = "",
    val role: String = "CUSTOMER",
    val otpSent: Boolean = false,
    val verifiedPhone: String = "",
    val sending: Boolean = false,
    val verifying: Boolean = false,
    val cooldownUntilMillis: Long = 0L,
    val expiryMinutes: Int = 5,
    val deliveryLabel: String = "",
    val statusMessage: String? = null,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class EmoKartViewModel(
    private val repository: EmoKartRepository,
    private val firebaseAuthUid: String = "",
    private val sessionStore: UserSessionStore? = null,
    private val demoAdminStore: DemoAdminStore = DemoAdminStore.shared,
    private val customWhatsAppAuthService: Fast2SmsWhatsAppAuthService? = null
) : ViewModel() {

    private fun resolveActiveFast2SmsApiKey(): String {
        val buildKey = com.example.BuildConfig.FAST2SMS_API_KEY.trim()
        if (buildKey.isNotBlank() && buildKey != Fast2SmsWhatsAppAuthService.PLACEHOLDER_API_KEY) {
            return buildKey
        }
        return sessionStore?.loadFast2SmsApiKey().orEmpty().trim()
    }

    private val whatsAppAuthService: Fast2SmsWhatsAppAuthService =
        customWhatsAppAuthService ?: Fast2SmsWhatsAppAuthService(
            apiKeyProvider = { resolveActiveFast2SmsApiKey() }
        )

    private val _sessionUid = MutableStateFlow(firebaseAuthUid)
    val activeSessionUid: StateFlow<String> = _sessionUid.asStateFlow()

    val currentAuthUid: String
        get() = _sessionUid.value.ifBlank { firebaseAuthUid }

    private fun <T> Flow<T>.safeStateIn(initial: T, label: String): StateFlow<T> =
        this.catch { error ->
            val fsErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Stream error ($label): ${(fsErr ?: error).message}")
            _banner.value = PortalUiBanner((fsErr ?: error).localizedMessage ?: "Sync error ($label)", isError = true)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial
        )

    private val _banner = MutableStateFlow<PortalUiBanner?>(null)
    val banner: StateFlow<PortalUiBanner?> = _banner.asStateFlow()

    val playReviewEditedScopes: StateFlow<Set<String>> = demoAdminStore.editedScopes.asStateFlow()

    private fun usePlayReviewOverlay(scope: String): Flow<Boolean> =
        combine(_isDemoAdminMode, demoAdminStore.editedScopes) { demo, edited ->
            demo || (scope in edited)
        }.distinctUntilChanged()

    private val _activeAccountId = MutableStateFlow<String?>(null)
    private val _isAdminSession = MutableStateFlow(false)
    val isAdminSession: StateFlow<Boolean> = _isAdminSession.asStateFlow()
    private val _isDemoAdminMode = MutableStateFlow(false)
    val isDemoAdminMode: StateFlow<Boolean> = _isDemoAdminMode.asStateFlow()

    private val _authBusy = MutableStateFlow(false)
    val authBusy: StateFlow<Boolean> = _authBusy.asStateFlow()

    private val initialSavedLocation = sessionStore?.loadSelectedLocation()

    private val _selectedPinCode = MutableStateFlow(initialSavedLocation?.pinCode.orEmpty())
    val selectedPinCode: StateFlow<String> = _selectedPinCode.asStateFlow()

    private val _selectedLocality = MutableStateFlow(initialSavedLocation?.locality.orEmpty())
    val selectedLocality: StateFlow<String> = _selectedLocality.asStateFlow()

    private val _selectedFullAddress = MutableStateFlow(initialSavedLocation?.fullAddress.orEmpty())
    val selectedFullAddress: StateFlow<String> = _selectedFullAddress.asStateFlow()

    private val _currentLat = MutableStateFlow(initialSavedLocation?.latitude ?: 0.0)
    val currentLat: StateFlow<Double> = _currentLat.asStateFlow()

    private val _currentLng = MutableStateFlow(initialSavedLocation?.longitude ?: 0.0)
    val currentLng: StateFlow<Double> = _currentLng.asStateFlow()

    private val _hasValidatedPin = MutableStateFlow(initialSavedLocation != null && FormatUtils.isValidIndianPin(initialSavedLocation.pinCode))
    val hasValidatedPin: StateFlow<Boolean> = _hasValidatedPin.asStateFlow()

    private val _showAuthPortal = MutableStateFlow(false)
    val showAuthPortal: StateFlow<Boolean> = _showAuthPortal.asStateFlow()

    private val _liveGpsTrackingEnabled = MutableStateFlow(false)
    val liveGpsTrackingEnabled: StateFlow<Boolean> = _liveGpsTrackingEnabled.asStateFlow()

    // Market filters
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryCode = MutableStateFlow<String?>(null)
    val selectedCategoryCode: StateFlow<String?> = _selectedCategoryCode.asStateFlow()

    private val _selectedSubCategoryName = MutableStateFlow<String?>(null)
    val selectedSubCategoryName: StateFlow<String?> = _selectedSubCategoryName.asStateFlow()

    private val _highRatingsOnly = MutableStateFlow(false)
    val highRatingsOnly: StateFlow<Boolean> = _highRatingsOnly.asStateFlow()

    private val _sortOption = MutableStateFlow(ProductSortOption.RECOMMENDED)
    val sortOption: StateFlow<ProductSortOption> = _sortOption.asStateFlow()

    // Customer post-login Veg Mode: restricts stores & dishes strictly to Vegetarian
    private val _vegModeOn = MutableStateFlow(false)
    val vegModeOn: StateFlow<Boolean> = _vegModeOn.asStateFlow()

    private val _vegModeEnabled = MutableStateFlow(true)
    val vegModeEnabled: StateFlow<Boolean> = _vegModeEnabled.asStateFlow()

    private val _nonVegModeEnabled = MutableStateFlow(true)
    val nonVegModeEnabled: StateFlow<Boolean> = _nonVegModeEnabled.asStateFlow()

    private val _customerActiveFilters = MutableStateFlow(CustomerActiveFilters())
    val customerActiveFilters: StateFlow<CustomerActiveFilters> = _customerActiveFilters.asStateFlow()

    // Cart & Tip
    private val _cart = MutableStateFlow<List<CartItem>>(emptyList())
    val cart: StateFlow<List<CartItem>> = _cart.asStateFlow()

    private val _tipAmount = MutableStateFlow(20.0)
    val tipAmount: StateFlow<Double> = _tipAmount.asStateFlow()

    private val _appliedCouponCode = MutableStateFlow("")
    val appliedCouponCode: StateFlow<String> = _appliedCouponCode.asStateFlow()

    private val _preferredLanguage = MutableStateFlow(sessionStore?.loadLanguage() ?: "en")
    val preferredLanguage: StateFlow<String> = _preferredLanguage.asStateFlow()

    private val _themeMode = MutableStateFlow(sessionStore?.loadThemeMode() ?: AppThemeMode.DAY)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    // Active Chat Order ID
    private val _activeChatOrderId = MutableStateFlow<String?>(null)

    // --- STREAMS ---
    val legalSettings: StateFlow<LegalSettings> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_LEGAL).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.legalSettings else repository.observeLegalSettings()
        }.safeStateIn(LegalSettings(), "legal")

    val referEarnSettings: StateFlow<ReferEarnSettings> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_REFER_EARN).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.referEarnSettings else repository.observeReferEarnSettings()
        }.safeStateIn(ReferEarnSettings(), "refer_earn")

    val mapsConfigSettings: StateFlow<MapsConfigSettings> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_MAPS_CONFIG).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.mapsConfigSettings else repository.observeMapsConfigSettings()
        }.safeStateIn(MapsConfigSettings(), "maps_config")

    val deliverySettings: StateFlow<DeliverySettings> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_DELIVERY_SETTINGS).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.deliverySettings else repository.observeDeliverySettings()
        }.safeStateIn(DeliverySettings(), "delivery_settings")

    val cancellationFeePolicy: StateFlow<CancellationFeePolicy> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_CANCELLATION_POLICY).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.cancellationFeePolicy else repository.observeCancellationFeePolicy()
        }.safeStateIn(CancellationFeePolicy(), "cancellation_policy")

    val liveCloudReleaseConfig: StateFlow<AppReleaseConfig> =
        repository.observeAppReleaseConfig()
            .safeStateIn(AppReleaseConfig(), "app_release_live")

    val appReleaseConfig: StateFlow<AppReleaseConfig> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_APP_RELEASE).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.appReleaseConfig else liveCloudReleaseConfig
        }.safeStateIn(AppReleaseConfig(), "app_release")

    val syncHealth: StateFlow<SyncHealthState> = FirestoreSyncManager.syncHealth

    val adminSyncEvents: StateFlow<List<SyncBroadcastEvent>> =
        combine(_isAdminSession, _isDemoAdminMode) { isAdmin, demo -> isAdmin to demo }
            .flatMapLatest { (isAdmin, demo) ->
                when {
                    !isAdmin -> flowOf(emptyList())
                    demo -> demoAdminStore.syncEvents
                    else -> repository.observeAdminSyncEvents()
                }
            }.safeStateIn(emptyList(), "admin_sync_events")

    val authorizedReviewAdmins: StateFlow<List<AuthorizedReviewAdmin>> =
        combine(_isAdminSession, _isDemoAdminMode) { isAdmin, demo -> isAdmin && !demo }
            .flatMapLatest { liveAdmin ->
                if (liveAdmin) repository.observeAuthorizedReviewAdmins() else flowOf(emptyList())
            }.safeStateIn(emptyList(), "authorized_review_admins")

    private var globalSyncBroadcastJob: kotlinx.coroutines.Job? = null

    private val paymentGatewayClient = PaymentGatewayClient()

    private val _activeGatewaySession = MutableStateFlow<ActiveGatewayCheckoutSession?>(null)
    val activeGatewaySession: StateFlow<ActiveGatewayCheckoutSession?> = _activeGatewaySession.asStateFlow()

    private val _gatewayCheckoutBusy = MutableStateFlow(false)
    val gatewayCheckoutBusy: StateFlow<Boolean> = _gatewayCheckoutBusy.asStateFlow()

    private val _placingOrder = MutableStateFlow(false)
    val placingOrder: StateFlow<Boolean> = _placingOrder.asStateFlow()

    private val _adminResetBusy = MutableStateFlow(false)
    val adminResetBusy: StateFlow<Boolean> = _adminResetBusy.asStateFlow()

    val googlePayConfigSettings: StateFlow<GooglePayConfigSettings> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_GOOGLE_PAY).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.googlePayConfigSettings else repository.observeGooglePayConfigSettings()
        }.safeStateIn(GooglePayConfigSettings(), "google_pay_config")

    val paymentGatewayConfig: StateFlow<PaymentGatewayPublicConfig> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_PAYMENT_GATEWAYS).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.paymentGatewayPublicConfig else repository.observePaymentGatewayPublicConfig()
        }.safeStateIn(PaymentGatewayPublicConfig(), "payment_gateways_public")

    val commissionEngineSettings: StateFlow<CommissionEngineSettings> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_COMMISSION_ENGINE).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.commissionEngineSettings else repository.observeCommissionEngineSettings()
        }.safeStateIn(CommissionEngineSettings(), "commission_engine")

    val partnerPayoutSettings: StateFlow<PartnerPayoutSettings> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_PARTNER_PAYOUT).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.partnerPayoutSettings else repository.observePartnerPayoutSettings()
        }.safeStateIn(PartnerPayoutSettings(), "partner_payout_config")

    val vendorCommissionConfig: StateFlow<VendorCommissionConfig> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_VENDOR_COMMISSION).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.vendorCommissionConfig else repository.observeVendorCommissionConfig()
        }.safeStateIn(VendorCommissionConfig(), "vendor_commission_config")

    val customerFilterConfig: StateFlow<CustomerFilterConfig> =
        usePlayReviewOverlay(DemoAdminStore.SCOPE_CUSTOMER_FILTERS).flatMapLatest { useOverlay ->
            if (useOverlay) demoAdminStore.customerFilterConfig else repository.observeCustomerFilterConfig()
        }.safeStateIn(CustomerFilterConfig(), "customer_filters")

    val onlinePartnerPresences: StateFlow<List<PartnerPresence>> =
        _sessionUid.flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList()) else repository.observeOnlinePartnerPresences()
        }.safeStateIn(emptyList(), "partner_presence")

    val activeCategories: StateFlow<List<CatalogCategory>> =
        demoAdminStore.editedScopes
            .map { DemoAdminStore.SCOPE_CATEGORIES in it }
            .distinctUntilChanged()
            .flatMapLatest { edited ->
                if (edited) {
                    demoAdminStore.categories.map { list ->
                        list.filter { it.active }.sortedBy { it.sortOrder }
                    }
                } else {
                    repository.observeActiveCatalogCategories()
                }
            }.safeStateIn(emptyList(), "catalog_categories")

    val activeSubCategories: StateFlow<List<CatalogSubCategory>> =
        combine(
            activeCategories,
            demoAdminStore.editedScopes
                .map { DemoAdminStore.SCOPE_SUBCATEGORIES in it }
                .distinctUntilChanged()
                .flatMapLatest { edited ->
                    if (edited) {
                        demoAdminStore.subCategories.map { list ->
                            list.filter { it.active }.sortedBy { it.sortOrder }
                        }
                    } else {
                        repository.observeActiveCatalogSubCategories()
                    }
                }
        ) { cats, subs ->
            CatalogValidationUtils.filterActiveSubCategories(cats, subs)
        }.safeStateIn(emptyList(), "catalog_subcategories")

    val activeAppBanners: StateFlow<List<AppBanner>> =
        demoAdminStore.editedScopes
            .map { DemoAdminStore.SCOPE_BANNERS in it }
            .distinctUntilChanged()
            .flatMapLatest { edited ->
                if (edited) {
                    demoAdminStore.banners.map { list ->
                        list.filter { it.active }.sortedBy { it.sortOrder }
                    }
                } else {
                    repository.observeActiveAppBanners()
                }
            }.safeStateIn(emptyList(), "app_banners")

    val bannerDisplaySettings: StateFlow<BannerDisplaySettings> =
        demoAdminStore.editedScopes
            .map { DemoAdminStore.SCOPE_BANNERS in it }
            .distinctUntilChanged()
            .flatMapLatest { edited ->
                if (edited) demoAdminStore.bannerDisplaySettings
                else repository.observeBannerDisplaySettings()
            }.safeStateIn(BannerDisplaySettings(), "banner_settings")

    val whatsAppAuthConfig: StateFlow<WhatsAppAuthConfig> =
        demoAdminStore.editedScopes
            .map { DemoAdminStore.SCOPE_WHATSAPP_AUTH in it }
            .distinctUntilChanged()
            .flatMapLatest { edited ->
                if (edited) demoAdminStore.whatsAppAuthConfig
                else repository.observeWhatsAppAuthConfig()
            }.safeStateIn(WhatsAppAuthConfig(), "whatsapp_auth_config")

    private val _whatsAppOtpState = MutableStateFlow(WhatsAppOtpUiState())
    val whatsAppOtpState: StateFlow<WhatsAppOtpUiState> = _whatsAppOtpState.asStateFlow()

    private fun resolveInitialFast2SmsKeyMask(): String {
        val buildKey = com.example.BuildConfig.FAST2SMS_API_KEY.trim()
        if (buildKey.isNotBlank() && buildKey != Fast2SmsWhatsAppAuthService.PLACEHOLDER_API_KEY) {
            return PaymentCredentialCipher.maskSecret(buildKey)
        }
        return sessionStore?.loadFast2SmsApiKeyMask().orEmpty().trim()
    }

    private val _adminFast2SmsKeyMask = MutableStateFlow(resolveInitialFast2SmsKeyMask())
    val adminFast2SmsKeyMask: StateFlow<String> = _adminFast2SmsKeyMask.asStateFlow()

    fun isWhatsAppClientKeyConfigured(): Boolean = whatsAppAuthService.isClientApiKeyConfigured()

    fun isBuildFast2SmsKeyConfigured(): Boolean {
        val buildKey = com.example.BuildConfig.FAST2SMS_API_KEY.trim()
        return buildKey.isNotBlank() && buildKey != Fast2SmsWhatsAppAuthService.PLACEHOLDER_API_KEY
    }

    fun whatsAppAuthStatusSummary(config: WhatsAppAuthConfig = whatsAppAuthConfig.value): String =
        whatsAppAuthService.configurationStatusSummary(config)

    fun whatsAppUserStatusSummary(config: WhatsAppAuthConfig = whatsAppAuthConfig.value): String =
        whatsAppAuthService.userFacingStatusMessage(config)

    fun isWhatsAppAuthReady(config: WhatsAppAuthConfig = whatsAppAuthConfig.value): Boolean =
        whatsAppAuthService.isReadyToSend(config)

    fun refreshAdminFast2SmsKeyMask() {
        val local = resolveInitialFast2SmsKeyMask()
        if (local.isNotBlank()) {
            _adminFast2SmsKeyMask.value = local
            return
        }
        if (!_isAdminSession.value || _isDemoAdminMode.value) return
        viewModelScope.launch {
            val remoteMask = repository.loadFast2SmsSecretVaultMask()
            if (remoteMask.isNotBlank()) {
                _adminFast2SmsKeyMask.value = remoteMask
            }
        }
    }

    fun resetWhatsAppOtpState(preserveVerifiedPhone: Boolean = false) {
        val current = _whatsAppOtpState.value
        _whatsAppOtpState.value = if (preserveVerifiedPhone) {
            WhatsAppOtpUiState(verifiedPhone = current.verifiedPhone)
        } else {
            WhatsAppOtpUiState()
        }
    }

    val activeCoupons: StateFlow<List<CouponOffer>> =
        demoAdminStore.editedScopes
            .map { DemoAdminStore.SCOPE_COUPONS in it }
            .distinctUntilChanged()
            .flatMapLatest { edited ->
                if (edited) {
                    demoAdminStore.coupons.map { list -> list.filter { it.active } }
                } else {
                    repository.observeActiveCoupons()
                }
            }.safeStateIn(emptyList(), "coupons")

    val locationEligibleCoupons: StateFlow<List<CouponOffer>> = combine(
        activeCoupons,
        _selectedPinCode,
        _selectedLocality,
        _selectedFullAddress
    ) { coupons, pin, locality, fullAddress ->
        CouponCalculator.filterEligibleForLocation(
            coupons = coupons,
            pinCode = pin,
            locality = locality,
            fullAddress = fullAddress
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val myAccounts: StateFlow<List<Account>> = combine(
        _sessionUid.flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList()) else repository.observeMyAccounts(uid)
        },
        _sessionUid,
        demoAdminStore.editedScopes,
        demoAdminStore.accounts
    ) { liveAccounts, uid, edited, demoAccounts ->
        if (DemoAdminStore.SCOPE_ACCOUNTS !in edited) {
            liveAccounts
        } else {
            val overlayById = demoAccounts.associateBy { it.id }
            val updatedLive = liveAccounts.map { overlayById[it.id] ?: it }
            val existingIds = updatedLive.map { it.id }.toSet()
            val extraDemo = demoAccounts.filter { it.authUid == uid && it.id !in existingIds }
            updatedLive + extraDemo
        }
    }.safeStateIn(emptyList(), "my_accounts")

    private val _cachedActiveAccount = MutableStateFlow<Account?>(null)

    val activeAccount: StateFlow<Account?> = combine(
        myAccounts,
        _activeAccountId,
        _cachedActiveAccount
    ) { list, id, cached ->
        list.firstOrNull { it.id == id } ?: cached?.takeIf { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val approvedVendors: StateFlow<List<Vendor>> =
        demoAdminStore.editedScopes
            .map { DemoAdminStore.SCOPE_VENDORS in it }
            .distinctUntilChanged()
            .flatMapLatest { edited ->
                if (edited) {
                    demoAdminStore.vendors.map { list -> list.filter { it.approved && !it.blocked } }
                } else {
                    repository.observeApprovedVendors()
                }
            }.safeStateIn(emptyList(), "approved_vendors")

    val approvedProducts: StateFlow<List<Product>> =
        combine(
            demoAdminStore.editedScopes
                .map { (DemoAdminStore.SCOPE_PRODUCTS in it) to (DemoAdminStore.SCOPE_VENDORS in it) }
                .distinctUntilChanged(),
            demoAdminStore.products,
            demoAdminStore.vendors
        ) { (productsEdited, vendorsEdited), demoProducts, demoVendors ->
            Triple(productsEdited, vendorsEdited, demoProducts to demoVendors)
        }.flatMapLatest { (productsEdited, vendorsEdited, demoPair) ->
            val (demoProducts, demoVendors) = demoPair
            if (productsEdited) {
                flowOf(demoProducts.filter { it.approved && it.available })
            } else {
                repository.observeApprovedProducts().map { liveProducts ->
                    if (!vendorsEdited) {
                        liveProducts
                    } else {
                        val liveIds = liveProducts.map { it.id }.toSet()
                        val demoVendorIds = demoVendors.filter { it.approved && !it.blocked }.map { it.id }.toSet()
                        val supplementalDemoProducts = demoProducts.filter {
                            it.approved && it.available && it.vendorId in demoVendorIds && it.id !in liveIds
                        }
                        liveProducts + supplementalDemoProducts
                    }
                }
            }
        }.safeStateIn(emptyList(), "approved_products")

    val serviceableVendors: StateFlow<List<Vendor>> = combine(
        approvedVendors,
        approvedProducts,
        _selectedPinCode,
        activeAccount,
        combine(_vegModeOn, _vegModeEnabled, _nonVegModeEnabled) { strict, veg, nonVeg ->
            Triple(strict, veg, nonVeg)
        }
    ) { list, prods, pin, acc, (vegStrict, vegOn, nonVegOn) ->
        val effectiveVeg = if (acc != null && vegStrict) true else vegOn
        val effectiveNonVeg = if (acc != null && vegStrict) false else nonVegOn
        val nonVegVendorIds = prods
            .asSequence()
            .filter { it.available && it.isNonVegItem() }
            .map { it.vendorId.trim() }
            .toSet()
        list.filter { v ->
            val matchesPin = v.isEffectivelyOpen() && (
                pin.isBlank() || v.deliversToPin(pin)
            )
            val matchesDietary = v.matchesDietaryMode(
                vegEnabled = effectiveVeg,
                nonVegEnabled = effectiveNonVeg,
                hasNonVegProducts = v.id.trim() in nonVegVendorIds
            )
            matchesPin && matchesDietary
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredServiceableVendors: StateFlow<List<Vendor>> = combine(
        serviceableVendors,
        customerFilterConfig,
        _customerActiveFilters
    ) { localVendors, cfg, active ->
        CustomerFilterEngine.filterVendors(localVendors, cfg, active)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val filteredProducts: StateFlow<List<Product>> = combine(
        approvedProducts,
        serviceableVendors,
        customerFilterConfig,
        _customerActiveFilters,
        _searchQuery,
        _selectedCategoryCode,
        _selectedSubCategoryName,
        _highRatingsOnly,
        _sortOption,
        activeAccount,
        _vegModeOn,
        _vegModeEnabled,
        _nonVegModeEnabled
    ) { values ->
        @Suppress("UNCHECKED_CAST")
        val allProds = values[0] as List<Product>
        @Suppress("UNCHECKED_CAST")
        val localVendors = values[1] as List<Vendor>
        val filterCfg = values[2] as CustomerFilterConfig
        val activeFilters = values[3] as CustomerActiveFilters
        val query = values[4] as String
        val catCode = values[5] as String?
        val subCatName = values[6] as String?
        val highOnly = values[7] as Boolean
        val sort = values[8] as ProductSortOption
        val acc = values[9] as Account?
        val strictVeg = values[10] as Boolean
        val vegOn = values[11] as Boolean
        val nonVegOn = values[12] as Boolean

        CustomerFilterEngine.filterAndSortProducts(
            allProducts = allProds,
            localVendors = localVendors,
            config = filterCfg,
            activeFilters = activeFilters,
            searchQuery = query,
            selectedCategoryCode = catCode,
            selectedSubCategoryName = subCatName,
            highRatingsOnly = highOnly,
            sortOption = sort,
            isLoggedIn = acc != null,
            strictVegMode = strictVeg,
            vegItemsEnabled = vegOn,
            nonVegItemsEnabled = nonVegOn
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customerOrders: StateFlow<List<Order>> =
        combine(
            _sessionUid.flatMapLatest { uid ->
                if (uid.isBlank()) flowOf(emptyList()) else repository.observeCustomerOrders(uid)
            },
            demoAdminStore.editedScopes,
            demoAdminStore.orders
        ) { liveOrders, edited, overlayOrders ->
            if (DemoAdminStore.SCOPE_ORDERS !in edited) {
                liveOrders
            } else {
                val overlayById = overlayOrders.associateBy { it.id }
                liveOrders.map { overlayById[it.id] ?: it }
            }
        }.safeStateIn(emptyList(), "customer_orders")

    val myVendors: StateFlow<List<Vendor>> = combine(
        combine(activeAccount, _sessionUid) { acc, uid -> acc to uid }.flatMapLatest { (acc, uid) ->
            val effective = acc?.authUid?.ifBlank { uid }.orEmpty()
            if (acc?.role == "VENDOR" && effective.isNotBlank()) repository.observeMyVendors(effective) else flowOf(emptyList())
        },
        demoAdminStore.editedScopes,
        demoAdminStore.vendors
    ) { liveVendors, edited, overlayVendors ->
        if (DemoAdminStore.SCOPE_VENDORS !in edited) {
            liveVendors
        } else {
            val overlayById = overlayVendors.associateBy { it.id }
            liveVendors.map { overlayById[it.id] ?: it }
        }
    }.safeStateIn(emptyList(), "my_vendors")

    val myVendorProducts: StateFlow<List<Product>> = combine(
        combine(activeAccount, _sessionUid) { acc, uid -> acc to uid }.flatMapLatest { (acc, uid) ->
            val effective = acc?.authUid?.ifBlank { uid }.orEmpty()
            if (acc?.role == "VENDOR" && effective.isNotBlank()) repository.observeMyProducts(effective) else flowOf(emptyList())
        },
        demoAdminStore.editedScopes,
        demoAdminStore.products
    ) { liveProducts, edited, overlayProducts ->
        if (DemoAdminStore.SCOPE_PRODUCTS !in edited) {
            liveProducts
        } else {
            val overlayById = overlayProducts.associateBy { it.id }
            liveProducts.map { overlayById[it.id] ?: it }
        }
    }.safeStateIn(emptyList(), "my_products")

    val vendorOrders: StateFlow<List<Order>> = combine(
        combine(activeAccount, _sessionUid) { acc, uid -> acc to uid }.flatMapLatest { (acc, uid) ->
            val effective = acc?.authUid?.ifBlank { uid }.orEmpty()
            if (acc?.role == "VENDOR" && effective.isNotBlank()) repository.observeVendorOrders(effective) else flowOf(emptyList())
        },
        demoAdminStore.editedScopes,
        demoAdminStore.orders
    ) { liveOrders, edited, overlayOrders ->
        if (DemoAdminStore.SCOPE_ORDERS !in edited) {
            liveOrders
        } else {
            val overlayById = overlayOrders.associateBy { it.id }
            liveOrders.map { overlayById[it.id] ?: it }
        }
    }.safeStateIn(emptyList(), "vendor_orders")

    val partnerAssignedOrders: StateFlow<List<Order>> = combine(
        combine(activeAccount, _sessionUid) { acc, uid -> acc to uid }.flatMapLatest { (acc, uid) ->
            val effective = acc?.authUid?.ifBlank { uid }.orEmpty()
            if (acc?.role == "PARTNER" && acc.approved && effective.isNotBlank()) {
                repository.observePartnerAssignedOrders(effective)
            } else flowOf(emptyList())
        },
        activeAccount,
        _sessionUid,
        demoAdminStore.editedScopes,
        demoAdminStore.orders
    ) { liveOrders, acc, uid, edited, overlayOrders ->
        if (DemoAdminStore.SCOPE_ORDERS !in edited) {
            liveOrders
        } else {
            val effectiveUid = acc?.authUid?.ifBlank { uid }.orEmpty()
            val overlayById = overlayOrders.associateBy { it.id }
            val mergedLive = liveOrders.map { overlayById[it.id] ?: it }
            val existingIds = mergedLive.map { it.id }.toSet()
            val newlyAssigned = overlayOrders.filter { o ->
                o.id !in existingIds && (
                    (acc != null && o.partnerAccountId == acc.id) ||
                        (effectiveUid.isNotBlank() && o.partnerAuthUid == effectiveUid)
                    )
            }
            (newlyAssigned + mergedLive).sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }.safeStateIn(emptyList(), "partner_orders")

    val availableOrdersForPartner: StateFlow<List<Order>> = combine(
        combine(activeAccount, _sessionUid) { acc, uid -> acc to uid }.flatMapLatest { (acc, uid) ->
            val effective = acc?.authUid?.ifBlank { uid }.orEmpty()
            if (acc?.role == "PARTNER" && acc.approved && effective.isNotBlank()) {
                repository.observeAvailableOrdersForPartners()
            } else flowOf(emptyList())
        },
        demoAdminStore.editedScopes,
        demoAdminStore.orders
    ) { liveOrders, edited, overlayOrders ->
        if (DemoAdminStore.SCOPE_ORDERS !in edited) {
            liveOrders
        } else {
            val overlayById = overlayOrders.associateBy { it.id }
            liveOrders.map { overlayById[it.id] ?: it }
                .filter { it.partnerAuthUid.isNullOrBlank() && it.status !in listOf("CANCELLED", "DELIVERED", "REFUNDED") }
        }
    }.safeStateIn(emptyList(), "available_orders")

    val myRatings: StateFlow<List<Rating>> =
        _sessionUid.flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList()) else repository.observeMyRatings(uid)
        }.safeStateIn(emptyList(), "my_ratings")

    val myTransactions: StateFlow<List<LedgerTransaction>> = combine(
        _sessionUid.flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList()) else repository.observeMyTransactions(uid)
        },
        activeAccount,
        _sessionUid,
        demoAdminStore.editedScopes,
        demoAdminStore.transactions
    ) { liveTx, acc, uid, edited, overlayTx ->
        if (DemoAdminStore.SCOPE_TRANSACTIONS !in edited) {
            liveTx
        } else {
            val existingIds = liveTx.map { it.id }.toSet()
            val matchingDemo = overlayTx.filter { tx ->
                tx.id !in existingIds && (
                    (acc != null && tx.accountId == acc.id) ||
                        (uid.isNotBlank() && tx.userAuthUid == uid)
                    )
            }
            (matchingDemo + liveTx).sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }.safeStateIn(emptyList(), "my_transactions")

    val myWithdrawals: StateFlow<List<WithdrawalRequest>> = combine(
        combine(activeAccount, _sessionUid) { acc, uid -> acc to uid }.flatMapLatest { (acc, uid) ->
            val effective = acc?.authUid?.ifBlank { uid }.orEmpty()
            if (acc != null && (acc.role == "VENDOR" || acc.role == "PARTNER") && effective.isNotBlank()) {
                repository.observeMyWithdrawals(effective)
            } else flowOf(emptyList())
        },
        demoAdminStore.editedScopes,
        demoAdminStore.withdrawals
    ) { liveWithdrawals, edited, overlayWithdrawals ->
        if (DemoAdminStore.SCOPE_WITHDRAWALS !in edited) {
            liveWithdrawals
        } else {
            val overlayById = overlayWithdrawals.associateBy { it.id }
            liveWithdrawals.map { overlayById[it.id] ?: it }
        }
    }.safeStateIn(emptyList(), "my_withdrawals")

    // Read-only Notification Center / Inbox stream (completely decoupled from live popup triggers)
    val myNotifications: StateFlow<List<AppNotification>> = combine(
        combine(_sessionUid, _isDemoAdminMode) { uid, demo -> uid to demo }.flatMapLatest { (uid, demo) ->
            when {
                demo -> demoAdminStore.notifications
                uid.isBlank() -> flowOf(emptyList())
                else -> repository.observeMyNotifications(uid)
            }
        },
        _isDemoAdminMode,
        _sessionUid,
        demoAdminStore.editedScopes,
        demoAdminStore.notifications
    ) { baseNotifs, demo, uid, edited, demoNotifs ->
        if (demo || DemoAdminStore.SCOPE_NOTIFICATIONS !in edited) {
            baseNotifs
        } else {
            val overlayById = demoNotifs.associateBy { it.id }
            val updated = baseNotifs.map { overlayById[it.id] ?: it }
            val existingIds = updated.map { it.id }.toSet()
            val extra = demoNotifs.filter { n ->
                n.id !in existingIds && (n.recipientAuthUid == uid || n.recipientAuthUid.isBlank())
            }
            (extra + updated).sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }.safeStateIn(emptyList(), "my_notifications")

    // Live OS / popup notification stream (replay = 0 so recomposition or resume NEVER replays alerts)
    private val _liveNotificationAlerts = MutableSharedFlow<NotificationPopupGuard.LiveNotificationAlert>(
        replay = 0,
        extraBufferCapacity = 32
    )
    val liveNotificationAlerts: SharedFlow<NotificationPopupGuard.LiveNotificationAlert> =
        _liveNotificationAlerts.asSharedFlow()

    // Per-session runtime deduplication & cutoff state (strictly reset on logout or account switch)
    private var liveNotificationJob: Job? = null
    private var activeNotifUid: String = ""
    private var appSessionStartMillis: Long = System.currentTimeMillis()
    private val seenNotificationIds = mutableSetOf<String>()
    private val seenCollapseKeys = mutableSetOf<String>()
    private val cachedOrderStatuses = mutableMapOf<String, String>()
    private var lastReadAtMillis: Long = 0L
    private var lastSessionTimestampMillis: Long = 0L
    private var lastSeenNotificationId: String = ""

    val mySupportTickets: StateFlow<List<SupportTicket>> = combine(
        _sessionUid.flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList()) else repository.observeMySupportTickets(uid)
        },
        demoAdminStore.editedScopes,
        demoAdminStore.supportTickets
    ) { liveTickets, edited, overlayTickets ->
        if (DemoAdminStore.SCOPE_SUPPORT_TICKETS !in edited) {
            liveTickets
        } else {
            val overlayById = overlayTickets.associateBy { it.id }
            liveTickets.map { overlayById[it.id] ?: it }
        }
    }.safeStateIn(emptyList(), "my_tickets")

    val myReferrals: StateFlow<List<ReferralRecord>> =
        _sessionUid.flatMapLatest { uid ->
            if (uid.isBlank()) flowOf(emptyList()) else repository.observeMyReferrals(uid)
        }.safeStateIn(emptyList(), "my_referrals")

    // Active post-order free chat messages
    val activeChatMessages: StateFlow<List<ChatMessage>> = combine(
        combine(_activeChatOrderId, _isAdminSession, _isDemoAdminMode, _sessionUid) { id, admin, demo, uid ->
            listOf(id, admin, demo, uid)
        }.flatMapLatest { values ->
            val id = values[0] as String?
            val admin = values[1] as Boolean
            val demo = values[2] as Boolean
            val uid = values[3] as String
            when {
                id.isNullOrBlank() -> flowOf(emptyList())
                demo -> demoAdminStore.chatMessagesByOrder.map { it[id].orEmpty() }
                else -> repository.observeOrderMessages(id, uid.ifBlank { firebaseAuthUid }, admin)
            }
        },
        _activeChatOrderId,
        _isDemoAdminMode,
        demoAdminStore.editedScopes,
        demoAdminStore.chatMessagesByOrder
    ) { baseMessages, orderId, demo, edited, demoChatMap ->
        if (demo || orderId.isNullOrBlank() || DemoAdminStore.SCOPE_CHAT !in edited) {
            baseMessages
        } else {
            val existingIds = baseMessages.map { it.id }.toSet()
            val extra = demoChatMap[orderId].orEmpty().filter { it.id !in existingIds }
            (baseMessages + extra).sortedBy { it.createdAt?.seconds ?: 0L }
        }
    }.safeStateIn(emptyList(), "chat_messages")

    init {
        if (firebaseAuthUid.isNotBlank()) {
            repository.setActiveSessionUid(firebaseAuthUid)
        }
        val stored = sessionStore?.load()
        if (stored != null) {
            repository.setActiveSessionUid(stored.sessionUid)
            _sessionUid.value = stored.sessionUid
            _activeAccountId.value = stored.accountId
            if (_selectedPinCode.value.isBlank() && FormatUtils.isValidIndianPin(stored.pinCode)) {
                _selectedPinCode.value = stored.pinCode
                _selectedLocality.value = "PIN ${stored.pinCode}"
                _selectedFullAddress.value = "PIN ${stored.pinCode}"
                _hasValidatedPin.value = true
            }
            viewModelScope.launch {
                repository.loadAccountById(stored.accountId).onSuccess { acc ->
                    if (acc == null || acc.blocked) {
                        sessionStore.clear()
                        _activeAccountId.value = null
                        _sessionUid.value = firebaseAuthUid
                        repository.setActiveSessionUid(firebaseAuthUid)
                    } else {
                        _cachedActiveAccount.value = acc
                        if (_selectedPinCode.value.isBlank() && FormatUtils.isValidIndianPin(acc.pinCode)) {
                            applyAccountLocationIfUnset(acc)
                        }
                        if (acc.preferredLanguage.isNotBlank()) {
                            _preferredLanguage.value = acc.preferredLanguage
                            sessionStore.saveLanguage(acc.preferredLanguage)
                        }
                    }
                }
            }
        }
        startNotificationLifecycleCoordinator()
        startGlobalSyncBroadcastListener()
    }

    private fun startGlobalSyncBroadcastListener() {
        globalSyncBroadcastJob?.cancel()
        globalSyncBroadcastJob = viewModelScope.launch {
            repository.observeGlobalSyncEvents(sinceMillis = appSessionStartMillis).collect { event ->
                val eventKey = event.idempotencyKey.ifBlank { event.id }
                FirestoreSyncManager.recordBroadcastReceived(
                    summary = "${event.entityType}:${event.eventType}",
                    idempotencyKey = eventKey
                )
                if (_isDemoAdminMode.value) {
                    demoAdminStore.syncEvents.update { current ->
                        if (current.any { it.idempotencyKey == eventKey || (event.id.isNotBlank() && it.id == event.id) }) {
                            current
                        } else {
                            (listOf(event) + current).take(50)
                        }
                    }
                }
            }
        }
    }

    private fun startNotificationLifecycleCoordinator() {
        // Seed cached order statuses from live customer orders without triggering popups
        viewModelScope.launch {
            customerOrders.collect { orders ->
                orders.forEach { ord ->
                    val st = ord.status.trim().uppercase()
                    if (ord.id.isNotBlank() && st.isNotBlank()) {
                        cachedOrderStatuses[ord.id] = st
                    }
                }
            }
        }

        // Attach/detach live post-cutoff notification listener strictly per active user session
        viewModelScope.launch {
            combine(_sessionUid, _isDemoAdminMode) { uid, demo -> uid.trim() to demo }
                .collectLatest { (uid, demo) ->
                    // Checkpoint previous user's session timestamp before tearing down
                    if (activeNotifUid.isNotBlank() && activeNotifUid != uid) {
                        persistNotificationCursor(
                            uid = activeNotifUid,
                            updateSessionTimestamp = true,
                            syncRemote = true
                        )
                    }
                    liveNotificationJob?.cancel()
                    liveNotificationJob = null
                    resetRuntimeNotificationCaches()
                    activeNotifUid = uid

                    if (demo || uid.isBlank()) return@collectLatest

                    // 1. Load per-user persisted local state immediately (before Firestore attaches)
                    val localCursor = sessionStore?.loadNotificationState(uid) ?: LocalNotificationCursor()
                    seenNotificationIds.addAll(localCursor.seenNotificationIds)
                    cachedOrderStatuses.putAll(localCursor.lastOrderStatuses)
                    lastReadAtMillis = localCursor.lastReadAtMillis
                    lastSessionTimestampMillis = localCursor.lastSessionTimestampMillis
                    lastSeenNotificationId = localCursor.lastSeenNotificationId

                    // 2. Merge with per-user Firestore notification_states/{uid}
                    val remoteState = repository.loadUserNotificationState(uid)
                    if (remoteState != null) {
                        seenNotificationIds.addAll(remoteState.seenNotificationIds)
                        if (remoteState.lastReadAtMillis > lastReadAtMillis) {
                            lastReadAtMillis = remoteState.lastReadAtMillis
                        }
                        if (remoteState.lastSessionTimestampMillis > lastSessionTimestampMillis) {
                            lastSessionTimestampMillis = remoteState.lastSessionTimestampMillis
                        }
                        if (remoteState.lastSeenNotificationId.isNotBlank() && lastSeenNotificationId.isBlank()) {
                            lastSeenNotificationId = remoteState.lastSeenNotificationId
                        }
                    }

                    // Effective cutoff ensures historical records before app launch / last session / last read NEVER replay
                    val liveCutoffMillis = maxOf(
                        appSessionStartMillis,
                        lastSessionTimestampMillis,
                        lastReadAtMillis
                    )

                    liveNotificationJob = viewModelScope.launch {
                        repository.observeLiveNotificationEvents(uid, liveCutoffMillis).collect { event ->
                            when (event) {
                                is EmoKartRepository.LiveNotificationSnapshotEvent.InitialBaseline -> {
                                    // Record existing historical notifications as baseline-seen so they never replay as popups
                                    // while preserving their unread status inside the read-only Notification Center Inbox.
                                    event.notifications.forEach { n ->
                                        if (n.id.isNotBlank()) seenNotificationIds.add(n.id)
                                        seenCollapseKeys.add(NotificationPopupGuard.computeCollapseKey(n))
                                        val st = NotificationPopupGuard.extractOrderStatus(n)
                                        if (n.orderId.isNotBlank() && st.isNotBlank() && n.orderId !in cachedOrderStatuses) {
                                            cachedOrderStatuses[n.orderId] = st
                                        }
                                        if (!n.read && !n.dismissed) {
                                            NotificationPopupGuard.logDecision(
                                                shown = false,
                                                notificationId = n.id,
                                                collapseKey = NotificationPopupGuard.computeCollapseKey(n),
                                                reason = NotificationPopupGuard.SkipReason.INITIAL_SNAPSHOT_REPLAY.code
                                            )
                                        }
                                    }
                                    persistNotificationCursor(
                                        uid = uid,
                                        updateSessionTimestamp = false,
                                        syncRemote = false
                                    )
                                }
                                is EmoKartRepository.LiveNotificationSnapshotEvent.LiveAdded -> {
                                    val notif = event.notification
                                    val activeRole = when {
                                        _isAdminSession.value -> "ADMIN"
                                        else -> activeAccount.value?.role ?: "CUSTOMER"
                                    }
                                    val dynamicCutoff = maxOf(
                                        appSessionStartMillis,
                                        lastSessionTimestampMillis,
                                        lastReadAtMillis
                                    )
                                    val decision = NotificationPopupGuard.evaluatePopupCandidate(
                                        notif = notif,
                                        activeUid = uid,
                                        activeRole = activeRole,
                                        isInitialSnapshot = false,
                                        cutoffMillis = dynamicCutoff,
                                        seenNotificationIds = seenNotificationIds,
                                        seenCollapseKeys = seenCollapseKeys,
                                        cachedOrderStatuses = cachedOrderStatuses
                                    )
                                    if (decision is NotificationPopupGuard.PopupDecision.Show) {
                                        val alert = decision.alert
                                        if (notif.id.isNotBlank()) {
                                            seenNotificationIds.add(notif.id)
                                            lastSeenNotificationId = notif.id
                                        }
                                        seenCollapseKeys.add(alert.collapseKey)
                                        if (alert.orderId.isNotBlank() && alert.orderStatus.isNotBlank()) {
                                            cachedOrderStatuses[alert.orderId] = alert.orderStatus
                                        }
                                        persistNotificationCursor(
                                            uid = uid,
                                            updateSessionTimestamp = false,
                                            syncRemote = true
                                        )
                                        _liveNotificationAlerts.tryEmit(alert)
                                    }
                                }
                            }
                        }
                    }
                }
        }
    }

    private fun resetRuntimeNotificationCaches() {
        appSessionStartMillis = System.currentTimeMillis()
        seenNotificationIds.clear()
        seenCollapseKeys.clear()
        cachedOrderStatuses.clear()
        lastReadAtMillis = 0L
        lastSessionTimestampMillis = 0L
        lastSeenNotificationId = ""
    }

    private fun persistNotificationCursor(
        uid: String,
        updateSessionTimestamp: Boolean,
        syncRemote: Boolean
    ) {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank() || _isDemoAdminMode.value) return
        val now = System.currentTimeMillis()
        if (updateSessionTimestamp && now > lastSessionTimestampMillis) {
            lastSessionTimestampMillis = now
        }
        val boundedSeen = seenNotificationIds.toList().takeLast(250).toSet()
        sessionStore?.saveNotificationState(
            cleanUid,
            LocalNotificationCursor(
                lastSeenNotificationId = lastSeenNotificationId,
                lastReadAtMillis = lastReadAtMillis,
                lastSessionTimestampMillis = lastSessionTimestampMillis,
                seenNotificationIds = boundedSeen,
                lastOrderStatuses = cachedOrderStatuses.toMap()
            )
        )
        if (syncRemote) {
            val snapLastSeenId = lastSeenNotificationId
            val snapLastReadAt = lastReadAtMillis
            val snapLastSession = lastSessionTimestampMillis
            val snapSeen = boundedSeen.toList()
            viewModelScope.launch {
                repository.saveUserNotificationState(
                    uid = cleanUid,
                    lastSeenNotificationId = snapLastSeenId,
                    lastReadAtMillis = snapLastReadAt,
                    lastSessionTimestampMillis = snapLastSession,
                    seenNotificationIds = snapSeen
                )
            }
        }
    }

    fun recordNotificationSessionCheckpoint() {
        val uid = activeNotifUid.ifBlank { _sessionUid.value.trim() }
        if (uid.isBlank() || _isDemoAdminMode.value) return
        persistNotificationCursor(uid = uid, updateSessionTimestamp = true, syncRemote = true)
    }

    override fun onCleared() {
        val uid = activeNotifUid.ifBlank { _sessionUid.value.trim() }
        if (uid.isNotBlank() && !_isDemoAdminMode.value) {
            sessionStore?.recordLastSessionTimestamp(uid, System.currentTimeMillis())
        }
        liveNotificationJob?.cancel()
        globalSyncBroadcastJob?.cancel()
        super.onCleared()
    }

    private fun persistCurrentLocation() {
        sessionStore?.saveSelectedLocation(
            com.example.data.StoredLocation(
                pinCode = _selectedPinCode.value,
                locality = _selectedLocality.value,
                fullAddress = _selectedFullAddress.value,
                latitude = _currentLat.value,
                longitude = _currentLng.value
            )
        )
    }

    private fun applyAccountLocationIfUnset(account: Account) {
        val accPin = account.pinCode.trim()
        val accAddr = account.address.orEmpty().trim()
        // Never overwrite an unset location with synthetic default Mumbai when the account has no real saved address
        val isLegacySyntheticMumbai = accPin == "400001" && (
            accAddr.isBlank() ||
                accAddr.equals("Fort, Mumbai", ignoreCase = true) ||
                accAddr.equals("PIN 400001", ignoreCase = true)
        )
        if (!FormatUtils.isValidIndianPin(accPin) || isLegacySyntheticMumbai) return
        _selectedPinCode.value = accPin
        val localityFromAddr = accAddr.substringBefore(",").trim().ifBlank { "PIN $accPin" }
        _selectedLocality.value = localityFromAddr
        _selectedFullAddress.value = accAddr.ifBlank { "PIN $accPin" }
        val accLat = account.latitude ?: 0.0
        val accLng = account.longitude ?: 0.0
        if (accLat != 0.0 || accLng != 0.0) {
            _currentLat.value = accLat
            _currentLng.value = accLng
        }
        _hasValidatedPin.value = true
        persistCurrentLocation()
    }

    // Admin streams (active ONLY during Admin session; Demo Admin reads strictly from sandboxed DemoAdminStore)
    val adminAllAccounts: StateFlow<List<Account>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.accounts
            admin -> repository.observeAllAccountsForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_accounts")

    private val _selectedFlaggedAccountId = MutableStateFlow<String?>(null)
    val selectedFlaggedAccountId: StateFlow<String?> = _selectedFlaggedAccountId.asStateFlow()

    val selectedFlaggedAccountCancellationLogs: StateFlow<List<CancellationLog>> = combine(
        _isAdminSession,
        _isDemoAdminMode,
        _selectedFlaggedAccountId
    ) { admin, demo, accId ->
        Triple(admin, demo, accId)
    }.flatMapLatest { (admin, demo, accId) ->
        if (accId.isNullOrBlank()) {
            flowOf(emptyList())
        } else if (demo) {
            demoAdminStore.cancellationLogsByAccount.map { it[accId].orEmpty() }
        } else if (admin) {
            repository.observeCancellationLogsForAccount(accId)
        } else {
            flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "flagged_user_cancellation_logs")

    fun selectFlaggedAccountForLogs(accountId: String?) {
        _selectedFlaggedAccountId.value = accountId
    }

    val adminAllVendors: StateFlow<List<Vendor>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.vendors
            admin -> repository.observeAllVendorsForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_vendors")

    val adminAllProducts: StateFlow<List<Product>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.products
            admin -> repository.observeAllProductsForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_products")

    val adminAllOrders: StateFlow<List<Order>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.orders
            admin -> repository.observeAllOrdersForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_orders")

    val adminAllWithdrawals: StateFlow<List<WithdrawalRequest>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.withdrawals
            admin -> repository.observeAllWithdrawalsForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_withdrawals")

    val adminAllTransactions: StateFlow<List<LedgerTransaction>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.transactions
            admin -> repository.observeAllTransactionsForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_transactions")

    val adminCommissionAuditLogs: StateFlow<List<CommissionAuditLog>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.commissionAuditLogs
            admin -> repository.observeCommissionAuditLogsForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_commission_audit_logs")

    val adminPaymentGatewaySecrets: StateFlow<PaymentGatewaySecretVault> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.paymentGatewaySecretVault
            admin -> repository.observePaymentGatewaySecretVault()
            else -> flowOf(PaymentGatewaySecretVault())
        }
    }.safeStateIn(PaymentGatewaySecretVault(), "admin_gateway_secrets")

    private fun resolveActivePaymentVaultSecret(): String =
        sessionStore?.loadPaymentVaultSecret().orEmpty().trim()

    private fun resolveInitialVaultSecretMask(): String =
        sessionStore?.loadPaymentVaultSecretMask().orEmpty().trim()

    private val _adminVaultSecretMask = MutableStateFlow(resolveInitialVaultSecretMask())

    val adminPaymentVaultSecretMask: StateFlow<String> = combine(
        _isDemoAdminMode,
        demoAdminStore.paymentVaultSecretMask,
        _adminVaultSecretMask
    ) { demo, demoMask, realMask ->
        if (demo) demoMask else realMask
    }.safeStateIn(resolveInitialVaultSecretMask(), "admin_payment_vault_secret_mask")

    val adminPaymentLogs: StateFlow<List<PaymentTransactionLog>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.paymentLogs
            admin -> repository.observeAllPaymentLogsForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_payment_logs")

    val adminAuditLogs: StateFlow<List<AdminAuditLog>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.adminAuditLogs
            admin -> repository.observeAdminAuditLogs()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_audit_logs")

    val adminAllSupportTickets: StateFlow<List<SupportTicket>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.supportTickets
            admin -> repository.observeAllSupportTicketsForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_tickets")

    val adminAllReferrals: StateFlow<List<ReferralRecord>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.referrals
            admin -> repository.observeAllReferralsForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_referrals")

    val adminCategories: StateFlow<List<CatalogCategory>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.categories
            admin -> repository.observeAllCatalogCategoriesForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_categories")

    val adminSubCategories: StateFlow<List<CatalogSubCategory>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.subCategories
            admin -> repository.observeAllCatalogSubCategoriesForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_subcategories")

    val adminAppBanners: StateFlow<List<AppBanner>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.banners
            admin -> repository.observeAllAppBannersForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_banners")

    val adminAllCoupons: StateFlow<List<CouponOffer>> = combine(_isAdminSession, _isDemoAdminMode) { admin, demo ->
        admin to demo
    }.flatMapLatest { (admin, demo) ->
        when {
            demo -> demoAdminStore.coupons
            admin -> repository.observeAllCouponsForAdmin()
            else -> flowOf(emptyList())
        }
    }.safeStateIn(emptyList(), "admin_coupons")

    // Recently Ordered products derived from customerOrders & approvedProducts
    val recentlyOrderedProducts: StateFlow<List<Product>> = combine(customerOrders, approvedProducts) { orders, prods ->
        val prodById = prods.associateBy { it.id }
        orders.flatMap { it.parsedItems() }
            .mapNotNull { prodById[it.productId] }
            .distinctBy { it.id }
            .take(8)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- ACTIONS ---
    fun clearBanner() {
        _banner.value = null
    }

    fun showMessage(msg: String, isError: Boolean = false) {
        _banner.value = PortalUiBanner(msg, isError)
    }

    fun openAuthPortal(show: Boolean) {
        _showAuthPortal.value = show
    }

    fun setThemeMode(mode: AppThemeMode) {
        _themeMode.value = mode
        sessionStore?.saveThemeMode(mode)
        showMessage("Display theme set to ${mode.label}")
    }

    fun setLiveGpsTracking(enabled: Boolean) {
        // Customer / user app uses foreground one-time location only; continuous tracking is strictly blocked.
        val isPartner = activeAccount.value?.role == "PARTNER"
        _liveGpsTrackingEnabled.value = enabled && isPartner
    }

    fun setPreferredLanguage(languageCode: String) {
        val resolved = IndianLanguage.fromCode(languageCode).code
        _preferredLanguage.value = resolved
        sessionStore?.saveLanguage(resolved)
        val acc = activeAccount.value
        if (acc != null && currentAuthUid.isNotBlank()) {
            viewModelScope.launch {
                repository.updateAccountLanguage(acc.id, resolved)
            }
        }
        val lang = IndianLanguage.fromCode(resolved)
        showMessage("Language set to ${lang.nativeName} (${lang.englishName})")
    }

    fun applyCouponCode(code: String) {
        val clean = code.trim().uppercase().replace(" ", "")
        if (clean.isBlank()) {
            _appliedCouponCode.value = ""
            return
        }
        val match = activeCoupons.value.firstOrNull { it.code.equals(clean, ignoreCase = true) }
        if (match == null || !match.active) {
            showMessage("Coupon '$clean' is invalid or inactive", true)
            return
        }
        if (match.isExpired()) {
            showMessage("Coupon '$clean' has expired", true)
            return
        }
        if (match.isUsageExhausted()) {
            showMessage("Coupon '$clean' has reached its usage limit", true)
            return
        }
        if (!CouponCalculator.isApplicableToLocation(match, _selectedPinCode.value, _selectedLocality.value, _selectedFullAddress.value)) {
            showMessage("No Active Offers At Your Location for '$clean'.", true)
            return
        }
        _appliedCouponCode.value = match.code
        showMessage("Coupon '${match.code}' selected! Apply at checkout.")
    }

    fun clearAppliedCoupon() {
        _appliedCouponCode.value = ""
    }

    fun adminSaveCouponOffer(
        existingId: String?,
        code: String,
        title: String,
        description: String?,
        discountType: String,
        discountValue: Double,
        maxDiscountAmount: Double,
        minOrderAmount: Double,
        locationScope: String,
        targetPinCodesCsv: String,
        targetCityAreasCsv: String,
        applicableCategoryCode: String?,
        usageLimit: Int,
        expiresInDays: Int?,
        active: Boolean,
        badgeText: String?
    ) {
        val pins = targetPinCodesCsv.split(",", " ", "\n").map { it.trim() }.filter { it.isNotBlank() }
        val areas = targetCityAreasCsv.split(",", "\n").map { it.trim() }.filter { it.isNotBlank() }
        val expiresAtMillis = if (expiresInDays != null && expiresInDays > 0) {
            System.currentTimeMillis() + expiresInDays.toLong() * 24L * 60L * 60L * 1000L
        } else 0L
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveCoupon(
                existingId = existingId,
                code = code,
                title = title,
                description = description,
                discountType = discountType,
                discountValue = discountValue,
                maxDiscountAmount = maxDiscountAmount,
                minOrderAmount = minOrderAmount,
                locationScope = locationScope,
                targetPinCodes = pins,
                targetCityAreas = areas,
                applicableCategoryCode = applicableCategoryCode,
                usageLimit = usageLimit,
                expiresAtMillis = expiresAtMillis,
                active = active,
                badgeText = badgeText
            )
            showMessage(
                if (existingId.isNullOrBlank()) "Coupon '${code.trim().uppercase()}' created! (Live in App)"
                else "Coupon '${code.trim().uppercase()}' updated! (Live in App)"
            )
            return
        }
        viewModelScope.launch {
            repository.saveCouponOffer(
                existingId = existingId,
                code = code,
                title = title,
                description = description,
                discountType = discountType,
                discountValue = discountValue,
                maxDiscountAmount = maxDiscountAmount,
                minOrderAmount = minOrderAmount,
                locationScope = locationScope,
                targetPinCodes = pins,
                targetCityAreas = areas,
                applicableCategoryCode = applicableCategoryCode,
                usageLimit = usageLimit,
                expiresAtMillis = expiresAtMillis,
                active = active,
                badgeText = badgeText
            ).onSuccess {
                showMessage(if (existingId.isNullOrBlank()) "Coupon '${code.trim().uppercase()}' created!" else "Coupon '${code.trim().uppercase()}' updated!")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Failed to save coupon", true)
            }
        }
    }

    fun adminToggleCouponActive(couponId: String, active: Boolean) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.toggleCoupon(couponId, active)
            showMessage(if (active) "Coupon activated (Live in App)" else "Coupon paused (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.toggleCouponActive(couponId, active)
                .onSuccess { showMessage(if (active) "Coupon activated" else "Coupon paused") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to update coupon", true) }
        }
    }

    fun adminDeleteCouponOffer(couponId: String) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.deleteCoupon(couponId)
            showMessage("Coupon deleted (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.deleteCouponOffer(couponId)
                .onSuccess { showMessage("Coupon deleted") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to delete coupon", true) }
        }
    }

    fun triggerSosSafetyAlert(orderId: String? = null, note: String = "") {
        val acc = activeAccount.value
        val lat = _currentLat.value
        val lng = _currentLng.value
        val pin = _selectedPinCode.value
        val locality = _selectedLocality.value
        val mapsLink = "https://maps.google.com/?q=$lat,$lng"
        if (acc == null || currentAuthUid.isBlank()) {
            showMessage("Emergency SOS ready: Dial 112 or share your live location immediately.")
            return
        }
        val details = buildString {
            append("URGENT INDIAN SOS ALERT triggered by ${acc.fullName} (${acc.role}, WhatsApp: +91 ${acc.phone}). ")
            append("Location: $locality (PIN $pin) • GPS: $mapsLink.")
            if (!orderId.isNullOrBlank()) append(" Active Order: #${orderId.takeLast(6)}.")
            if (note.isNotBlank()) append(" Note: $note")
        }
        viewModelScope.launch {
            repository.submitSupportTicket(
                userName = acc.fullName,
                userRole = acc.role,
                subject = "SOS EMERGENCY ALERT (${acc.role})",
                message = details,
                orderId = orderId,
                disputeType = "SOS_EMERGENCY"
            ).onSuccess {
                showMessage("SOS Safety Alert sent to EmoKart Admin with your GPS location!")
            }.onFailure {
                showMessage("Could not reach server; dial 112 directly for immediate help.", true)
            }
        }
    }

    fun validatePinCode(pin: String, locality: String = "Area $pin") {
        val clean = pin.trim()
        if (!FormatUtils.isValidIndianPin(clean)) {
            showMessage("Please enter a valid 6-digit Indian PIN code", isError = true)
            return
        }
        _selectedPinCode.value = clean
        _selectedLocality.value = locality
        if (_selectedFullAddress.value.isBlank() || !_selectedFullAddress.value.contains(clean)) {
            _selectedFullAddress.value = if (locality.contains(clean)) locality else "$locality, $clean"
        }
        _hasValidatedPin.value = true
        persistCurrentLocation()
    }

    fun clearSelectedLocation() {
        _selectedPinCode.value = ""
        _selectedLocality.value = ""
        _selectedFullAddress.value = ""
        _currentLat.value = 0.0
        _currentLng.value = 0.0
        _hasValidatedPin.value = false
        _liveGpsTrackingEnabled.value = false
        sessionStore?.clearSelectedLocation()
    }

    fun applyDetectedLocation(loc: DetectedLocation, silent: Boolean = false) {
        val acc = activeAccount.value
        val validPin = loc.pinCode.trim().takeIf { FormatUtils.isValidIndianPin(it) }
        if (validPin != null) {
            _selectedPinCode.value = validPin
        }
        val cleanFullAddress = loc.fullAddress.trim().ifBlank { loc.locality.trim() }
        val cleanLocality = loc.locality.trim().ifBlank { _selectedLocality.value }
        if (cleanLocality.isNotBlank()) {
            _selectedLocality.value = cleanLocality
        }
        if (cleanFullAddress.isNotBlank()) {
            _selectedFullAddress.value = cleanFullAddress
        }
        if (!(loc.latitude == 0.0 && loc.longitude == 0.0)) {
            _currentLat.value = loc.latitude
            _currentLng.value = loc.longitude
        }
        val effectivePin = validPin
            ?: _selectedPinCode.value.trim().takeIf { FormatUtils.isValidIndianPin(it) }
            ?: acc?.pinCode?.trim()?.takeIf { FormatUtils.isValidIndianPin(it) }
            ?: ""
        if (validPin != null || FormatUtils.isValidIndianPin(effectivePin)) {
            if (effectivePin.isNotBlank() && _selectedPinCode.value.isBlank()) {
                _selectedPinCode.value = effectivePin
            }
            _hasValidatedPin.value = true
        } else if (!silent && acc?.role != "PARTNER") {
            showMessage("Full address selected — please verify your 6-digit PIN code.", true)
        }
        persistCurrentLocation()
        // Clear any previously selected coupon if it is no longer valid for the updated location
        val activeCode = _appliedCouponCode.value
        if (activeCode.isNotBlank()) {
            val activeCoupon = activeCoupons.value.firstOrNull { it.code.equals(activeCode, ignoreCase = true) }
            if (activeCoupon == null || !CouponCalculator.isApplicableToLocation(
                    activeCoupon,
                    _selectedPinCode.value,
                    _selectedLocality.value,
                    _selectedFullAddress.value
                )
            ) {
                _appliedCouponCode.value = ""
            }
        }

        val effectiveLat = if (loc.latitude == 0.0 && loc.longitude == 0.0) _currentLat.value else loc.latitude
        val effectiveLng = if (loc.latitude == 0.0 && loc.longitude == 0.0) _currentLng.value else loc.longitude

        // Also update active account GPS if logged in
        if (acc != null && currentAuthUid.isNotBlank()) {
            viewModelScope.launch {
                if (acc.role == "PARTNER") {
                    // For Delivery Partners, push live GPS coordinates cleanly without overwriting saved profile address on periodic ticks
                    if (!(effectiveLat == 0.0 && effectiveLng == 0.0)) {
                        if (acc.online == true) {
                            repository.setPartnerOnline(acc, true, effectiveLat, effectiveLng)
                        }
                        partnerAssignedOrders.value
                            .filter { PartnerPickupMatcher.isActivePartnerDelivery(it) }
                            .forEach { repository.updatePartnerLiveCoordinates(it.id, effectiveLat, effectiveLng) }
                    }
                    if (!silent && FormatUtils.isValidIndianPin(effectivePin)) {
                        repository.updateAccountProfile(
                            accountId = acc.id,
                            fullName = acc.fullName,
                            phone = acc.phone,
                            pinCode = effectivePin,
                            address = cleanFullAddress.ifBlank { acc.address ?: "" },
                            lat = effectiveLat,
                            lng = effectiveLng,
                            vehicleType = acc.vehicleType,
                            vehicleNumber = acc.vehicleNumber
                        )
                    }
                } else if (FormatUtils.isValidIndianPin(effectivePin)) {
                    repository.updateAccountProfile(
                        accountId = acc.id,
                        fullName = acc.fullName,
                        phone = acc.phone,
                        pinCode = effectivePin,
                        address = cleanFullAddress.ifBlank { acc.address ?: "" },
                        lat = effectiveLat,
                        lng = effectiveLng,
                        vehicleType = acc.vehicleType,
                        vehicleNumber = acc.vehicleNumber
                    )
                }
            }
        }
    }

    fun updateManualLocation(pinCode: String, locality: String, fullAddress: String, lat: Double? = null, lng: Double? = null) {
        val clean = pinCode.trim()
        if (!FormatUtils.isValidIndianPin(clean)) {
            showMessage("Please enter a valid 6-digit Indian PIN code", true)
            return
        }
        val finalLat = lat ?: _currentLat.value
        val finalLng = lng ?: _currentLng.value
        val finalLoc = locality.trim().ifBlank { "PIN $clean" }
        val finalAddr = fullAddress.trim().ifBlank { finalLoc }
        applyDetectedLocation(
            DetectedLocation(
                latitude = finalLat,
                longitude = finalLng,
                pinCode = clean,
                locality = finalLoc,
                fullAddress = finalAddr
            )
        )
    }

    fun updateSearchQuery(q: String) { _searchQuery.value = q }
    fun updateCategoryCode(catCode: String?) {
        _selectedCategoryCode.value = catCode
        _selectedSubCategoryName.value = null
    }
    fun updateSubCategoryName(subName: String?) { _selectedSubCategoryName.value = subName }
    fun toggleHighRatingsOnly() { _highRatingsOnly.value = !_highRatingsOnly.value }
    fun updateSortOption(opt: ProductSortOption) { _sortOption.value = opt }
    fun setCustomerVegModeOn(enabled: Boolean) { _vegModeOn.value = enabled }
    fun setVegMode(enabled: Boolean) { _vegModeEnabled.value = enabled }
    fun setNonVegMode(enabled: Boolean) { _nonVegModeEnabled.value = enabled }
    fun selectAllDietaryMode() {
        _vegModeOn.value = false
        _vegModeEnabled.value = true
        _nonVegModeEnabled.value = true
    }
    fun selectVegOnlyMode() {
        _vegModeOn.value = false
        _vegModeEnabled.value = true
        _nonVegModeEnabled.value = false
        val nonVegChipIds = customerFilterConfig.value.customOptions
            .filter { it.typeEnum() == CustomerFilterType.DIETARY && it.stringValue.equals("NON_VEG", ignoreCase = true) }
            .map { it.id }
            .toSet()
        if (nonVegChipIds.isNotEmpty()) {
            _customerActiveFilters.update { it.copy(activeOptionIds = it.activeOptionIds - nonVegChipIds) }
        }
    }
    fun selectNonVegOnlyMode() {
        _vegModeOn.value = false
        _vegModeEnabled.value = false
        _nonVegModeEnabled.value = true
        val vegChipIds = customerFilterConfig.value.customOptions
            .filter {
                it.typeEnum() == CustomerFilterType.DIETARY &&
                    (it.stringValue.equals("PURE_VEG", ignoreCase = true) || it.stringValue.equals("VEG", ignoreCase = true))
            }
            .map { it.id }
            .toSet()
        _customerActiveFilters.update {
            it.copy(
                pureVegStoresOnly = false,
                activeOptionIds = it.activeOptionIds - vegChipIds
            )
        }
    }

    fun toggleCustomerFilterOption(option: CustomerFilterOption) {
        if (option.typeEnum() == CustomerFilterType.SORT) {
            val targetSort = ProductSortOption.fromRaw(option.stringValue)
            _sortOption.value = if (_sortOption.value == targetSort) ProductSortOption.RECOMMENDED else targetSort
            return
        }
        _customerActiveFilters.update { current ->
            val nextIds = if (option.id in current.activeOptionIds) {
                current.activeOptionIds - option.id
            } else {
                current.activeOptionIds + option.id
            }
            current.copy(activeOptionIds = nextIds)
        }
    }

    fun updateCustomerActiveFilters(filters: CustomerActiveFilters) {
        _customerActiveFilters.value = filters
    }

    fun clearAllCustomerFilters() {
        _customerActiveFilters.value = CustomerActiveFilters()
        _highRatingsOnly.value = false
        _sortOption.value = ProductSortOption.RECOMMENDED
    }

    // Registration & Login (NO Google Authentication required for Users)
    private fun activateUserSession(account: Account) {
        repository.setActiveSessionUid(account.authUid)
        _cachedActiveAccount.value = account
        _sessionUid.value = account.authUid
        _activeAccountId.value = account.id
        _isAdminSession.value = false
        _showAuthPortal.value = false
        if (_selectedPinCode.value.isBlank()) {
            applyAccountLocationIfUnset(account)
        }
        _vegModeOn.value = false
        if (account.role != "PARTNER") {
            _liveGpsTrackingEnabled.value = false
        } else {
            val accLat = account.latitude ?: 0.0
            val accLng = account.longitude ?: 0.0
            if (!PartnerPickupMatcher.hasValidCoordinates(_currentLat.value, _currentLng.value) &&
                PartnerPickupMatcher.hasValidCoordinates(accLat, accLng)
            ) {
                _currentLat.value = accLat
                _currentLng.value = accLng
            }
            if (account.approved) {
                viewModelScope.launch { repository.syncPartnerPresence(account) }
            }
        }
        if (account.preferredLanguage.isNotBlank()) {
            _preferredLanguage.value = account.preferredLanguage
            sessionStore?.saveLanguage(account.preferredLanguage)
        }
        sessionStore?.save(account.id, account.authUid, _selectedPinCode.value.ifBlank { account.pinCode })
    }

    fun registerAccount(
        username: String,
        fullName: String,
        phone: String,
        email: String?,
        password: String,
        confirmPassword: String,
        role: String,
        pinCode: String,
        address: String?,
        referredByCode: String?,
        acceptedLegal: Boolean,
        shopName: String? = null,
        shopCategories: List<String> = listOf("FOOD"),
        vendorDietaryType: String = "",
        servicePinCodes: List<String> = emptyList(),
        vehicleType: String? = null,
        vehicleNumber: String? = null,
        preferredLanguage: String = _preferredLanguage.value,
        whatsappVerified: Boolean = false
    ) {
        if (username.trim().length < 3) return showMessage("Username must be at least 3 characters", true)
        if (fullName.trim().length < 2) return showMessage("Enter your full name", true)
        val normalizedPhone = FormatUtils.normalizeIndianWhatsApp(phone)
        if (normalizedPhone.isEmpty()) {
            return showMessage("Enter a valid mandatory 10-digit Indian WhatsApp number (starts with 6-9)", true)
        }
        val waCfg = whatsAppAuthConfig.value
        val verifiedForThisPhone = whatsappVerified || _whatsAppOtpState.value.verifiedPhone == normalizedPhone
        if (waCfg.enabled && waCfg.requireOnRegistration && whatsAppAuthService.isReadyToSend(waCfg) && !verifiedForThisPhone) {
            return showMessage("Please verify your WhatsApp number via Fast2SMS OTP before registering.", true)
        }
        if (password.length < 6) return showMessage("Password must be at least 6 characters", true)
        if (password != confirmPassword) return showMessage("Passwords do not match", true)
        if (!FormatUtils.isValidIndianPin(pinCode)) return showMessage("Enter a valid 6-digit Indian PIN code", true)
        if (!acceptedLegal) return showMessage("Please read & accept Terms, Privacy Policy & Refund Rules", true)
        if (role == "VENDOR") {
            if (shopCategories.isEmpty()) return showMessage("Select at least one store category", true)
            if (VendorDietaryType.entries.none { it.name == vendorDietaryType }) {
                return showMessage("Please select Pure Veg, Veg, Non-Veg, or Both for your store", true)
            }
        }

        val resolvedCats = shopCategories.map { it.trim().uppercase() }.filter { it.isNotBlank() }.distinct()
            .ifEmpty { listOf("FOOD") }
        val resolvedDietary = if (role == "VENDOR") vendorDietaryType else "BOTH"
        val resolvedServicePins = com.example.model.VendorDeliveryPinUtils.mergeDeliveryPins(pinCode, servicePinCodes)

        viewModelScope.launch {
            _authBusy.value = true
            try {
                val res = repository.registerAccount(
                    username = username,
                    fullName = fullName,
                    phone = phone,
                    email = email,
                    password = password,
                    role = role,
                    pinCode = pinCode,
                    address = address,
                    lat = _currentLat.value,
                    lng = _currentLng.value,
                    referredByCode = referredByCode,
                    shopName = shopName,
                    shopCategory = resolvedCats.first(),
                    shopCategories = resolvedCats,
                    vendorDietaryType = resolvedDietary,
                    servicePinCodes = resolvedServicePins,
                    vehicleType = vehicleType,
                    vehicleNumber = vehicleNumber,
                    preferredLanguage = preferredLanguage,
                    whatsappVerified = verifiedForThisPhone
                )
                res.onSuccess { created ->
                    resetWhatsAppOtpState()
                    activateUserSession(created)
                    val note = if (created.approved) "Welcome to Aaharee, ${created.fullName}!"
                    else "Registered! Pending Admin approval before going live."
                    showMessage(note)
                }.onFailure { err ->
                    showMessage(err.localizedMessage ?: "Registration failed", true)
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun loginWithUsernamePassword(username: String, password: String, role: String = "CUSTOMER") {
        viewModelScope.launch {
            _authBusy.value = true
            try {
                repository.loginAccountByCredentials(
                    identifier = username,
                    password = password,
                    selectedRole = role,
                    pinCode = _selectedPinCode.value,
                    locality = _selectedLocality.value,
                    lat = _currentLat.value,
                    lng = _currentLng.value
                ).onSuccess { match ->
                    activateUserSession(match)
                    showMessage("Signed in as ${match.fullName} (${match.role})")
                }.onFailure { err ->
                    showMessage(err.localizedMessage ?: "Login failed", true)
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun loginDeveloperTestUser(role: String = "CUSTOMER") {
        viewModelScope.launch {
            _authBusy.value = true
            try {
                repository.ensureDeveloperBypassAccount(
                    role = role,
                    pinCode = _selectedPinCode.value,
                    locality = _selectedLocality.value,
                    lat = _currentLat.value,
                    lng = _currentLng.value
                ).onSuccess { devAcc ->
                    activateUserSession(devAcc)
                    showMessage("Developer Test Login active (${devAcc.fullName} • ${devAcc.role})")
                }.onFailure { err ->
                    showMessage(err.localizedMessage ?: "Developer test login failed", true)
                }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun sendWhatsAppLoginOtp(rawPhone: String, role: String = "CUSTOMER") {
        val normalized = FormatUtils.normalizeIndianWhatsApp(rawPhone)
        if (normalized.isEmpty()) {
            _whatsAppOtpState.update {
                it.copy(errorMessage = "Enter a valid 10-digit Indian WhatsApp number (starts with 6–9).", statusMessage = null)
            }
            return
        }
        viewModelScope.launch {
            _whatsAppOtpState.update {
                it.copy(
                    purpose = WhatsAppOtpPurpose.LOGIN,
                    normalizedPhone = normalized,
                    role = role,
                    sending = true,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            try {
                // Verify account exists for this role & is not blocked before spending a Fast2SMS OTP credit
                repository.findAccountForWhatsAppLogin(normalized, role).onFailure { err ->
                    val msg = err.localizedMessage ?: "No matching account found."
                    _whatsAppOtpState.update { it.copy(sending = false, errorMessage = msg) }
                    showMessage(msg, true)
                    return@launch
                }

                val cfg = whatsAppAuthConfig.value
                whatsAppAuthService.sendOtp(normalized, WhatsAppOtpPurpose.LOGIN, cfg)
                    .onSuccess { sent ->
                        _whatsAppOtpState.value = WhatsAppOtpUiState(
                            purpose = WhatsAppOtpPurpose.LOGIN,
                            normalizedPhone = sent.normalizedPhone,
                            maskedPhone = sent.maskedPhone,
                            role = role,
                            otpSent = true,
                            sending = false,
                            cooldownUntilMillis = System.currentTimeMillis() + sent.cooldownSeconds * 1000L,
                            expiryMinutes = sent.expiryMinutes,
                            deliveryLabel = sent.deliveryChannelLabel,
                            statusMessage = "OTP sent on WhatsApp to ${sent.maskedPhone} (valid ${sent.expiryMinutes} min)"
                        )
                        showMessage("WhatsApp OTP sent to ${sent.maskedPhone}")
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "Failed to send WhatsApp OTP"
                        _whatsAppOtpState.update { it.copy(sending = false, errorMessage = msg) }
                        showMessage(msg, true)
                    }
            } finally {
                _whatsAppOtpState.update { it.copy(sending = false) }
            }
        }
    }

    fun verifyWhatsAppLoginOtp(rawPhone: String, role: String = "CUSTOMER", otpCode: String) {
        val normalized = FormatUtils.normalizeIndianWhatsApp(rawPhone)
        if (normalized.isEmpty()) {
            _whatsAppOtpState.update { it.copy(errorMessage = "Enter a valid 10-digit Indian WhatsApp number.") }
            return
        }
        viewModelScope.launch {
            _whatsAppOtpState.update { it.copy(verifying = true, errorMessage = null) }
            _authBusy.value = true
            try {
                val cfg = whatsAppAuthConfig.value
                whatsAppAuthService.verifyOtp(normalized, otpCode, WhatsAppOtpPurpose.LOGIN, cfg)
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "Invalid or expired OTP"
                        _whatsAppOtpState.update { it.copy(verifying = false, errorMessage = msg) }
                        showMessage(msg, true)
                        return@launch
                    }
                repository.loginAccountViaVerifiedWhatsApp(normalized, role)
                    .onSuccess { account ->
                        resetWhatsAppOtpState()
                        activateUserSession(account)
                        showMessage("WhatsApp verified! Signed in as ${account.fullName} (${account.role})")
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "WhatsApp login failed"
                        _whatsAppOtpState.update { it.copy(verifying = false, errorMessage = msg) }
                        showMessage(msg, true)
                    }
            } finally {
                _whatsAppOtpState.update { it.copy(verifying = false) }
                _authBusy.value = false
            }
        }
    }

    fun sendWhatsAppRegistrationOtp(rawPhone: String) {
        val normalized = FormatUtils.normalizeIndianWhatsApp(rawPhone)
        if (normalized.isEmpty()) {
            _whatsAppOtpState.update {
                it.copy(errorMessage = "Enter a valid 10-digit Indian WhatsApp number first.", statusMessage = null)
            }
            return
        }
        viewModelScope.launch {
            _whatsAppOtpState.update {
                it.copy(
                    purpose = WhatsAppOtpPurpose.REGISTER,
                    normalizedPhone = normalized,
                    sending = true,
                    errorMessage = null,
                    statusMessage = null
                )
            }
            try {
                val cfg = whatsAppAuthConfig.value
                whatsAppAuthService.sendOtp(normalized, WhatsAppOtpPurpose.REGISTER, cfg)
                    .onSuccess { sent ->
                        _whatsAppOtpState.value = WhatsAppOtpUiState(
                            purpose = WhatsAppOtpPurpose.REGISTER,
                            normalizedPhone = sent.normalizedPhone,
                            maskedPhone = sent.maskedPhone,
                            otpSent = true,
                            sending = false,
                            cooldownUntilMillis = System.currentTimeMillis() + sent.cooldownSeconds * 1000L,
                            expiryMinutes = sent.expiryMinutes,
                            deliveryLabel = sent.deliveryChannelLabel,
                            statusMessage = "OTP sent on WhatsApp to ${sent.maskedPhone}"
                        )
                        showMessage("Verification OTP sent to WhatsApp ${sent.maskedPhone}")
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "Could not send verification OTP"
                        _whatsAppOtpState.update { it.copy(sending = false, errorMessage = msg) }
                        showMessage(msg, true)
                    }
            } finally {
                _whatsAppOtpState.update { it.copy(sending = false) }
            }
        }
    }

    fun verifyWhatsAppRegistrationOtp(rawPhone: String, otpCode: String) {
        val normalized = FormatUtils.normalizeIndianWhatsApp(rawPhone)
        if (normalized.isEmpty()) {
            _whatsAppOtpState.update { it.copy(errorMessage = "Enter a valid 10-digit Indian WhatsApp number.") }
            return
        }
        viewModelScope.launch {
            _whatsAppOtpState.update { it.copy(verifying = true, errorMessage = null) }
            try {
                val cfg = whatsAppAuthConfig.value
                whatsAppAuthService.verifyOtp(normalized, otpCode, WhatsAppOtpPurpose.REGISTER, cfg)
                    .onSuccess {
                        _whatsAppOtpState.value = WhatsAppOtpUiState(
                            purpose = WhatsAppOtpPurpose.REGISTER,
                            normalizedPhone = normalized,
                            maskedPhone = Fast2SmsWhatsAppAuthService.maskIndianPhone(normalized),
                            otpSent = false,
                            verifiedPhone = normalized,
                            statusMessage = "WhatsApp +91 $normalized verified!"
                        )
                        showMessage("WhatsApp number verified via Fast2SMS!")
                    }
                    .onFailure { err ->
                        val msg = err.localizedMessage ?: "OTP verification failed"
                        _whatsAppOtpState.update { it.copy(verifying = false, errorMessage = msg) }
                        showMessage(msg, true)
                    }
            } finally {
                _whatsAppOtpState.update { it.copy(verifying = false) }
            }
        }
    }

    fun sendWhatsAppPasswordResetOtp(
        identifier: String,
        onOtpSent: (account: Account, maskedPhone: String, cooldownSec: Int) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _authBusy.value = true
            try {
                val account = repository.findAccountForWhatsAppPasswordReset(identifier).getOrElse { err ->
                    onError(err.localizedMessage ?: "Account not found")
                    return@launch
                }
                val waNum = FormatUtils.normalizeIndianWhatsApp(account.whatsappNumber ?: account.phone)
                val cfg = whatsAppAuthConfig.value
                whatsAppAuthService.sendOtp(waNum, WhatsAppOtpPurpose.PASSWORD_RESET, cfg)
                    .onSuccess { sent ->
                        onOtpSent(account, sent.maskedPhone, sent.cooldownSeconds)
                    }
                    .onFailure { err ->
                        onError(err.localizedMessage ?: "Could not send WhatsApp OTP")
                    }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun verifyWhatsAppPasswordResetOtp(
        account: Account,
        otpCode: String,
        onVerified: (Account) -> Unit,
        onError: (String) -> Unit
    ) {
        val waNum = FormatUtils.normalizeIndianWhatsApp(account.whatsappNumber ?: account.phone)
        if (waNum.isEmpty()) {
            onError("No valid WhatsApp number found for this account.")
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            try {
                val cfg = whatsAppAuthConfig.value
                whatsAppAuthService.verifyOtp(waNum, otpCode, WhatsAppOtpPurpose.PASSWORD_RESET, cfg)
                    .onSuccess { onVerified(account) }
                    .onFailure { err -> onError(err.localizedMessage ?: "Invalid or expired OTP") }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun verifyAccountForPasswordReset(
        identifier: String,
        pinCode: String,
        onVerified: (Account) -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _authBusy.value = true
            try {
                repository.verifyAccountForPasswordReset(identifier, pinCode)
                    .onSuccess { onVerified(it) }
                    .onFailure { onError(it.localizedMessage ?: "Could not verify account") }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun resetAccountPassword(
        accountId: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (newPassword.length < 6) {
            onError("New password must be at least 6 characters")
            return
        }
        if (newPassword != confirmPassword) {
            onError("Passwords do not match")
            return
        }
        viewModelScope.launch {
            _authBusy.value = true
            try {
                repository.resetAccountPassword(accountId, newPassword)
                    .onSuccess {
                        showMessage("Password updated successfully! You can now log in.")
                        onSuccess()
                    }
                    .onFailure { onError(it.localizedMessage ?: "Failed to reset password") }
            } finally {
                _authBusy.value = false
            }
        }
    }

    fun quickEnterAccount(account: Account) {
        if (account.blocked) {
            showMessage("This account is blocked by Admin.", true)
            return
        }
        activateUserSession(account)
    }

    fun loginAdminWithGoogle(onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            repository.verifyGoogleAdminSession()
                .onSuccess { email ->
                    sessionStore?.clear()
                    _cachedActiveAccount.value = null
                    demoAdminStore.clearEditedScopes()
                    repository.setActiveSessionUid(firebaseAuthUid)
                    _sessionUid.value = firebaseAuthUid
                    _isDemoAdminMode.value = false
                    _isAdminSession.value = true
                    _activeAccountId.value = null
                    _showAuthPortal.value = false
                    showMessage("Live Cloud Admin unlocked ($email) — all updates sync live to every device")
                    onSuccess()
                }
                .onFailure { err ->
                    _isDemoAdminMode.value = false
                    showMessage(err.localizedMessage ?: "Admin Google verification failed", true)
                }
        }
    }

    private fun unlockPlayReviewAdminSession(onSuccess: () -> Unit) {
        sessionStore?.clear()
        _cachedActiveAccount.value = null
        _activeAccountId.value = null
        _showAuthPortal.value = false
        val liveRelease = liveCloudReleaseConfig.value
        if (!demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_APP_RELEASE) &&
            (liveRelease.updatedAt != null || liveRelease.catalogRevision > 1L || liveRelease.latestVersionCode > 1)
        ) {
            demoAdminStore.appReleaseConfig.value = liveRelease
        }
        _isDemoAdminMode.value = true
        _isAdminSession.value = true
        syncLiveCloudDataIntoPlayReview(silent = true, resetLocalOverrides = false)
        showMessage("Play Review Admin unlocked — updates reflect live in the app immediately!")
        onSuccess()
    }

    fun loginAdmin(username: String, password: String, onSuccess: () -> Unit = {}) {
        if (PasswordHasher.verifyDemoAdminCredentials(username, password)) {
            if (firebaseAuthUid.isNotBlank()) {
                viewModelScope.launch {
                    val cloudCheck = repository.verifyGoogleAdminSession()
                    cloudCheck.onSuccess { email ->
                        sessionStore?.clear()
                        _cachedActiveAccount.value = null
                        demoAdminStore.clearEditedScopes()
                        repository.setActiveSessionUid(firebaseAuthUid)
                        _sessionUid.value = firebaseAuthUid
                        _isDemoAdminMode.value = false
                        _isAdminSession.value = true
                        _activeAccountId.value = null
                        _showAuthPortal.value = false
                        showMessage("Live Cloud Admin unlocked ($email) — updates sync live to all devices!")
                        onSuccess()
                    }.onFailure {
                        unlockPlayReviewAdminSession(onSuccess)
                    }
                }
            } else {
                unlockPlayReviewAdminSession(onSuccess)
            }
            return
        }
        if (PasswordHasher.isDeveloperBypassUserId(username)) {
            _isDemoAdminMode.value = false
            showMessage("Invalid Developer / Play Review Admin password", true)
            return
        }
        viewModelScope.launch {
            repository.verifyAdminLogin(username, password)
                .onSuccess { valid ->
                    if (valid) {
                        sessionStore?.clear()
                        _cachedActiveAccount.value = null
                        demoAdminStore.clearEditedScopes()
                        repository.setActiveSessionUid(firebaseAuthUid)
                        _sessionUid.value = firebaseAuthUid
                        _isDemoAdminMode.value = false
                        _isAdminSession.value = true
                        _activeAccountId.value = null
                        _showAuthPortal.value = false
                        showMessage("Live Admin Console unlocked")
                        onSuccess()
                    } else {
                        showMessage("Invalid Admin username or password", true)
                    }
                }
                .onFailure { err ->
                    _isDemoAdminMode.value = false
                    showMessage(err.localizedMessage ?: "Admin login failed", true)
                }
        }
    }

    fun resetAdminPassword(
        newPassword: String,
        confirmPassword: String,
        targetUsername: String,
        onSuccess: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (_adminResetBusy.value) return
        val cleanPass = newPassword.trim()
        val cleanConfirm = confirmPassword.trim()
        if (cleanPass.length < 8) {
            onError("Password must be at least 8 characters")
            return
        }
        if (!cleanPass.any { it.isLetter() } || !cleanPass.any { it.isDigit() }) {
            onError("Include at least one letter and one number")
            return
        }
        if (cleanPass != cleanConfirm) {
            onError("Passwords do not match")
            return
        }
        viewModelScope.launch {
            _adminResetBusy.value = true
            try {
                repository.resetAdminPasswordWithGoogleAuth(
                    newPassword = cleanPass,
                    targetUsername = targetUsername
                ).onSuccess { resolvedUsername ->
                    showMessage("Admin password reset successfully for $resolvedUsername. You can now log in.")
                    onSuccess(resolvedUsername)
                }.onFailure { err ->
                    val msg = err.localizedMessage ?: "Failed to reset Admin password"
                    showMessage(msg, true)
                    onError(msg)
                }
            } finally {
                _adminResetBusy.value = false
            }
        }
    }

    fun logoutRoleSession() {
        recordNotificationSessionCheckpoint()
        liveNotificationJob?.cancel()
        liveNotificationJob = null
        resetRuntimeNotificationCaches()
        activeNotifUid = ""
        sessionStore?.clear()
        _cachedActiveAccount.value = null
        _activeAccountId.value = null
        _isDemoAdminMode.value = false
        _isAdminSession.value = false
        _sessionUid.value = firebaseAuthUid
        repository.setActiveSessionUid(firebaseAuthUid)
        _showAuthPortal.value = false
        _vegModeOn.value = false
        _cart.value = emptyList()
        _activeGatewaySession.value = null
    }

    // Cart & Checkout
    fun addToCart(product: Product) {
        _activeGatewaySession.value = null
        _cart.update { list ->
            val currentVendor = list.firstOrNull()?.product?.vendorId
            val base = if (currentVendor != null && currentVendor != product.vendorId) emptyList() else list
            val existing = base.firstOrNull { it.product.id == product.id }
            if (existing != null) {
                base.map { if (it.product.id == product.id) it.copy(quantity = it.quantity + 1) else it }
            } else {
                base + CartItem(product, 1)
            }
        }
        showMessage("${product.name} added to cart")
    }

    fun prepareBuyNow(product: Product) {
        _activeGatewaySession.value = null
        var switchedVendor = false
        _cart.update { list ->
            val currentVendor = list.firstOrNull()?.product?.vendorId
            val base = if (currentVendor != null && currentVendor != product.vendorId) {
                switchedVendor = true
                emptyList()
            } else {
                list
            }
            val existing = base.firstOrNull { it.product.id == product.id }
            if (existing != null) {
                base
            } else {
                base + CartItem(product, 1)
            }
        }
        if (switchedVendor) {
            showMessage("Cart updated for ${product.vendorName}. Review and place your order.")
        }
    }

    fun updateCartQuantity(productId: String, delta: Int) {
        _activeGatewaySession.value = null
        _cart.update { list ->
            list.mapNotNull { item ->
                if (item.product.id != productId) item
                else {
                    val next = item.quantity + delta
                    if (next <= 0) null else item.copy(quantity = next)
                }
            }
        }
    }

    fun setTipAmount(amount: Double) {
        _tipAmount.value = amount.coerceAtLeast(0.0)
    }

    fun placeOrder(
        deliveryAddress: String,
        paymentMethod: String = "ONLINE",
        applyWalletDiscount: Boolean,
        upiTransactionRef: String? = null,
        appliedCoupon: CouponOffer? = null,
        onSuccess: () -> Unit
    ) {
        if (_placingOrder.value || _gatewayCheckoutBusy.value) return
        val acc = activeAccount.value ?: return showMessage("Please login first", true)
        val items = _cart.value
        if (items.isEmpty()) return showMessage("Your cart is empty", true)
        val vendorId = items.first().product.vendorId
        val vendor = approvedVendors.value.firstOrNull { it.id == vendorId }
            ?: return showMessage("Vendor unavailable", true)
        if (!vendor.isEffectivelyOpen()) {
            return showMessage("${vendor.shopName} is currently ${vendor.storeAvailabilityLabel()}", true)
        }
        if (deliveryAddress.trim().length < 3) return showMessage("Enter a valid delivery address", true)
        val effectivePin = _selectedPinCode.value.trim().ifBlank { acc.pinCode.trim() }
        if (!FormatUtils.isValidIndianPin(effectivePin)) {
            return showMessage("Please set your delivery location & 6-digit PIN code first", true)
        }
        if (paymentMethod.equals("ONLINE", ignoreCase = true) ||
            paymentMethod.equals("UPI", ignoreCase = true) ||
            paymentMethod.equals("GOOGLE_PAY", ignoreCase = true)
        ) {
            return showMessage(
                "Card/NetBanking/Wallet/ UPI requires an active payment gateway (Razorpay or Paytm) configured in Admin -> Payment Gateways.",
                true
            )
        }

        val subtotal = items.sumOf { it.product.price * it.quantity }
        val tip = _tipAmount.value
        val walletDiscount = if (applyWalletDiscount) minOf(acc.walletBalance, subtotal * 0.25) else 0.0
        val effLat = if (_currentLat.value != 0.0 || _currentLng.value != 0.0) _currentLat.value else (acc.latitude ?: 0.0)
        val effLng = if (_currentLat.value != 0.0 || _currentLng.value != 0.0) _currentLng.value else (acc.longitude ?: 0.0)
        val distanceKm = if (effLat == 0.0 && effLng == 0.0) 0.0
        else GeoUtils.haversineKm(vendor.latitude, vendor.longitude, effLat, effLng)
        val delivery = deliverySettings.value
        val placementGuard = CancellationAbuseEngine.canPlaceOrder(
            account = acc,
            paymentMethod = paymentMethod,
            globalCodEnabled = delivery.codEnabled
        )
        if (!placementGuard.allowed) {
            return showMessage(placementGuard.message, true)
        }
        val engine = commissionEngineSettings.value
        val payoutCfg = partnerPayoutSettings.value
        val isPeakNow = PartnerPayoutCalculator.isPeakMealHour(
            java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        )
        val primaryCategory = items.first().product.category.ifBlank { vendor.category }

        val preliminaryDeliveryFee = if (delivery.freeDeliveryAmount > 0.0 && subtotal >= delivery.freeDeliveryAmount) {
            0.0
        } else {
            kotlin.math.round((delivery.baseDeliveryCharge + (kotlin.math.round(distanceKm.coerceAtLeast(0.0) * 10.0) / 10.0) * delivery.perKmCharge).coerceAtLeast(0.0) * 100.0) / 100.0
        }

        val resolvedCoupon = appliedCoupon ?: _appliedCouponCode.value.takeIf { it.isNotBlank() }?.let { code ->
            activeCoupons.value.firstOrNull { it.code.equals(code, ignoreCase = true) }
        }
        val couponEval: CouponEvaluation? = resolvedCoupon?.let { c ->
            CouponCalculator.evaluate(
                coupon = c,
                subtotal = subtotal,
                deliveryFee = preliminaryDeliveryFee,
                pinCode = effectivePin,
                locality = _selectedLocality.value,
                primaryCategory = primaryCategory,
                fullAddress = _selectedFullAddress.value
            )
        }
        if (resolvedCoupon != null && couponEval != null && !couponEval.applicable) {
            return showMessage(couponEval.reason, true)
        }
        val couponDiscount = if (couponEval != null && couponEval.applicable) couponEval.discountAmount else 0.0
        val totalDiscount = walletDiscount + couponDiscount

        val breakdown = OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = primaryCategory,
            subtotal = subtotal,
            distanceKmRaw = distanceKm,
            tipAmount = tip,
            discountAmount = totalDiscount,
            delivery = delivery,
            engine = engine,
            partnerPayoutConfig = payoutCfg,
            vendorCommissionConfig = vendorCommissionConfig.value,
            isPeakHour = isPeakNow,
            pendingCancellationFeeDue = acc.pendingCancellationFee.coerceAtLeast(0.0),
            deliveryPinCode = effectivePin
        )

        if (!breakdown.withinRadius) {
            return showMessage(
                "Store is ${breakdown.distanceKm} km away (outside ${delivery.deliveryRadiusKm} km delivery radius)",
                true
            )
        }
        if (!breakdown.meetsMinOrder) {
            val modeLabel = if (delivery.enableShopWiseMinOrder) "${vendor.shopName} minimum order" else "Global minimum order"
            return showMessage(
                "$modeLabel is ${FormatUtils.inr(breakdown.effectiveMinOrder)}. Add ${FormatUtils.inr((breakdown.effectiveMinOrder - subtotal).coerceAtLeast(0.0))} more.",
                true
            )
        }

        val orderItemsMap = items.map {
            mapOf(
                "productId" to it.product.id,
                "name" to it.product.name,
                "qty" to it.quantity,
                "price" to it.product.price
            )
        }

        viewModelScope.launch {
            _placingOrder.value = true
            try {
                repository.placeOrder(
                    customerAccount = acc,
                    vendor = vendor,
                    deliveryAddress = deliveryAddress.trim(),
                    pinCode = effectivePin,
                    customerLat = effLat,
                    customerLng = effLng,
                    items = orderItemsMap,
                    paymentMethod = paymentMethod,
                    upiTransactionRef = upiTransactionRef,
                    surgeMultiplier = engine.defaultSurgeMultiplier,
                    breakdown = breakdown,
                    appliedCouponCode = if (couponEval?.applicable == true) resolvedCoupon.code else null,
                    appliedCouponId = if (couponEval?.applicable == true) resolvedCoupon.id else null,
                    couponDiscountAmount = couponDiscount,
                    walletDiscountAmount = walletDiscount
                ).onSuccess {
                    _cart.value = emptyList()
                    _appliedCouponCode.value = ""
                    _activeGatewaySession.value = null
                    showMessage("Order placed! Share your 4-digit OTP shown in Track Orders at delivery.")
                    onSuccess()
                }.onFailure { err ->
                    showMessage(err.localizedMessage ?: "Failed to place order", true)
                }
            } finally {
                _placingOrder.value = false
            }
        }
    }

    /**
     * Multi-gateway (Razorpay / Paytm) checkout flow:
     * 1. Validates cart & confirms gateway is enabled by Admin.
     * 2. Creates (or reuses on retry/gateway-switch) a PAYMENT_PENDING order in Firestore.
     * 3. Calls backend `/payments/create-order` so server computes authoritative amount & creates gateway order/token.
     * 4. Opens Razorpay / Paytm WebView SDK checkout without clearing cart until server verifies payment signature.
     */
    fun startMultiGatewayCheckout(
        deliveryAddress: String,
        gateway: PaymentGatewayProvider,
        preferredMethod: GatewayPaymentMethod,
        applyWalletDiscount: Boolean,
        appliedCoupon: CouponOffer? = null
    ) {
        if (_gatewayCheckoutBusy.value || _placingOrder.value) return
        val acc = activeAccount.value ?: return showMessage("Please login first", true)
        val placementGuard = CancellationAbuseEngine.canPlaceOrder(
            account = acc,
            paymentMethod = gateway.code,
            globalCodEnabled = deliverySettings.value.codEnabled
        )
        if (!placementGuard.allowed) {
            return showMessage(placementGuard.message, true)
        }
        val items = _cart.value
        if (items.isEmpty()) return showMessage("Your cart is empty", true)
        val vendorId = items.first().product.vendorId
        val vendor = approvedVendors.value.firstOrNull { it.id == vendorId }
            ?: return showMessage("Vendor unavailable", true)
        if (!vendor.isEffectivelyOpen()) {
            return showMessage("${vendor.shopName} is currently ${vendor.storeAvailabilityLabel()}", true)
        }
        if (deliveryAddress.trim().length < 3) return showMessage("Enter a valid delivery address", true)
        val effectivePin = _selectedPinCode.value.trim().ifBlank { acc.pinCode.trim() }
        if (!FormatUtils.isValidIndianPin(effectivePin)) {
            return showMessage("Please set your delivery location & 6-digit PIN code first", true)
        }

        val gwCfg = paymentGatewayConfig.value
        if (gateway !in gwCfg.checkoutSelectableGateways()) {
            return showMessage("${gateway.displayName} is currently disabled by Admin. Please select another payment option.", true)
        }
        if (!gwCfg.isGatewayConfigured(gateway)) {
            return showMessage("${gateway.displayName} credentials are incomplete. Ask Admin to configure ${gateway.displayName} keys in Payment Gateways.", true)
        }
        if (!gwCfg.hasValidBackendUrl()) {
            return showMessage("Payment server HTTPS URL is not configured yet. Ask Admin to configure the Payment Backend URL in Admin -> Payment Gateways.", true)
        }

        val subtotal = items.sumOf { it.product.price * it.quantity }
        val tip = _tipAmount.value
        val walletDiscount = if (applyWalletDiscount) minOf(acc.walletBalance, subtotal * 0.25) else 0.0
        val effLat = if (_currentLat.value != 0.0 || _currentLng.value != 0.0) _currentLat.value else (acc.latitude ?: 0.0)
        val effLng = if (_currentLat.value != 0.0 || _currentLng.value != 0.0) _currentLng.value else (acc.longitude ?: 0.0)
        val distanceKm = if (effLat == 0.0 && effLng == 0.0) 0.0
        else GeoUtils.haversineKm(vendor.latitude, vendor.longitude, effLat, effLng)
        val delivery = deliverySettings.value
        val engine = commissionEngineSettings.value
        val payoutCfg = partnerPayoutSettings.value
        val isPeakNow = PartnerPayoutCalculator.isPeakMealHour(
            java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        )
        val primaryCategory = items.first().product.category.ifBlank { vendor.category }
        val preliminaryDeliveryFee = if (delivery.freeDeliveryAmount > 0.0 && subtotal >= delivery.freeDeliveryAmount) {
            0.0
        } else {
            kotlin.math.round((delivery.baseDeliveryCharge + (kotlin.math.round(distanceKm.coerceAtLeast(0.0) * 10.0) / 10.0) * delivery.perKmCharge).coerceAtLeast(0.0) * 100.0) / 100.0
        }
        val resolvedCoupon = appliedCoupon ?: _appliedCouponCode.value.takeIf { it.isNotBlank() }?.let { code ->
            activeCoupons.value.firstOrNull { it.code.equals(code, ignoreCase = true) }
        }
        val couponEval: CouponEvaluation? = resolvedCoupon?.let { c ->
            CouponCalculator.evaluate(
                coupon = c,
                subtotal = subtotal,
                deliveryFee = preliminaryDeliveryFee,
                pinCode = effectivePin,
                locality = _selectedLocality.value,
                primaryCategory = primaryCategory,
                fullAddress = _selectedFullAddress.value
            )
        }
        if (resolvedCoupon != null && couponEval != null && !couponEval.applicable) {
            return showMessage(couponEval.reason, true)
        }
        val couponDiscount = if (couponEval != null && couponEval.applicable) couponEval.discountAmount else 0.0
        val breakdown = OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = primaryCategory,
            subtotal = subtotal,
            distanceKmRaw = distanceKm,
            tipAmount = tip,
            discountAmount = walletDiscount + couponDiscount,
            delivery = delivery,
            engine = engine,
            partnerPayoutConfig = payoutCfg,
            vendorCommissionConfig = vendorCommissionConfig.value,
            isPeakHour = isPeakNow,
            pendingCancellationFeeDue = acc.pendingCancellationFee.coerceAtLeast(0.0),
            deliveryPinCode = effectivePin
        )
        if (!breakdown.withinRadius) {
            return showMessage("Store is ${breakdown.distanceKm} km away (outside ${delivery.deliveryRadiusKm} km delivery radius)", true)
        }
        if (!breakdown.meetsMinOrder) {
            val modeLabel = if (delivery.enableShopWiseMinOrder) "${vendor.shopName} minimum order" else "Global minimum order"
            return showMessage("$modeLabel is ${FormatUtils.inr(breakdown.effectiveMinOrder)}.", true)
        }

        val orderItemsMap = items.map {
            mapOf(
                "productId" to it.product.id,
                "name" to it.product.name,
                "qty" to it.quantity,
                "price" to it.product.price
            )
        }
        val mode = gwCfg.modeFor(gateway)
        val existingPending = _activeGatewaySession.value

        _gatewayCheckoutBusy.value = true
        viewModelScope.launch {
            try {
                // Step 1: Reuse existing pending order when retrying/switching gateway, or create new PAYMENT_PENDING order
                val (orderId, initialLogId, isRetry) = if (existingPending != null && existingPending.orderId.isNotBlank()) {
                    Triple(existingPending.orderId, existingPending.paymentLogId, true)
                } else {
                    val created = repository.createPendingGatewayOrder(
                        customerAccount = acc,
                        vendor = vendor,
                        deliveryAddress = deliveryAddress,
                        pinCode = _selectedPinCode.value,
                        customerLat = _currentLat.value,
                        customerLng = _currentLng.value,
                        items = orderItemsMap,
                        gateway = gateway,
                        mode = mode,
                        subMethod = preferredMethod,
                        surgeMultiplier = engine.defaultSurgeMultiplier,
                        breakdown = breakdown,
                        appliedCouponCode = if (couponEval?.applicable == true) resolvedCoupon.code else null,
                        appliedCouponId = if (couponEval?.applicable == true) resolvedCoupon.id else null,
                        couponDiscountAmount = couponDiscount,
                        walletDiscountAmount = walletDiscount
                    ).getOrElse { err ->
                        showMessage(err.localizedMessage ?: "Could not initialize order", true)
                        return@launch
                    }
                    Triple(created.first, created.second, false)
                }

                // Step 2: Create gateway order server-side (prevents client-side amount tampering)
                val idToken = repository.getCurrentFirebaseIdToken()
                val initResp = paymentGatewayClient.createGatewayOrder(
                    backendBaseUrl = gwCfg.paymentBackendBaseUrl,
                    orderId = orderId,
                    gateway = gateway,
                    mode = mode,
                    preferredMethod = preferredMethod,
                    customerAccountId = acc.id,
                    customerName = acc.fullName,
                    customerPhone = acc.phone,
                    customerEmail = acc.email.orEmpty(),
                    vendorId = vendor.id,
                    items = orderItemsMap,
                    tipAmount = tip,
                    couponCode = if (couponEval?.applicable == true) resolvedCoupon.code else null,
                    applyWalletDiscount = applyWalletDiscount,
                    authBearerToken = idToken
                ).getOrElse { err ->
                    val errMsg = err.localizedMessage ?: "Failed to initialize ${gateway.displayName} checkout."
                    repository.markGatewayPaymentFailedOrCancelled(
                        orderId = orderId,
                        paymentLogId = initialLogId,
                        gateway = gateway,
                        mode = mode,
                        subMethod = preferredMethod,
                        reason = errMsg,
                        cancelled = false
                    )
                    _activeGatewaySession.value = ActiveGatewayCheckoutSession(
                        orderId = orderId,
                        paymentLogId = initialLogId,
                        gateway = gateway,
                        mode = mode,
                        preferredMethod = preferredMethod,
                        customerName = acc.fullName,
                        customerEmail = acc.email.orEmpty(),
                        customerPhone = acc.phone,
                        shopName = vendor.shopName,
                        amountInr = breakdown.totalAmount,
                        deliveryAddress = deliveryAddress,
                        useWalletDiscount = applyWalletDiscount,
                        walletDiscountAmount = walletDiscount,
                        appliedCouponCode = if (couponEval?.applicable == true) resolvedCoupon.code else null,
                        appliedCouponId = if (couponEval?.applicable == true) resolvedCoupon.id else null,
                        isLaunchingCheckout = false,
                        lastFailureMessage = errMsg
                    )
                    showMessage(errMsg, true)
                    return@launch
                }

                // Step 3: Attach gateway order ID & create/update payment log
                val activeLogId = repository.attachGatewaySessionToPendingOrder(
                    orderId = orderId,
                    existingPaymentLogId = initialLogId,
                    customerAccount = acc,
                    vendorId = vendor.id,
                    vendorName = vendor.shopName,
                    amountInr = initResp.amountInr,
                    gateway = gateway,
                    mode = mode,
                    subMethod = preferredMethod,
                    gatewayOrderId = initResp.gatewayOrderId,
                    createNewLog = isRetry
                ).getOrDefault(initialLogId)

                // Step 4: Launch Razorpay / Paytm WebView SDK checkout
                _activeGatewaySession.value = ActiveGatewayCheckoutSession(
                    orderId = orderId,
                    paymentLogId = activeLogId,
                    gateway = gateway,
                    mode = mode,
                    preferredMethod = preferredMethod,
                    initResponse = initResp,
                    customerName = acc.fullName,
                    customerEmail = acc.email.orEmpty(),
                    customerPhone = acc.phone,
                    shopName = vendor.shopName,
                    amountInr = initResp.amountInr,
                    deliveryAddress = deliveryAddress,
                    useWalletDiscount = applyWalletDiscount,
                    walletDiscountAmount = walletDiscount,
                    appliedCouponCode = if (couponEval?.applicable == true) resolvedCoupon.code else null,
                    appliedCouponId = if (couponEval?.applicable == true) resolvedCoupon.id else null,
                    isLaunchingCheckout = true,
                    isVerifying = false,
                    lastFailureMessage = null
                )
            } finally {
                _gatewayCheckoutBusy.value = false
            }
        }
    }

    /**
     * Retries an existing PAYMENT_PENDING order directly from the Track Orders screen
     * (optionally switching to a different active gateway).
     */
    fun resumePendingOrderPayment(
        order: Order,
        gateway: PaymentGatewayProvider,
        preferredMethod: GatewayPaymentMethod
    ) {
        val acc = activeAccount.value ?: return showMessage("Please login first", true)
        val gwCfg = paymentGatewayConfig.value
        if (gateway !in gwCfg.checkoutSelectableGateways()) {
            return showMessage("${gateway.displayName} is currently disabled by Admin.", true)
        }
        if (!gwCfg.hasValidBackendUrl()) {
            return showMessage("Payment backend HTTPS URL is not configured by Admin.", true)
        }
        val mode = gwCfg.modeFor(gateway)
        _gatewayCheckoutBusy.value = true
        viewModelScope.launch {
            try {
                val idToken = repository.getCurrentFirebaseIdToken()
                val initResp = paymentGatewayClient.createGatewayOrder(
                    backendBaseUrl = gwCfg.paymentBackendBaseUrl,
                    orderId = order.id,
                    gateway = gateway,
                    mode = mode,
                    preferredMethod = preferredMethod,
                    customerAccountId = acc.id,
                    customerName = order.customerName,
                    customerPhone = order.customerPhone,
                    customerEmail = acc.email.orEmpty(),
                    vendorId = order.vendorId,
                    items = order.items,
                    tipAmount = order.tipAmount,
                    couponCode = order.appliedCouponCode,
                    applyWalletDiscount = order.walletDiscountAmount > 0.0,
                    authBearerToken = idToken
                ).getOrElse { err ->
                    showMessage(err.localizedMessage ?: "Failed to start retry checkout", true)
                    return@launch
                }

                val newLogId = repository.attachGatewaySessionToPendingOrder(
                    orderId = order.id,
                    existingPaymentLogId = null,
                    customerAccount = acc,
                    vendorId = order.vendorId,
                    vendorName = order.vendorName,
                    amountInr = initResp.amountInr,
                    gateway = gateway,
                    mode = mode,
                    subMethod = preferredMethod,
                    gatewayOrderId = initResp.gatewayOrderId,
                    createNewLog = true
                ).getOrDefault("")

                _activeGatewaySession.value = ActiveGatewayCheckoutSession(
                    orderId = order.id,
                    paymentLogId = newLogId,
                    gateway = gateway,
                    mode = mode,
                    preferredMethod = preferredMethod,
                    initResponse = initResp,
                    customerName = order.customerName,
                    customerEmail = acc.email.orEmpty(),
                    customerPhone = order.customerPhone,
                    shopName = order.vendorName,
                    amountInr = initResp.amountInr,
                    deliveryAddress = order.deliveryAddress,
                    useWalletDiscount = order.walletDiscountAmount > 0.0,
                    walletDiscountAmount = order.walletDiscountAmount,
                    appliedCouponCode = order.appliedCouponCode,
                    appliedCouponId = order.appliedCouponId,
                    isLaunchingCheckout = true,
                    isVerifying = false,
                    lastFailureMessage = null
                )
            } finally {
                _gatewayCheckoutBusy.value = false
            }
        }
    }

    /**
     * Verifies gateway payment signature/status server-side before confirming the food order.
     */
    fun onGatewayCheckoutCallback(
        callback: GatewayPaymentCallbackResult,
        onOrderConfirmed: () -> Unit
    ) {
        val session = _activeGatewaySession.value ?: return
        val acc = activeAccount.value ?: return
        val gwCfg = paymentGatewayConfig.value
        _activeGatewaySession.value = session.copy(isLaunchingCheckout = false, isVerifying = true)

        viewModelScope.launch {
            val idToken = repository.getCurrentFirebaseIdToken()
            val verification = paymentGatewayClient.verifyGatewayPayment(
                backendBaseUrl = gwCfg.paymentBackendBaseUrl,
                callback = callback,
                authBearerToken = idToken
            ).getOrElse { err ->
                val msg = err.localizedMessage ?: "Payment verification failed. Your order remains pending so you can retry."
                repository.markGatewayPaymentFailedOrCancelled(
                    orderId = session.orderId,
                    paymentLogId = session.paymentLogId,
                    gateway = session.gateway,
                    mode = session.mode,
                    subMethod = session.preferredMethod,
                    reason = msg,
                    cancelled = false
                )
                _activeGatewaySession.value = session.copy(
                    isLaunchingCheckout = false,
                    isVerifying = false,
                    lastFailureMessage = msg
                )
                showMessage(msg, true)
                return@launch
            }

            if (!verification.verified) {
                val msg = verification.message.ifBlank { "Signature verification failed. Please retry or switch gateway." }
                repository.markGatewayPaymentFailedOrCancelled(
                    orderId = session.orderId,
                    paymentLogId = session.paymentLogId,
                    gateway = session.gateway,
                    mode = session.mode,
                    subMethod = session.preferredMethod,
                    reason = msg,
                    cancelled = false
                )
                _activeGatewaySession.value = session.copy(
                    isLaunchingCheckout = false,
                    isVerifying = false,
                    lastFailureMessage = msg
                )
                showMessage(msg, true)
                return@launch
            }

            // Server verified signature & capture -> confirm food order and clear cart
            val vendorFromCart = _cart.value.firstOrNull()?.product?.vendorId?.let { vId ->
                approvedVendors.value.firstOrNull { it.id == vId }
            }
            val orderFromStream = customerOrders.value.firstOrNull { it.id == session.orderId }
            val resolvedVendorId = vendorFromCart?.id ?: orderFromStream?.vendorId.orEmpty()
            val resolvedVendorOwnerUid = vendorFromCart?.ownerAuthUid ?: orderFromStream?.vendorOwnerAuthUid.orEmpty()
            val resolvedVendorName = vendorFromCart?.shopName ?: session.shopName
            val resolvedItemCount = _cart.value.size.takeIf { it > 0 } ?: (orderFromStream?.items?.size ?: 1)

            repository.confirmGatewayOrderPayment(
                orderId = session.orderId,
                paymentLogId = session.paymentLogId,
                customerAccount = acc,
                vendorId = resolvedVendorId,
                vendorOwnerAuthUid = resolvedVendorOwnerUid,
                vendorName = resolvedVendorName,
                pinCode = _selectedPinCode.value,
                itemCount = resolvedItemCount,
                gateway = session.gateway,
                mode = session.mode,
                subMethod = session.preferredMethod,
                gatewayOrderId = callback.gatewayOrderId,
                gatewayPaymentId = verification.gatewayPaymentId.ifBlank { callback.gatewayPaymentId },
                totalAmount = session.amountInr,
                tipAmount = _tipAmount.value,
                walletDiscountAmount = session.walletDiscountAmount,
                appliedCouponId = session.appliedCouponId,
                previousCancellationFeeDue = orderFromStream?.previousCancellationFeeDue
                    ?: acc.pendingCancellationFee.coerceAtLeast(0.0)
            ).onSuccess {
                _cart.value = emptyList()
                _appliedCouponCode.value = ""
                _activeGatewaySession.value = null
                showMessage("Payment verified via ${session.gateway.displayName}! Order confirmed.")
                onOrderConfirmed()
            }.onFailure { err ->
                _activeGatewaySession.value = session.copy(
                    isLaunchingCheckout = false,
                    isVerifying = false,
                    lastFailureMessage = err.localizedMessage ?: "Payment captured; syncing order status..."
                )
                showMessage(err.localizedMessage ?: "Failed to finalize order", true)
            }
        }
    }

    /**
     * Handles cancelled or failed gateway checkout: keeps order PAYMENT_PENDING and preserves cart
     * so the customer can retry or switch to another active gateway seamlessly.
     */
    fun onGatewayCheckoutFailedOrCancelled(reason: String, cancelled: Boolean) {
        val session = _activeGatewaySession.value ?: return
        val cleanReason = reason.trim().ifBlank {
            if (cancelled) "Payment cancelled. Your cart is saved — retry or choose another gateway."
            else "Payment failed. Your cart is saved — retry or switch gateway."
        }
        _activeGatewaySession.value = session.copy(
            isLaunchingCheckout = false,
            isVerifying = false,
            lastFailureMessage = cleanReason
        )
        viewModelScope.launch {
            repository.markGatewayPaymentFailedOrCancelled(
                orderId = session.orderId,
                paymentLogId = session.paymentLogId,
                gateway = session.gateway,
                mode = session.mode,
                subMethod = session.preferredMethod,
                reason = cleanReason,
                cancelled = cancelled
            )
        }
        showMessage(cleanReason, true)
    }

    fun dismissPendingGatewaySession() {
        _activeGatewaySession.value = null
    }

    // Orders & Tracking & 3-Way Chat
    fun updateOrderStatus(order: Order, newStatus: String) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateOrderStatus(order.id, newStatus)
            showMessage("Order updated to $newStatus (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.updateOrderStatus(order, newStatus)
                .onSuccess { showMessage("Order updated to $newStatus") }
                .onFailure { showMessage(it.localizedMessage ?: "Update failed", true) }
        }
    }

    fun cancelCustomerOrder(order: Order, reason: String) {
        val acc = activeAccount.value
        if (acc == null || acc.role != "CUSTOMER") {
            updateOrderStatus(order, "CANCELLED")
            return
        }
        val activePolicy = cancellationFeePolicy.value
        viewModelScope.launch {
            repository.cancelOrderWithAbuseProtection(
                order = order,
                customerAccount = acc,
                reason = reason,
                policy = activePolicy
            ).onSuccess { outcome ->
                val d = outcome.decision
                val fee = outcome.feeEstimate
                val feeMsg = if (fee.feeAmount > 0.0) {
                    " Stage cancellation fee ${com.example.util.FormatUtils.inr(fee.feeAmount)} added to next order."
                } else {
                    " Free cancellation (₹0)."
                }
                if (d.abuseTriggered && d.newBlockedUntilMillis != null) {
                    val unlockStr = CancellationAbuseEngine.formatUnlockTime(d.newBlockedUntilMillis)
                    showMessage(
                        "Order cancelled.$feeMsg Repeated cancellations detected — new orders paused until $unlockStr & COD disabled.",
                        true
                    )
                } else {
                    showMessage(
                        "Order cancelled.$feeMsg (${d.cancellationCount24h}/${CancellationAbuseEngine.MAX_CANCELS_24H} cancellations in 24h)."
                    )
                }
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to cancel order", true)
            }
        }
    }

    fun adminSaveCancellationFeePolicy(policy: CancellationFeePolicy) {
        if (!_isAdminSession.value) return
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveCancellationFeePolicy(policy)
            showMessage("Cancellation fee & partner alert policy saved! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.saveCancellationFeePolicy(policy)
                .onSuccess { showMessage("Stage-based cancellation fee & partner alert policy saved!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save cancellation policy", true) }
        }
    }

    fun adminWaiveUserCancellationFee(account: Account) {
        if (!_isAdminSession.value) return
        if (_isDemoAdminMode.value) {
            demoAdminStore.waiveUserCancellationFee(account)
            showMessage("Pending cancellation fee waived for ${account.fullName}! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminWaiveUserCancellationFee(account)
                .onSuccess { showMessage("Pending cancellation fee waived for ${account.fullName}!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to waive cancellation fee", true) }
        }
    }

    fun adminResetUserCancellationWarnings(account: Account) {
        if (!_isAdminSession.value) return
        if (_isDemoAdminMode.value) {
            demoAdminStore.resetUserCancellationWarnings(account)
            showMessage("Warnings reset, fees waived & ${account.fullName} unblocked! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminResetUserCancellationWarnings(account)
                .onSuccess { showMessage("Warnings reset, fees waived & ${account.fullName} unblocked!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to unblock user", true) }
        }
    }

    fun adminReEnableUserCod(account: Account) {
        if (!_isAdminSession.value) return
        if (_isDemoAdminMode.value) {
            demoAdminStore.reEnableUserCod(account)
            showMessage("COD re-enabled for ${account.fullName}! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminReEnableUserCod(account)
                .onSuccess { showMessage("Cash on Delivery re-enabled for ${account.fullName}!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to re-enable COD", true) }
        }
    }

    fun adminPermanentlySuspendUser(account: Account) {
        if (!_isAdminSession.value) return
        if (_isDemoAdminMode.value) {
            demoAdminStore.permanentlySuspendUser(account)
            showMessage("${account.fullName} permanently suspended! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminPermanentlySuspendUser(account)
                .onSuccess { showMessage("${account.fullName} permanently suspended!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to suspend user", true) }
        }
    }

    fun dispatchNearestPartner(order: Order) {
        if (_isDemoAdminMode.value) {
            val rider = demoAdminStore.accounts.value.firstOrNull { it.role == "PARTNER" && it.approved && !it.blocked }
            if (rider != null) {
                demoAdminStore.assignPartnerToOrder(order, rider)
                showMessage("Order offer dispatched to ${rider.fullName}! (Live in App)")
            } else {
                showMessage("No online partners available in Demo Mode")
            }
            return
        }
        val delivery = deliverySettings.value
        val engine = commissionEngineSettings.value
        viewModelScope.launch {
            repository.dispatchNearestPartnerForOrder(
                order = order,
                dispatchRadiusKm = delivery.partnerDispatchRadiusKm,
                offerTimeoutSeconds = delivery.offerTimeoutSeconds,
                codLimitAmount = engine.codLimitAmount
            ).onSuccess { partnerName ->
                if (!partnerName.isNullOrBlank()) {
                    showMessage("Order offer dispatched to nearby partner $partnerName!")
                } else {
                    showMessage("Order open in Nearby Broadcast Queue (no online riders within ${delivery.partnerDispatchRadiusKm} km)")
                }
            }.onFailure {
                showMessage(it.localizedMessage ?: "Partner dispatch failed", true)
            }
        }
    }

    fun vendorAdvanceOrder(order: Order, nextStatus: String, customPrepMinutes: Int? = null) {
        val delivery = deliverySettings.value
        val engine = commissionEngineSettings.value
        val vendor = myVendors.value.firstOrNull { it.id == order.vendorId } ?: myVendors.value.firstOrNull()
        val defaultPrep = com.example.model.VendorScheduleUtils.clampPrepMinutes(
            customPrepMinutes ?: order.prepTimeMinutes ?: vendor?.defaultPrepTimeMinutes ?: 20
        )
        viewModelScope.launch {
            repository.vendorAdvanceOrderStatus(order, nextStatus, defaultPrep)
                .onSuccess {
                    if (nextStatus in setOf("PREPARING", "READY_FOR_PICKUP") && order.partnerAuthUid.isBlank()) {
                        val res = repository.dispatchNearestPartnerForOrder(
                            order = order.copy(status = nextStatus, prepTimeMinutes = defaultPrep),
                            dispatchRadiusKm = delivery.partnerDispatchRadiusKm,
                            offerTimeoutSeconds = delivery.offerTimeoutSeconds,
                            codLimitAmount = engine.codLimitAmount
                        )
                        val riderName = res.getOrNull()
                        if (!riderName.isNullOrBlank()) {
                            showMessage("Order marked ${nextStatus.replace("_", " ")} & alerted $riderName!")
                        } else {
                            showMessage("Order marked ${nextStatus.replace("_", " ")} & queued for nearby riders.")
                        }
                    } else {
                        showMessage(
                            if (nextStatus == "ACCEPTED") "Order accepted • Est. prep $defaultPrep mins"
                            else "Order updated to ${nextStatus.replace("_", " ")}"
                        )
                    }
                }
                .onFailure { showMessage(it.localizedMessage ?: "Order update failed", true) }
        }
    }

    fun vendorUpdateOrderPrepTime(order: Order, prepTimeMinutes: Int) {
        val cleanPrep = com.example.model.VendorScheduleUtils.clampPrepMinutes(prepTimeMinutes)
        viewModelScope.launch {
            repository.vendorUpdateOrderPrepTime(order, cleanPrep)
                .onSuccess { showMessage("Order #${order.id.takeLast(6)} prep time set to $cleanPrep mins") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to update order prep time", true) }
        }
    }

    fun vendorStartPreparingAndDispatch(order: Order) {
        vendorAdvanceOrder(order, "PREPARING")
    }

    fun partnerAcceptOrder(order: Order) {
        val acc = activeAccount.value ?: return
        if (!acc.approved) return showMessage("Partner must be approved by Admin first", true)
        val hasLive = PartnerPickupMatcher.hasValidCoordinates(_currentLat.value, _currentLng.value)
        val effectiveLat = if (hasLive) _currentLat.value else (acc.latitude?.takeIf { PartnerPickupMatcher.hasValidCoordinates(it, acc.longitude ?: 0.0) } ?: order.vendorLat)
        val effectiveLng = if (hasLive) _currentLng.value else (acc.longitude?.takeIf { PartnerPickupMatcher.hasValidCoordinates(acc.latitude ?: 0.0, it) } ?: order.vendorLng)
        viewModelScope.launch {
            repository.partnerAcceptAndTrackOrder(
                order = order,
                partnerAccount = acc,
                partnerLat = effectiveLat,
                partnerLng = effectiveLng,
                engine = commissionEngineSettings.value
            )
                .onSuccess {
                    if (demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_ORDERS)) {
                        demoAdminStore.orders.update { list ->
                            list.map { o ->
                                if (o.id == order.id) {
                                    o.copy(
                                        partnerAuthUid = acc.authUid,
                                        partnerAccountId = acc.id,
                                        partnerName = acc.fullName,
                                        partnerLat = effectiveLat,
                                        partnerLng = effectiveLng,
                                        status = "DRIVER_ASSIGNED"
                                    )
                                } else o
                            }
                        }
                    }
                    showMessage("Order accepted! Proceed to ${order.vendorName} for pickup.")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Could not accept order", true) }
        }
    }

    fun partnerRejectOrTimeout(order: Order, reason: String) {
        val acc = activeAccount.value ?: return
        val delivery = deliverySettings.value
        val engine = commissionEngineSettings.value
        viewModelScope.launch {
            repository.partnerRejectOrTimeoutOrder(
                order = order,
                partnerAuthUid = acc.authUid,
                reason = reason,
                dispatchRadiusKm = delivery.partnerDispatchRadiusKm,
                offerTimeoutSeconds = delivery.offerTimeoutSeconds,
                codLimitAmount = engine.codLimitAmount
            ).onSuccess { nextPartner ->
                val msg = if (!nextPartner.isNullOrBlank()) {
                    "Declined ($reason). Re-queued to $nextPartner."
                } else {
                    "Declined ($reason). Returned to Searching for Orders."
                }
                showMessage(msg)
            }.onFailure {
                showMessage(it.localizedMessage ?: "Could not decline order", true)
            }
        }
    }

    fun partnerAdvanceStep(order: Order, nextStatus: String, enteredOtp: String = "", waitingMinutes: Int = 0) {
        val acc = activeAccount.value ?: return
        viewModelScope.launch {
            repository.partnerAdvanceDeliveryStep(
                order = order,
                partnerAccount = acc,
                nextStatus = nextStatus,
                enteredOtp = enteredOtp,
                waitingMinutes = waitingMinutes,
                fallbackEngine = commissionEngineSettings.value
            ).onSuccess { finalizedPayout ->
                if (demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_ORDERS)) {
                    demoAdminStore.orders.update { list ->
                        list.map { o ->
                            if (o.id == order.id) {
                                o.copy(
                                    status = nextStatus,
                                    otpVerified = if (nextStatus == "DELIVERED") true else o.otpVerified,
                                    codCollected = if (nextStatus == "DELIVERED" && o.paymentMethod == "COD") true else o.codCollected,
                                    partnerPayoutAmount = if (nextStatus == "DELIVERED") finalizedPayout else o.partnerPayoutAmount
                                )
                            } else o
                        }
                    }
                }
                if (nextStatus == "DELIVERED") {
                    val addedCod = if (order.paymentMethod == "COD") order.totalAmount else 0.0
                    _cachedActiveAccount.update { cur ->
                        if (cur != null && cur.id == acc.id) {
                            cur.copy(
                                totalDeliveries = cur.totalDeliveries + 1,
                                codFloatBalance = cur.codFloatBalance + addedCod
                            )
                        } else cur
                    }
                }
                val label = when (nextStatus) {
                    "REACHED_SHOP" -> "Marked Arrived at Shop"
                    "PICKED_UP" -> "Order Picked Up! Customer drop unlocked."
                    "OUT_FOR_DELIVERY" -> "On the way to Customer!"
                    "DELIVERED" -> "OTP Verified & Delivery Completed! +${FormatUtils.inr(finalizedPayout)}"
                    else -> "Order updated to $nextStatus"
                }
                showMessage(label)
            }.onFailure {
                showMessage(it.localizedMessage ?: "Step update failed", true)
            }
        }
    }

    private fun findLiveOrderById(orderId: String): Order? =
        adminAllOrders.value.firstOrNull { it.id == orderId }
            ?: customerOrders.value.firstOrNull { it.id == orderId }
            ?: vendorOrders.value.firstOrNull { it.id == orderId }
            ?: partnerAssignedOrders.value.firstOrNull { it.id == orderId }

    fun openOrderChat(orderId: String?) {
        if (orderId.isNullOrBlank()) {
            _activeChatOrderId.value = null
            return
        }
        val liveOrder = findLiveOrderById(orderId)
        if (liveOrder != null && !OrderChatChannel.isOrderEligibleForFreeChat(liveOrder)) {
            _activeChatOrderId.value = null
            showMessage(OrderChatChannel.ineligibleReasonFor(liveOrder), true)
            return
        }
        _activeChatOrderId.value = orderId
    }

    fun sendChatMessage(order: Order, channel: OrderChatChannel, text: String) {
        if (text.isBlank()) return
        val effectiveOrder = findLiveOrderById(order.id) ?: order
        if (!OrderChatChannel.isOrderEligibleForFreeChat(effectiveOrder)) {
            showMessage(OrderChatChannel.ineligibleReasonFor(effectiveOrder), true)
            return
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.addDemoChatMessage(effectiveOrder, text, channel)
            return
        }
        val senderName = if (_isAdminSession.value) "Aaharee Admin" else (activeAccount.value?.fullName ?: "User")
        val senderRole = if (_isAdminSession.value) "ADMIN" else (activeAccount.value?.role ?: "CUSTOMER")
        viewModelScope.launch {
            repository.sendOrderMessage(effectiveOrder, channel, senderName, senderRole, text)
                .onFailure { showMessage(it.localizedMessage ?: "Failed to send message", true) }
        }
    }

    // Ratings (Create & Edit)
    fun submitOrUpdateRating(
        existing: Rating?,
        order: Order,
        stars: Int,
        comment: String
    ) {
        val acc = activeAccount.value ?: return
        val firstProductId = order.parsedItems().firstOrNull()?.productId ?: ""
        viewModelScope.launch {
            repository.submitOrUpdateRating(
                existingRating = existing,
                orderId = order.id,
                vendorId = order.vendorId,
                productId = firstProductId,
                customerName = acc.fullName,
                stars = stars,
                comment = comment
            ).onSuccess {
                showMessage(if (existing == null) "Thanks for your $stars★ rating!" else "Rating updated to $stars★!")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Rating failed", true)
            }
        }
    }

    // Profile, Notifications & Support
    fun updateProfile(
        fullName: String,
        phone: String,
        pinCode: String,
        address: String?,
        vehicleType: String? = null,
        vehicleNumber: String? = null
    ) {
        val acc = activeAccount.value ?: return
        if (!FormatUtils.isValidIndianPin(pinCode)) return showMessage("Enter valid 6-digit PIN code", true)
        viewModelScope.launch {
            repository.updateAccountProfile(
                accountId = acc.id,
                fullName = fullName,
                phone = phone,
                pinCode = pinCode,
                address = address,
                lat = _currentLat.value,
                lng = _currentLng.value,
                vehicleType = vehicleType,
                vehicleNumber = vehicleNumber
            ).onSuccess {
                _selectedPinCode.value = pinCode
                showMessage("Profile updated")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Failed to update profile", true)
            }
        }
    }

    fun requestDeleteProfile() {
        val acc = activeAccount.value ?: return
        viewModelScope.launch {
            repository.requestAccountDeletion(acc.id)
                .onSuccess {
                    showMessage("Profile deletion request submitted to Admin.")
                    logoutRoleSession()
                }
                .onFailure { showMessage(it.localizedMessage ?: "Request failed", true) }
        }
    }

    fun togglePartnerOnline(online: Boolean) {
        val acc = activeAccount.value ?: return
        if (!acc.approved) return showMessage("Admin approval required before going online", true)
        val hasLive = PartnerPickupMatcher.hasValidCoordinates(_currentLat.value, _currentLng.value)
        val effectiveLat = if (hasLive) _currentLat.value else (acc.latitude ?: 0.0)
        val effectiveLng = if (hasLive) _currentLng.value else (acc.longitude ?: 0.0)
        viewModelScope.launch {
            repository.setPartnerOnline(acc, online, effectiveLat, effectiveLng)
                .onSuccess {
                    _cachedActiveAccount.update { cur ->
                        if (cur != null && cur.id == acc.id) {
                            cur.copy(online = online, latitude = effectiveLat, longitude = effectiveLng)
                        } else cur
                    }
                    if (demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS)) {
                        demoAdminStore.accounts.update { list ->
                            list.map { a ->
                                if (a.id == acc.id) a.copy(online = online, latitude = effectiveLat, longitude = effectiveLng) else a
                            }
                        }
                    }
                    showMessage(if (online) "You are now Online & searching for orders" else "You are now Offline")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Could not update status", true) }
        }
    }

    fun updatePartnerFullProfile(
        fullName: String,
        phone: String,
        pinCode: String,
        address: String?,
        vehicleType: String,
        vehicleNumber: String,
        photoData: String?,
        payoutUpiOrBank: String,
        preferredZonePin: String,
        shiftPreference: String,
        preferredNavApp: String,
        notificationsEnabled: Boolean,
        emergencyContact: String
    ) {
        val acc = activeAccount.value ?: return
        if (!FormatUtils.isValidIndianPin(pinCode)) return showMessage("Enter valid 6-digit PIN code", true)
        viewModelScope.launch {
            repository.updatePartnerProfileAndPreferences(
                account = acc,
                fullName = fullName,
                phone = phone,
                pinCode = pinCode,
                address = address,
                lat = _currentLat.value,
                lng = _currentLng.value,
                vehicleType = vehicleType,
                vehicleNumber = vehicleNumber,
                photoData = photoData,
                payoutUpiOrBank = payoutUpiOrBank,
                preferredZonePin = preferredZonePin,
                shiftPreference = shiftPreference,
                preferredNavApp = preferredNavApp,
                notificationsEnabled = notificationsEnabled,
                emergencyContact = emergencyContact
            ).onSuccess {
                _selectedPinCode.value = pinCode
                showMessage("Rider profile & preferences saved!")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Could not save profile", true)
            }
        }
    }

    fun markNotificationRead(id: String) {
        if (id.isBlank()) return
        if (_isDemoAdminMode.value) {
            demoAdminStore.notifications.update { list ->
                list.map { if (it.id == id) it.copy(read = true) else it }
            }
            demoAdminStore.markScopeEdited(DemoAdminStore.SCOPE_NOTIFICATIONS)
            return
        }
        seenNotificationIds.add(id)
        lastSeenNotificationId = id
        val now = System.currentTimeMillis()
        if (now > lastReadAtMillis) lastReadAtMillis = now
        val uid = activeNotifUid.ifBlank { _sessionUid.value.trim() }
        persistNotificationCursor(uid = uid, updateSessionTimestamp = false, syncRemote = true)
        viewModelScope.launch { repository.markNotificationRead(id) }
    }

    fun dismissNotification(id: String) {
        if (id.isBlank()) return
        if (_isDemoAdminMode.value) {
            demoAdminStore.notifications.update { list ->
                list.filterNot { it.id == id }
            }
            demoAdminStore.markScopeEdited(DemoAdminStore.SCOPE_NOTIFICATIONS)
            return
        }
        seenNotificationIds.add(id)
        lastSeenNotificationId = id
        val now = System.currentTimeMillis()
        if (now > lastReadAtMillis) lastReadAtMillis = now
        val uid = activeNotifUid.ifBlank { _sessionUid.value.trim() }
        persistNotificationCursor(uid = uid, updateSessionTimestamp = false, syncRemote = true)
        viewModelScope.launch { repository.dismissNotification(id) }
    }

    fun markAllNotificationsRead() {
        val unread = myNotifications.value.filter { !it.read }
        if (unread.isEmpty()) return
        if (_isDemoAdminMode.value) {
            demoAdminStore.notifications.update { list -> list.map { it.copy(read = true) } }
            demoAdminStore.markScopeEdited(DemoAdminStore.SCOPE_NOTIFICATIONS)
            return
        }
        val unreadIds = unread.map { it.id }.filter { it.isNotBlank() }
        seenNotificationIds.addAll(unreadIds)
        unreadIds.firstOrNull()?.let { lastSeenNotificationId = it }
        val now = System.currentTimeMillis()
        if (now > lastReadAtMillis) lastReadAtMillis = now
        val uid = activeNotifUid.ifBlank { _sessionUid.value.trim() }
        persistNotificationCursor(uid = uid, updateSessionTimestamp = false, syncRemote = true)
        viewModelScope.launch { repository.markAllNotificationsRead(unreadIds) }
    }

    fun submitSupportTicket(
        subject: String,
        message: String,
        orderId: String? = null,
        ledgerEntryId: String? = null,
        disputeType: String? = null
    ) {
        val acc = activeAccount.value
        val name = acc?.fullName ?: "EmoKart User"
        val role = acc?.role ?: "CUSTOMER"
        if (subject.trim().length < 2 || message.trim().length < 2) {
            return showMessage("Please enter subject and message", true)
        }
        viewModelScope.launch {
            repository.submitSupportTicket(
                userName = name,
                userRole = role,
                subject = subject,
                message = message,
                orderId = orderId,
                ledgerEntryId = ledgerEntryId,
                disputeType = disputeType
            )
                .onSuccess { showMessage("Request submitted! Admin will review & reply soon.") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to send support ticket", true) }
        }
    }

    // Vendor Store & Product Management
    fun updateVendorStore(
        vendor: Vendor,
        shopName: String,
        categories: List<String>,
        dietaryType: String,
        pinCode: String,
        extraPinsCsv: String,
        locality: String,
        imageData: String?,
        logoData: String? = vendor.logoData,
        cuisineTags: List<String> = vendor.cuisineTags,
        fssaiLicenseNumber: String? = vendor.fssaiLicenseNumber,
        operatingHours: String = vendor.operatingHours,
        autoScheduleEnabled: Boolean = vendor.autoScheduleEnabled,
        openingTimeMinutes: Int = vendor.openingTimeMinutes,
        closingTimeMinutes: Int = vendor.closingTimeMinutes,
        openDaysOfWeek: List<String> = vendor.effectiveOpenDays(),
        deliveryRadiusKm: Double = vendor.deliveryRadiusKm,
        defaultPrepTimeMinutes: Int = vendor.defaultPrepTimeMinutes,
        payoutUpiOrBank: String? = vendor.payoutUpiOrBank,
        ordersPaused: Boolean = vendor.ordersPaused,
        pauseReason: String? = vendor.pauseReason,
        active: Boolean,
        minOrderAmount: Double = vendor.minOrderAmount,
        packagingFee: Double = vendor.packagingFee
    ) {
        if (shopName.trim().length < 2) return showMessage("Enter valid store name", true)
        if (!FormatUtils.isValidIndianPin(pinCode)) return showMessage("Enter valid 6-digit PIN code", true)
        val cleanCats = categories.map { it.trim().uppercase() }.filter { it.isNotBlank() }.distinct()
            .ifEmpty { listOf("FOOD") }
        val pins = com.example.model.VendorDeliveryPinUtils.mergeDeliveryPins(
            primaryPin = pinCode,
            extraPins = com.example.model.VendorDeliveryPinUtils.extractValidPins(extraPinsCsv)
        )
        val cleanOpenMin = com.example.model.VendorScheduleUtils.clampTimeMinutes(openingTimeMinutes)
        val cleanCloseMin = com.example.model.VendorScheduleUtils.clampTimeMinutes(closingTimeMinutes)
        val cleanDays = com.example.model.VendorScheduleUtils.normalizeOpenDays(openDaysOfWeek, allowEmpty = true)
        val cleanPrep = com.example.model.VendorScheduleUtils.clampPrepMinutes(defaultPrepTimeMinutes)
        val formattedHours = if (autoScheduleEnabled) {
            com.example.model.VendorScheduleUtils.formatOperatingHoursSummary(cleanOpenMin, cleanCloseMin, cleanDays)
        } else {
            operatingHours.trim().ifBlank {
                com.example.model.VendorScheduleUtils.formatDailyHoursRange(cleanOpenMin, cleanCloseMin)
            }
        }
        val canChangeActive = !vendor.isAdminOverrideLocked()
        val effectiveLat = if (_currentLat.value == 0.0 && _currentLng.value == 0.0) vendor.latitude else _currentLat.value
        val effectiveLng = if (_currentLat.value == 0.0 && _currentLng.value == 0.0) vendor.longitude else _currentLng.value
        viewModelScope.launch {
            repository.updateVendorStore(
                vendorId = vendor.id,
                shopName = shopName,
                category = cleanCats.first(),
                categories = cleanCats,
                dietaryType = dietaryType,
                pinCode = pinCode,
                servicePinCodes = pins,
                locality = locality,
                imageData = imageData,
                logoData = logoData,
                cuisineTags = cuisineTags,
                fssaiLicenseNumber = fssaiLicenseNumber,
                operatingHours = formattedHours,
                autoScheduleEnabled = autoScheduleEnabled,
                openingTimeMinutes = cleanOpenMin,
                closingTimeMinutes = cleanCloseMin,
                openDaysOfWeek = cleanDays,
                deliveryRadiusKm = deliveryRadiusKm,
                defaultPrepTimeMinutes = cleanPrep,
                payoutUpiOrBank = payoutUpiOrBank,
                ordersPaused = ordersPaused,
                pauseReason = pauseReason,
                lat = effectiveLat,
                lng = effectiveLng,
                active = if (canChangeActive) active else vendor.active,
                includeActiveField = canChangeActive,
                minOrderAmount = minOrderAmount,
                packagingFee = packagingFee
            ).onSuccess {
                if (demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_VENDORS)) {
                    demoAdminStore.updateVendor(
                        vendorId = vendor.id,
                        transform = {
                            it.copy(
                                shopName = shopName.trim(),
                                category = cleanCats.first(),
                                categories = cleanCats,
                                dietaryType = dietaryType,
                                pinCode = pinCode.trim(),
                                servicePinCodes = pins,
                                locality = locality.trim(),
                                operatingHours = formattedHours,
                                autoScheduleEnabled = autoScheduleEnabled,
                                openingTimeMinutes = cleanOpenMin,
                                closingTimeMinutes = cleanCloseMin,
                                openDaysOfWeek = cleanDays,
                                defaultPrepTimeMinutes = cleanPrep,
                                active = if (canChangeActive) active else it.active,
                                ordersPaused = ordersPaused,
                                pauseReason = pauseReason?.trim()?.takeIf { r -> r.isNotBlank() },
                                minOrderAmount = minOrderAmount,
                                packagingFee = packagingFee
                            )
                        },
                        logType = "VENDOR_UPDATED",
                        logSummary = "Vendor updated store, schedule & ${pins.size} delivery PINs"
                    )
                }
                showMessage(
                    if (canChangeActive) "Storefront, schedule & ${pins.size} delivery PIN location(s) saved!"
                    else "Storefront & schedule saved! (Open/Closed locked by Admin)"
                )
            }.onFailure { showMessage(it.localizedMessage ?: "Store update failed", true) }
        }
    }

    fun vendorUpdateScheduleAndPrepTime(
        vendor: Vendor,
        autoScheduleEnabled: Boolean,
        openingTimeMinutes: Int,
        closingTimeMinutes: Int,
        openDaysOfWeek: List<String>,
        defaultPrepTimeMinutes: Int
    ) {
        val cleanOpenMin = com.example.model.VendorScheduleUtils.clampTimeMinutes(openingTimeMinutes)
        val cleanCloseMin = com.example.model.VendorScheduleUtils.clampTimeMinutes(closingTimeMinutes)
        val cleanDays = com.example.model.VendorScheduleUtils.normalizeOpenDays(openDaysOfWeek, allowEmpty = true)
        val cleanPrep = com.example.model.VendorScheduleUtils.clampPrepMinutes(defaultPrepTimeMinutes)
        val formattedHours = com.example.model.VendorScheduleUtils.formatOperatingHoursSummary(
            cleanOpenMin,
            cleanCloseMin,
            cleanDays
        )
        viewModelScope.launch {
            repository.vendorUpdateScheduleAndPrepTime(
                vendorId = vendor.id,
                autoScheduleEnabled = autoScheduleEnabled,
                openingTimeMinutes = cleanOpenMin,
                closingTimeMinutes = cleanCloseMin,
                openDaysOfWeek = cleanDays,
                defaultPrepTimeMinutes = cleanPrep
            ).onSuccess {
                if (demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_VENDORS)) {
                    demoAdminStore.updateVendor(
                        vendorId = vendor.id,
                        transform = {
                            it.copy(
                                autoScheduleEnabled = autoScheduleEnabled,
                                openingTimeMinutes = cleanOpenMin,
                                closingTimeMinutes = cleanCloseMin,
                                openDaysOfWeek = cleanDays,
                                operatingHours = formattedHours,
                                defaultPrepTimeMinutes = cleanPrep
                            )
                        },
                        logType = "VENDOR_SCHEDULE_UPDATED",
                        logSummary = "Updated auto-schedule ($formattedHours) & prep time (${cleanPrep}m)"
                    )
                }
                val modeLabel = if (autoScheduleEnabled) "Auto-schedule ON ($formattedHours)" else "Manual hours saved"
                showMessage("$modeLabel • Prep time ${cleanPrep}m")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Failed to save store schedule", true)
            }
        }
    }

    fun vendorUpdateDefaultPrepTime(vendor: Vendor, prepTimeMinutes: Int) {
        vendorUpdateScheduleAndPrepTime(
            vendor = vendor,
            autoScheduleEnabled = vendor.autoScheduleEnabled,
            openingTimeMinutes = vendor.openingTimeMinutes,
            closingTimeMinutes = vendor.closingTimeMinutes,
            openDaysOfWeek = vendor.effectiveOpenDays(),
            defaultPrepTimeMinutes = prepTimeMinutes
        )
    }

    fun vendorToggleStoreOpen(vendor: Vendor, open: Boolean) {
        viewModelScope.launch {
            repository.vendorToggleStoreOpen(vendor, open)
                .onSuccess { showMessage(if (open) "Store is now OPEN & accepting orders" else "Store is now CLOSED") }
                .onFailure { showMessage(it.localizedMessage ?: "Status update failed", true) }
        }
    }

    fun vendorTogglePauseOrders(vendor: Vendor, paused: Boolean, reason: String?) {
        viewModelScope.launch {
            repository.vendorTogglePauseOrders(vendor, paused, reason)
                .onSuccess {
                    showMessage(if (paused) "Incoming orders PAUSED during rush hour" else "Orders RESUMED!")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Could not update pause status", true) }
        }
    }

    fun addVendorProduct(
        vendor: Vendor,
        name: String,
        category: String,
        subCategory: String? = null,
        foodType: String = "VEG",
        description: String?,
        price: Double,
        mrpPrice: Double? = null,
        discountPercent: Int? = null,
        offerTag: String? = null,
        stockQty: Int? = null,
        unit: String,
        imageData: String?,
        addons: List<ProductAddon> = emptyList()
    ) {
        if (name.trim().length < 2 || price <= 0.0) {
            return showMessage("Enter valid product name & price", true)
        }
        viewModelScope.launch {
            repository.addProduct(
                vendor = vendor,
                name = name,
                category = category,
                subCategory = subCategory,
                foodType = foodType,
                description = description,
                price = price,
                mrpPrice = mrpPrice,
                discountPercent = discountPercent,
                offerTag = offerTag,
                stockQty = stockQty,
                unit = unit,
                imageData = imageData,
                addons = addons,
                preApproved = false
            ).onSuccess { showMessage("Dish submitted! It will go live after Admin approval.") }
                .onFailure { showMessage(it.localizedMessage ?: "Could not add dish", true) }
        }
    }

    fun vendorEditProduct(
        vendor: Vendor,
        product: Product,
        name: String,
        category: String,
        subCategory: String?,
        foodType: String,
        description: String?,
        price: Double,
        mrpPrice: Double?,
        discountPercent: Int? = null,
        offerTag: String? = null,
        stockQty: Int?,
        unit: String,
        imageData: String?,
        addons: List<ProductAddon>,
        available: Boolean
    ) {
        if (name.trim().length < 2 || price <= 0.0) {
            return showMessage("Enter valid dish name & price", true)
        }
        viewModelScope.launch {
            repository.vendorUpdateProduct(
                vendor = vendor,
                product = product,
                name = name,
                category = category,
                subCategory = subCategory,
                foodType = foodType,
                description = description,
                price = price,
                mrpPrice = mrpPrice,
                discountPercent = discountPercent,
                offerTag = offerTag,
                stockQty = stockQty,
                unit = unit,
                imageData = imageData,
                addons = addons,
                available = available
            ).onSuccess { sentForReview ->
                showMessage(
                    if (sentForReview) "Offer & inventory saved; price/name change queued for Admin approval."
                    else "Menu item '${name.trim()}' updated!"
                )
            }.onFailure { showMessage(it.localizedMessage ?: "Could not update dish", true) }
        }
    }

    fun vendorToggleProductAvailability(productId: String, available: Boolean) {
        viewModelScope.launch {
            repository.vendorToggleProductAvailability(productId, available)
                .onSuccess { showMessage(if (available) "Dish marked In Stock" else "Dish marked Out of Stock") }
                .onFailure { showMessage(it.localizedMessage ?: "Could not update stock status", true) }
        }
    }

    fun requestWithdrawal(
        amount: Double,
        upiOrBank: String,
        availableBalance: Double,
        minThresholdOverride: Double? = null
    ) {
        val acc = activeAccount.value ?: return
        val vendorRule = if (acc.role == "VENDOR") {
            myVendors.value.firstOrNull()?.let { v ->
                VendorCommissionCalculator.resolveRule(v, vendorCommissionConfig.value)
            }
        } else null
        val minThreshold = minThresholdOverride ?: when (acc.role) {
            "VENDOR" -> vendorRule?.minPayoutThreshold ?: vendorCommissionConfig.value.minPayoutThreshold
            else -> 50.0
        }
        if (amount <= 0 || amount > availableBalance + 0.001) {
            return showMessage("Enter an amount up to your available balance (${FormatUtils.inr(availableBalance)})", true)
        }
        if (minThreshold > 0.0 && amount + 0.001 < minThreshold) {
            return showMessage("Minimum withdrawal amount is ${FormatUtils.inr(minThreshold)}", true)
        }
        if (upiOrBank.trim().length < 3) return showMessage("Enter valid UPI ID or Bank account + IFSC", true)
        val cycle = if (acc.role == "VENDOR") {
            vendorRule?.payoutCycle ?: vendorCommissionConfig.value.payoutCycle
        } else {
            commissionEngineSettings.value.partnerSettlementCycle
        }
        viewModelScope.launch {
            repository.requestWithdrawal(acc, amount, upiOrBank, settlementCycle = cycle, saveDestinationOnAccount = true)
                .onSuccess { showMessage("Withdrawal request of ${FormatUtils.inr(amount)} ($cycle) submitted!") }
                .onFailure { showMessage(it.localizedMessage ?: "Withdrawal failed", true) }
        }
    }

    // --- ADMIN ACTIONS ---
    fun adminUpdateAccount(
        account: Account,
        fullName: String,
        phone: String,
        pinCode: String,
        approved: Boolean,
        blocked: Boolean,
        walletBalance: Double
    ) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.accounts.update { list ->
                list.map { a ->
                    if (a.id == account.id) {
                        a.copy(
                            fullName = fullName.trim(),
                            phone = phone.trim(),
                            whatsappNumber = phone.trim(),
                            pinCode = pinCode.trim(),
                            approved = approved,
                            blocked = blocked,
                            walletBalance = walletBalance.coerceAtLeast(0.0)
                        )
                    } else a
                }
            }
            demoAdminStore.markScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS)
            if (account.role == "VENDOR") {
                demoAdminStore.vendors.value.firstOrNull { it.accountId == account.id }?.let { v ->
                    demoAdminStore.updateVendor(
                        vendorId = v.id,
                        transform = { it.copy(approved = approved, blocked = blocked) },
                        logType = "ACCOUNT_UPDATED",
                        logSummary = "Updated vendor account ${fullName.trim()}"
                    )
                }
            }
            showMessage("Account updated (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateAccount(account.id, fullName, phone, pinCode, approved, blocked, walletBalance)
                .onSuccess {
                    // Sync corresponding vendor doc if role == VENDOR
                    if (account.role == "VENDOR") {
                        adminAllVendors.value.firstOrNull { it.accountId == account.id }?.let { v ->
                            repository.adminUpdateVendor(v.id, approved, blocked, v.commissionRate)
                        }
                    }
                    showMessage("Account updated")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Update failed", true) }
        }
    }

    fun adminAddUserVendorPartner(
        username: String,
        fullName: String,
        phone: String,
        password: String,
        role: String,
        pinCode: String,
        address: String?,
        shopName: String? = null,
        shopCategories: List<String> = listOf("FOOD"),
        vendorDietaryType: String = "BOTH",
        vehicleType: String? = null,
        vehicleNumber: String? = null
    ) {
        if (username.trim().length < 3 || fullName.trim().length < 2 || password.length < 6 || !FormatUtils.isValidIndianPin(pinCode)) {
            return showMessage("Fill valid username, name, 6+ char password, and 6-digit PIN", true)
        }
        val cleanCats = shopCategories.map { it.trim().uppercase() }.filter { it.isNotBlank() }.distinct()
            .ifEmpty { listOf("FOOD") }
        val cleanDiet = if (role == "VENDOR") vendorDietaryType.ifBlank { "BOTH" } else "BOTH"
        if (_isDemoAdminMode.value) {
            demoAdminStore.addUserVendorPartner(
                role = role,
                username = username,
                fullName = fullName,
                phone = phone,
                pinCode = pinCode,
                shopName = shopName,
                shopCategories = cleanCats,
                vendorDietaryType = cleanDiet,
                vehicleType = vehicleType,
                vehicleNumber = vehicleNumber
            )
            showMessage("$role '${fullName.trim()}' created & approved! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.registerAccount(
                username = username,
                fullName = fullName,
                phone = phone,
                email = null,
                password = password,
                role = role,
                pinCode = pinCode,
                address = address,
                lat = _currentLat.value,
                lng = _currentLng.value,
                referredByCode = null,
                shopName = shopName,
                shopCategory = cleanCats.first(),
                shopCategories = cleanCats,
                vendorDietaryType = cleanDiet,
                vehicleType = vehicleType,
                vehicleNumber = vehicleNumber,
                adminPreApproved = true
            ).onSuccess { showMessage("$role '${it.fullName}' created & approved!") }
                .onFailure { showMessage(it.localizedMessage ?: "Create failed", true) }
        }
    }

    fun adminSaveVendorDetails(
        vendor: Vendor,
        shopName: String,
        categories: List<String>,
        dietaryType: String,
        pinCode: String,
        extraPinsCsv: String,
        locality: String,
        commissionRate: Double,
        approved: Boolean,
        blocked: Boolean,
        active: Boolean,
        merchantTier: String = vendor.merchantTier,
        minOrderAmount: Double = vendor.minOrderAmount,
        packagingFee: Double = vendor.packagingFee
    ) {
        val cleanCats = categories.map { it.trim().uppercase() }.filter { it.isNotBlank() }.distinct()
            .ifEmpty { listOf("FOOD") }
        val pins = com.example.model.VendorDeliveryPinUtils.mergeDeliveryPins(
            primaryPin = pinCode,
            extraPins = com.example.model.VendorDeliveryPinUtils.extractValidPins(extraPinsCsv)
        )
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateVendor(
                vendorId = vendor.id,
                transform = {
                    it.copy(
                        shopName = shopName.trim(),
                        category = cleanCats.first(),
                        categories = cleanCats,
                        dietaryType = dietaryType,
                        pinCode = pinCode.trim(),
                        servicePinCodes = pins,
                        locality = locality.trim(),
                        commissionRate = commissionRate,
                        approved = approved,
                        blocked = blocked,
                        active = active,
                        merchantTier = merchantTier,
                        minOrderAmount = minOrderAmount,
                        packagingFee = packagingFee
                    )
                },
                logType = "VENDOR_UPDATED",
                logSummary = "Updated store details for ${shopName.trim()}"
            )
            showMessage("Store '${shopName.trim()}' updated! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateVendorStoreDetails(
                vendorId = vendor.id,
                shopName = shopName,
                categories = cleanCats,
                dietaryType = dietaryType,
                pinCode = pinCode,
                servicePinCodes = pins,
                locality = locality,
                approved = approved,
                blocked = blocked,
                active = active,
                commissionRate = commissionRate,
                merchantTier = merchantTier,
                minOrderAmount = minOrderAmount,
                packagingFee = packagingFee
            ).onSuccess { showMessage("Store '${shopName.trim()}' updated!") }
                .onFailure { showMessage(it.localizedMessage ?: "Store update failed", true) }
        }
    }

    fun adminUpdateVendorCommission(vendor: Vendor, commissionPercent: Double) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateVendor(
                vendorId = vendor.id,
                transform = { it.copy(commissionRate = commissionPercent) },
                logType = "VENDOR_COMMISSION_UPDATED",
                logSummary = "Set ${vendor.shopName} commission to $commissionPercent%"
            )
            showMessage("${vendor.shopName} commission set to $commissionPercent% (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateVendor(vendor.id, vendor.approved, vendor.blocked, commissionPercent)
                .onSuccess { showMessage("${vendor.shopName} commission set to $commissionPercent%") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminUpdatePartnerCommission(partnerAccount: Account, commissionPercent: Double) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.accounts.update { list ->
                list.map { if (it.id == partnerAccount.id) it.copy(partnerCommissionRate = commissionPercent) else it }
            }
            demoAdminStore.markScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS)
            showMessage("${partnerAccount.fullName} partner commission set to $commissionPercent% (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdatePartnerCommission(partnerAccount.id, commissionPercent)
                .onSuccess { showMessage("${partnerAccount.fullName} partner commission set to $commissionPercent%") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminApproveVendor(vendor: Vendor, approved: Boolean, blocked: Boolean) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateVendor(
                vendorId = vendor.id,
                transform = {
                    it.copy(
                        approved = approved,
                        blocked = blocked,
                        vendorStatus = when {
                            blocked -> "SUSPENDED"
                            approved -> "ACTIVE"
                            else -> "PENDING_APPROVAL"
                        }
                    )
                },
                logType = "VENDOR_STATUS_UPDATED",
                logSummary = "Updated approval status for ${vendor.shopName}"
            )
            showMessage("Vendor ${vendor.shopName} updated (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateVendor(vendor.id, approved, blocked, vendor.commissionRate)
                .onSuccess { showMessage("Vendor ${vendor.shopName} updated") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminAddProduct(
        vendor: Vendor,
        name: String,
        category: String,
        subCategory: String? = null,
        foodType: String = "VEG",
        description: String?,
        price: Double,
        mrpPrice: Double? = null,
        discountPercent: Int? = null,
        stockQty: Int? = null,
        unit: String,
        imageData: String? = null,
        available: Boolean = true,
        approved: Boolean = true
    ) {
        if (name.trim().length < 2 || price <= 0.0) {
            return showMessage("Enter valid product name & price", true)
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.addProduct(
                vendor = vendor,
                name = name,
                category = category,
                subCategory = subCategory,
                foodType = foodType,
                description = description,
                price = price,
                mrpPrice = mrpPrice,
                discountPercent = discountPercent,
                stockQty = stockQty,
                unit = unit,
                imageData = imageData,
                available = available,
                approved = approved
            )
            showMessage("${name.trim()} added & live! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.addProduct(
                vendor = vendor,
                name = name,
                category = category,
                subCategory = subCategory,
                foodType = foodType,
                description = description,
                price = price,
                mrpPrice = mrpPrice,
                discountPercent = discountPercent,
                stockQty = stockQty,
                unit = unit,
                imageData = imageData,
                available = available,
                preApproved = approved
            ).onSuccess { showMessage("${name.trim()} added & live in Market!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to add product", true) }
        }
    }

    fun adminUpdateProductFull(
        productId: String,
        name: String,
        category: String,
        subCategory: String?,
        foodType: String,
        description: String?,
        price: Double,
        mrpPrice: Double?,
        discountPercent: Int?,
        stockQty: Int?,
        unit: String,
        imageData: String?,
        available: Boolean,
        approved: Boolean
    ) {
        if (name.trim().length < 2 || price <= 0.0) {
            return showMessage("Enter valid product name & price", true)
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateProduct(productId) {
                it.copy(
                    name = name.trim(),
                    category = category.trim().uppercase(),
                    subCategory = subCategory?.trim()?.takeIf { s -> s.isNotBlank() },
                    foodType = foodType,
                    description = description?.trim()?.takeIf { s -> s.isNotBlank() },
                    price = price,
                    mrpPrice = mrpPrice,
                    discountPercent = discountPercent,
                    stockQty = stockQty,
                    unit = unit,
                    imageData = imageData ?: it.imageData,
                    available = available,
                    approved = approved
                )
            }
            showMessage("Product '${name.trim()}' updated! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateProductFull(
                productId = productId,
                name = name,
                category = category,
                subCategory = subCategory,
                foodType = foodType,
                description = description,
                price = price,
                mrpPrice = mrpPrice,
                discountPercent = discountPercent,
                stockQty = stockQty,
                unit = unit,
                imageData = imageData,
                available = available,
                approved = approved
            ).onSuccess { showMessage("Product '${name.trim()}' updated!") }
                .onFailure { showMessage(it.localizedMessage ?: "Update failed", true) }
        }
    }

    fun adminSetProductFoodType(productId: String, foodType: String) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateProduct(productId) { it.copy(foodType = foodType) }
            showMessage("Dietary label updated to ${if (foodType == "NON_VEG") "Non-Veg" else "Veg"} (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateProductFoodType(productId, foodType)
                .onSuccess { showMessage("Dietary label updated to ${if (foodType == "NON_VEG") "Non-Veg" else "Veg"}") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminApproveProduct(productId: String, approved: Boolean) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateProduct(productId) { it.copy(approved = approved) }
            showMessage(if (approved) "Product approved & live! (Live in App)" else "Product hidden (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminApproveProduct(productId, approved)
                .onSuccess { showMessage(if (approved) "Product approved & live!" else "Product hidden") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminDeleteProduct(productId: String) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.deleteProduct(productId)
            showMessage("Product removed (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.deleteProduct(productId)
                .onSuccess { showMessage("Product removed") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminSaveCategory(
        existingId: String?,
        code: String,
        name: String,
        iconName: String,
        imageData: String?,
        sortOrder: Int,
        active: Boolean,
        slug: String = "",
        description: String? = null,
        imageUrl: String? = null
    ) {
        if (name.trim().length < 2) return showMessage("Enter valid category name (min 2 chars)", true)
        if (CatalogValidationUtils.hasDuplicateCategoryName(adminCategories.value, name, excludeId = existingId)) {
            return showMessage("A category named '${name.trim()}' already exists.", true)
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveCategory(
                existingId = existingId,
                name = name,
                description = description,
                iconName = iconName,
                imageUrl = imageUrl,
                imageData = imageData,
                active = active,
                sortOrder = sortOrder
            )
            showMessage("Category '${name.trim()}' saved! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.saveCatalogCategory(
                existingId = existingId,
                code = code,
                name = name,
                iconName = iconName,
                imageData = imageData,
                active = active,
                sortOrder = sortOrder,
                slug = slug,
                description = description,
                imageUrl = imageUrl
            )
                .onSuccess { showMessage("Category '${name.trim()}' saved!") }
                .onFailure { showMessage(it.localizedMessage ?: "Category save failed", true) }
        }
    }

    fun adminToggleCategoryActive(category: CatalogCategory, active: Boolean, cascadeToChildren: Boolean = !active) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.toggleCategoryActive(category, active, cascadeToChildren)
            showMessage("Category '${category.name}' ${if (active) "activated" else "deactivated"}! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.toggleCatalogCategoryActive(category, active, cascadeToChildren)
                .onSuccess {
                    val state = if (active) "activated" else "deactivated"
                    showMessage("Category '${category.name}' $state!")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Update failed", true) }
        }
    }

    fun adminReorderCategory(category: CatalogCategory, moveUp: Boolean) {
        val sorted = adminCategories.value.sortedBy { it.sortOrder }
        val idx = sorted.indexOfFirst { it.id == category.id }
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (idx < 0 || targetIdx !in sorted.indices) return
        val other = sorted[targetIdx]
        val newOrderA = if (other.sortOrder == category.sortOrder) {
            if (moveUp) (category.sortOrder - 1).coerceAtLeast(0) else category.sortOrder + 1
        } else other.sortOrder
        val newOrderB = if (other.sortOrder == category.sortOrder) category.sortOrder else category.sortOrder
        if (_isDemoAdminMode.value) {
            demoAdminStore.categories.update { list ->
                list.map {
                    when (it.id) {
                        category.id -> it.copy(sortOrder = newOrderA)
                        other.id -> it.copy(sortOrder = newOrderB)
                        else -> it
                    }
                }.sortedBy { it.sortOrder }
            }
            demoAdminStore.markScopeEdited(DemoAdminStore.SCOPE_CATEGORIES)
            return
        }
        viewModelScope.launch {
            repository.updateCatalogCategorySortOrder(category.id, newOrderA)
            repository.updateCatalogCategorySortOrder(other.id, newOrderB)
        }
    }

    fun adminDeleteCategory(categoryId: String) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.deleteCategory(categoryId, null, false)
            showMessage("Category deleted (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.deleteCatalogCategory(categoryId)
                .onSuccess { showMessage("Category deleted") }
                .onFailure { showMessage(it.localizedMessage ?: "Delete failed", true) }
        }
    }

    fun adminDeleteCategoryWithCascade(category: CatalogCategory, deleteChildren: Boolean) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.deleteCategory(category.id, category.code, deleteChildren)
            showMessage("Deleted '${category.name}' (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.deleteCatalogCategoryWithCascade(category, deleteChildren)
                .onSuccess { affected ->
                    val suffix = if (affected > 0) {
                        if (deleteChildren) " & deleted $affected subcategories" else " & deactivated $affected subcategories"
                    } else ""
                    showMessage("Deleted '${category.name}'$suffix.")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Delete failed", true) }
        }
    }

    fun adminSaveSubCategory(
        existingId: String?,
        categoryCode: String,
        categoryName: String,
        name: String,
        iconName: String,
        imageData: String?,
        sortOrder: Int,
        active: Boolean,
        categoryId: String = "",
        slug: String = "",
        description: String? = null,
        imageUrl: String? = null
    ) {
        if (name.trim().length < 2 || categoryCode.isBlank()) {
            return showMessage("Select a parent category & enter sub-category name", true)
        }
        if (CatalogValidationUtils.hasDuplicateSubCategoryName(adminSubCategories.value, categoryCode, name, excludeId = existingId)) {
            return showMessage("Sub-category '${name.trim()}' already exists under $categoryName.", true)
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveSubCategory(
                existingId = existingId,
                categoryId = categoryId,
                categoryCode = categoryCode,
                categoryName = categoryName,
                name = name,
                description = description,
                iconName = iconName,
                imageUrl = imageUrl,
                imageData = imageData,
                active = active,
                sortOrder = sortOrder
            )
            showMessage("Sub-category '${name.trim()}' saved! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.saveCatalogSubCategory(
                existingId = existingId,
                categoryCode = categoryCode,
                categoryName = categoryName,
                name = name,
                iconName = iconName,
                imageData = imageData,
                active = active,
                sortOrder = sortOrder,
                categoryId = categoryId,
                slug = slug,
                description = description,
                imageUrl = imageUrl
            )
                .onSuccess { showMessage("Sub-category '${name.trim()}' saved!") }
                .onFailure { showMessage(it.localizedMessage ?: "Sub-category save failed", true) }
        }
    }

    fun adminReorderSubCategory(subCategory: CatalogSubCategory, siblings: List<CatalogSubCategory>, moveUp: Boolean) {
        val sorted = siblings.sortedBy { it.sortOrder }
        val idx = sorted.indexOfFirst { it.id == subCategory.id }
        val targetIdx = if (moveUp) idx - 1 else idx + 1
        if (idx < 0 || targetIdx !in sorted.indices) return
        val other = sorted[targetIdx]
        val newOrderA = if (other.sortOrder == subCategory.sortOrder) {
            if (moveUp) (subCategory.sortOrder - 1).coerceAtLeast(0) else subCategory.sortOrder + 1
        } else other.sortOrder
        val newOrderB = subCategory.sortOrder
        if (_isDemoAdminMode.value) {
            demoAdminStore.subCategories.update { list ->
                list.map {
                    when (it.id) {
                        subCategory.id -> it.copy(sortOrder = newOrderA)
                        other.id -> it.copy(sortOrder = newOrderB)
                        else -> it
                    }
                }.sortedBy { it.sortOrder }
            }
            demoAdminStore.markScopeEdited(DemoAdminStore.SCOPE_SUBCATEGORIES)
            return
        }
        viewModelScope.launch {
            repository.updateCatalogSubCategorySortOrder(subCategory.id, newOrderA)
            repository.updateCatalogSubCategorySortOrder(other.id, newOrderB)
        }
    }

    fun adminDeleteSubCategory(subCategoryId: String) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.deleteSubCategory(subCategoryId)
            showMessage("Sub-category deleted (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.deleteCatalogSubCategory(subCategoryId)
                .onSuccess { showMessage("Sub-category deleted") }
                .onFailure { showMessage(it.localizedMessage ?: "Delete failed", true) }
        }
    }

    fun adminSeedSampleCategories() {
        if (_isDemoAdminMode.value) {
            demoAdminStore.resetToSampleData()
            showMessage("Sample Categories & Subcategories refreshed! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.seedSampleCategoriesAndSubcategories()
                .onSuccess { showMessage("Sample Categories & Subcategories (Food, Grocery, Bakery, Vegetables, Beverages, Mains) seeded!") }
                .onFailure { showMessage(it.localizedMessage ?: "Category seeding failed", true) }
        }
    }

    fun adminSaveBanner(
        existingId: String?,
        title: String,
        subtitle: String?,
        badgeText: String?,
        targetCategoryCode: String?,
        imageData: String?,
        sortOrder: Int,
        active: Boolean
    ) {
        val cleanTitle = title.trim().take(120)
        val savedLabel = if (cleanTitle.isNotBlank()) "App banner '$cleanTitle'" else "App banner (Slot ${sortOrder.coerceIn(1, 10)})"
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveBanner(
                existingId = existingId,
                title = cleanTitle,
                subtitle = subtitle,
                badgeText = badgeText,
                targetCategoryCode = targetCategoryCode,
                imageData = imageData,
                active = active,
                sortOrder = sortOrder
            )
            showMessage("$savedLabel saved! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.saveAppBanner(
                existingId = existingId,
                title = cleanTitle,
                subtitle = subtitle,
                badgeText = badgeText,
                targetCategoryCode = targetCategoryCode,
                imageData = imageData,
                active = active,
                sortOrder = sortOrder
            )
                .onSuccess { showMessage("$savedLabel saved!") }
                .onFailure { showMessage(it.localizedMessage ?: "Banner save failed", true) }
        }
    }

    fun adminDeleteBanner(bannerId: String) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.deleteBanner(bannerId)
            showMessage("Banner removed (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.deleteAppBanner(bannerId)
                .onSuccess { showMessage("Banner removed") }
                .onFailure { showMessage(it.localizedMessage ?: "Delete failed", true) }
        }
    }

    fun adminSaveBannerDisplaySettings(
        scrollMode: BannerScrollMode,
        autoPlayEnabled: Boolean,
        intervalSeconds: Int
    ) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        val clamped = intervalSeconds.coerceIn(2, 15)
        val next = BannerDisplaySettings(
            scrollMode = scrollMode.code,
            autoPlayEnabled = autoPlayEnabled,
            intervalSeconds = clamped
        )
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveBannerDisplaySettings(next)
            showMessage("Banner running style set to ${scrollMode.label}! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.saveBannerDisplaySettings(next)
                .onSuccess { showMessage("Banner running style updated to ${scrollMode.label}!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save banner settings", true) }
        }
    }

    fun adminSaveWhatsAppAuthConfig(
        config: WhatsAppAuthConfig,
        newFast2SmsApiKey: String = ""
    ) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        val cleanProxy = config.backendProxyBaseUrl.trim()
        if (cleanProxy.isNotEmpty() && !cleanProxy.startsWith("https://", ignoreCase = true)) {
            return showMessage("Backend Proxy URL must start with https:// (or leave blank).", true)
        }
        val cleanNewKey = newFast2SmsApiKey.trim()
        if (cleanNewKey.isNotEmpty() && cleanNewKey.length < 10) {
            return showMessage("Please paste your full Fast2SMS API Key.", true)
        }
        val normalized = config.copy(
            apiMode = Fast2SmsAuthMode.fromCode(config.apiMode).code,
            otpTemplateId = config.otpTemplateId.trim().ifBlank { "7c5892e262" }.take(120),
            smartOtpVariablesValues = config.smartOtpVariablesValues.trim().take(200),
            whatsappMessageId = config.whatsappMessageId.trim().take(120),
            whatsappPhoneNumberId = config.whatsappPhoneNumberId.trim().take(120),
            metaTemplateName = config.metaTemplateName.trim().take(120),
            metaLanguageCode = config.metaLanguageCode.trim().ifBlank { "en_US" }.take(20),
            metaApiVersion = Fast2SmsWhatsAppAuthService.sanitizeGraphVersion(config.metaApiVersion),
            otpLength = config.otpLength.coerceIn(4, 8),
            otpExpiryMinutes = config.otpExpiryMinutes.coerceIn(1, 15),
            resendCooldownSeconds = config.resendCooldownSeconds.coerceIn(15, 120),
            backendProxyBaseUrl = cleanProxy.take(300)
        )
        if (cleanNewKey.isNotEmpty()) {
            sessionStore?.saveFast2SmsApiKey(cleanNewKey)
            _adminFast2SmsKeyMask.value = PaymentCredentialCipher.maskSecret(cleanNewKey)
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveWhatsAppAuthConfig(normalized)
            showMessage("Fast2SMS WhatsApp Auth settings updated! (Live in App)")
            return
        }
        viewModelScope.launch {
            val cfgResult = repository.saveWhatsAppAuthConfig(normalized)
            if (cfgResult.isFailure) {
                showMessage(cfgResult.exceptionOrNull()?.localizedMessage ?: "Failed to save WhatsApp Auth settings", true)
                return@launch
            }
            if (cleanNewKey.isNotEmpty()) {
                val vaultSecret = resolveActivePaymentVaultSecret()
                val encrypted = PaymentCredentialCipher.encrypt(cleanNewKey, vaultPassphrase = vaultSecret)
                val mask = PaymentCredentialCipher.maskSecret(cleanNewKey)
                val encVersion = if (vaultSecret.isNotBlank()) "AES256-GCM-PBKDF2-v1" else "AES256-GCM-Keystore-ks1"
                repository.saveFast2SmsSecretVault(encrypted, mask, encVersion)
                    .onSuccess {
                        showMessage("Fast2SMS WhatsApp Auth settings & encrypted API key saved!")
                    }
                    .onFailure {
                        showMessage("Settings saved locally; cloud secret vault update skipped: ${it.localizedMessage ?: "Primary Admin required"}", true)
                    }
            } else {
                showMessage("Fast2SMS WhatsApp Auth settings saved & synced live!")
            }
        }
    }

    fun adminClearFast2SmsApiKey() {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        sessionStore?.saveFast2SmsApiKey("")
        _adminFast2SmsKeyMask.value = resolveInitialFast2SmsKeyMask()
        if (_isDemoAdminMode.value) {
            showMessage("Cleared saved Fast2SMS API Key.")
            return
        }
        viewModelScope.launch {
            repository.saveFast2SmsSecretVault("", "", "AES256-GCM-v1")
            showMessage("Cleared Admin Fast2SMS API Key from device & vault.")
        }
    }

    fun adminSendTestWhatsAppOtp(
        rawPhone: String,
        config: WhatsAppAuthConfig,
        onSent: (maskedPhone: String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!_isAdminSession.value) return onError("Admin privilege required")
        val normalized = FormatUtils.normalizeIndianWhatsApp(rawPhone)
        if (normalized.isEmpty()) {
            return onError("Enter a valid 10-digit Indian WhatsApp number (starts with 6–9).")
        }
        viewModelScope.launch {
            whatsAppAuthService.sendOtp(normalized, WhatsAppOtpPurpose.LOGIN, config)
                .onSuccess { res -> onSent(res.maskedPhone) }
                .onFailure { err -> onError(err.localizedMessage ?: "Failed to send test OTP.") }
        }
    }

    fun adminVerifyTestWhatsAppOtp(
        rawPhone: String,
        otpCode: String,
        config: WhatsAppAuthConfig,
        onVerified: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!_isAdminSession.value) return onError("Admin privilege required")
        val normalized = FormatUtils.normalizeIndianWhatsApp(rawPhone)
        if (normalized.isEmpty()) return onError("Enter a valid 10-digit Indian WhatsApp number.")
        viewModelScope.launch {
            whatsAppAuthService.verifyOtp(normalized, otpCode, WhatsAppOtpPurpose.LOGIN, config)
                .onSuccess { res -> onVerified(res.message) }
                .onFailure { err -> onError(err.localizedMessage ?: "OTP verification failed.") }
        }
    }

    fun adminUpdateWithdrawal(
        withdrawal: WithdrawalRequest,
        status: String,
        note: String?,
        payoutReference: String? = null
    ) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateWithdrawal(withdrawal.id, status, note.orEmpty(), payoutReference, null)
            showMessage("Withdrawal marked $status (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateWithdrawalStatus(withdrawal, status, note, payoutReference = payoutReference)
                .onSuccess { showMessage("Withdrawal marked $status") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminBatchUpdateWithdrawals(withdrawals: List<WithdrawalRequest>, targetStatus: String, note: String) {
        if (withdrawals.isEmpty()) return showMessage("No withdrawals selected for batch action", true)
        if (_isDemoAdminMode.value) {
            val batchId = "DEMO-BATCH-${System.currentTimeMillis().toString().takeLast(5)}"
            withdrawals.forEach { w ->
                demoAdminStore.updateWithdrawal(w.id, targetStatus, note, "DEMO-UTR", batchId)
            }
            showMessage("Batch updated ${withdrawals.size} payout(s) to $targetStatus! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminBatchUpdateWithdrawals(withdrawals, targetStatus, note)
                .onSuccess { count -> showMessage("Batch updated $count payout(s) to $targetStatus!") }
                .onFailure { showMessage(it.localizedMessage ?: "Batch payout update failed", true) }
        }
    }

    fun adminSaveVendorCommissionConfig(
        config: VendorCommissionConfig,
        applyToAllExistingVendors: Boolean
    ) {
        if (config.commissionModel != "FLAT" && config.defaultCommissionPercent !in 0.0..60.0) {
            return showMessage("Default commission % must be between 0 and 60.", true)
        }
        if (config.commissionModel != "PERCENTAGE" && config.defaultFlatFeePerOrder < 0.0) {
            return showMessage("Flat fee per order cannot be negative.", true)
        }
        if (config.minPayoutThreshold < 0.0) {
            return showMessage("Minimum payout threshold cannot be negative.", true)
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveVendorCommissionConfig(
                config = config.copy(applyMode = if (applyToAllExistingVendors) "ALL_EXISTING" else "NEW_ONLY"),
                note = "Saved global vendor commission rules"
            )
            showMessage("Global vendor commission rules saved! (Live in App)")
            return
        }
        val prev = vendorCommissionConfig.value
        viewModelScope.launch {
            repository.saveVendorCommissionConfig(
                config = config,
                applyToAllExistingVendors = applyToAllExistingVendors,
                previousConfig = prev
            ).onSuccess { count ->
                val scopeMsg = if (applyToAllExistingVendors) "Synced to all $count existing vendors." else "Applies to new & global-default vendors."
                showMessage("Global vendor commission rules saved! $scopeMsg")
            }.onFailure { showMessage(it.localizedMessage ?: "Failed to save global vendor rules", true) }
        }
    }

    fun adminSaveVendorCommissionOverride(
        vendor: Vendor,
        useGlobal: Boolean,
        commissionModel: String,
        commissionRate: Double,
        flatCommissionFee: Double,
        calculationBase: String,
        payoutCycle: String,
        minPayoutThreshold: Double,
        effectiveFromMillis: Long?,
        effectiveToMillis: Long?,
        note: String?
    ) {
        if (!useGlobal) {
            if (commissionModel != "FLAT" && commissionRate !in 0.0..60.0) {
                return showMessage("Vendor commission % must be between 0 and 60.", true)
            }
            if (commissionModel != "PERCENTAGE" && flatCommissionFee < 0.0) {
                return showMessage("Flat fee cannot be negative.", true)
            }
            if (effectiveFromMillis != null && effectiveToMillis != null && effectiveToMillis < effectiveFromMillis) {
                return showMessage("Effective end date must be after start date.", true)
            }
        }
        if (_isDemoAdminMode.value) {
            if (useGlobal) {
                demoAdminStore.resetVendorCommissionToGlobal(vendor)
                showMessage("${vendor.shopName} reset to Global Default commission! (Live in App)")
            } else {
                demoAdminStore.saveVendorCommissionOverride(
                    vendor = vendor,
                    model = commissionModel,
                    commissionPercent = commissionRate,
                    flatFeePerOrder = flatCommissionFee,
                    calculationBase = calculationBase,
                    payoutCycle = payoutCycle,
                    minPayoutThreshold = minPayoutThreshold,
                    effectiveFromMillis = effectiveFromMillis,
                    effectiveToMillis = effectiveToMillis,
                    note = note.orEmpty()
                )
                showMessage("Custom commission override saved for ${vendor.shopName}! (Live in App)")
            }
            return
        }
        viewModelScope.launch {
            repository.adminSaveVendorCommissionOverride(
                vendor = vendor,
                useGlobal = useGlobal,
                commissionModel = commissionModel,
                commissionRate = commissionRate,
                flatCommissionFee = flatCommissionFee,
                calculationBase = calculationBase,
                payoutCycle = payoutCycle,
                minPayoutThreshold = minPayoutThreshold,
                effectiveFromMillis = effectiveFromMillis,
                effectiveToMillis = effectiveToMillis,
                note = note,
                globalConfig = vendorCommissionConfig.value
            ).onSuccess {
                showMessage(
                    if (useGlobal) "${vendor.shopName} reset to Global Default commission!"
                    else "Custom commission override saved for ${vendor.shopName}!"
                )
            }.onFailure { showMessage(it.localizedMessage ?: "Failed to save override", true) }
        }
    }

    fun adminResetVendorCommissionToGlobal(vendor: Vendor) {
        val g = vendorCommissionConfig.value
        adminSaveVendorCommissionOverride(
            vendor = vendor,
            useGlobal = true,
            commissionModel = g.commissionModel,
            commissionRate = g.defaultCommissionPercent,
            flatCommissionFee = g.defaultFlatFeePerOrder,
            calculationBase = g.calculationBase,
            payoutCycle = g.payoutCycle,
            minPayoutThreshold = g.minPayoutThreshold,
            effectiveFromMillis = null,
            effectiveToMillis = null,
            note = "One-click Reset to Global Default"
        )
    }

    fun adminReplySupport(ticketId: String, reply: String, resolved: Boolean) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.replySupportTicket(ticketId, reply, resolved)
            showMessage("Support reply sent (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminReplySupportTicket(ticketId, reply, resolved)
                .onSuccess { showMessage("Support reply sent") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminSaveLegal(terms: String, privacy: String, refund: String) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveLegalSettings(
                LegalSettings(
                    termsAndConditions = terms,
                    privacyPolicy = privacy,
                    refundRules = refund
                )
            )
            showMessage("Legal policies updated live in app!")
            return
        }
        viewModelScope.launch {
            repository.saveLegalSettings(terms, privacy, refund)
                .onSuccess { showMessage("Legal policies updated") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminSaveReferEarn(enabled: Boolean, referrerBonus: Double, refereeBonus: Double) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveReferEarnSettings(
                ReferEarnSettings(
                    referEnabled = enabled,
                    referrerBonus = referrerBonus,
                    refereeBonus = refereeBonus
                )
            )
            showMessage("Refer & Earn settings saved live in app!")
            return
        }
        viewModelScope.launch {
            repository.saveReferEarnSettings(enabled, referrerBonus, refereeBonus)
                .onSuccess { showMessage("Refer & Earn settings saved") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminSaveMapsConfig(apiKey: String, defaultCommission: Double) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveMapsConfigSettings(
                MapsConfigSettings(
                    googleMapsApiKey = apiKey,
                    defaultCommissionPercent = defaultCommission
                )
            )
            showMessage("Maps & commission default updated live in app!")
            return
        }
        viewModelScope.launch {
            repository.saveMapsConfigSettings(apiKey, defaultCommission)
                .onSuccess { showMessage("Google Maps API key & commission default updated") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed", true) }
        }
    }

    fun adminSaveDeliverySettings(settings: DeliverySettings) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveDeliverySettings(settings)
            showMessage("Delivery & dispatch settings saved live in app!")
            return
        }
        viewModelScope.launch {
            repository.saveDeliverySettings(settings)
                .onSuccess { showMessage("Delivery & dispatch settings saved!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save delivery settings", true) }
        }
    }

    fun adminSetCodEnabled(enabled: Boolean) {
        val updated = deliverySettings.value.copy(codEnabled = enabled)
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveDeliverySettings(updated)
            showMessage("Cash on Delivery ${if (enabled) "enabled" else "disabled"} live in app!")
            return
        }
        viewModelScope.launch {
            repository.saveDeliverySettings(updated)
                .onSuccess { showMessage("Cash on Delivery ${if (enabled) "enabled" else "disabled"}!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to update COD setting", true) }
        }
    }

    fun adminSetPlatformFee(amountInr: Double) {
        if (!_isAdminSession.value) return
        val sanitized = kotlin.math.round(amountInr.coerceIn(0.0, 1000.0) * 100.0) / 100.0
        val updated = deliverySettings.value.copy(platformFee = sanitized)
        val formattedFee = String.format(java.util.Locale.US, "₹%.2f", sanitized)
        val successText = if (sanitized <= 0.0) {
            "Platform Fee waived (₹0.00 per order)!"
        } else {
            "Platform Fee set to $formattedFee per order!"
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveDeliverySettings(updated)
            showMessage("$successText (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.saveDeliverySettings(updated)
                .onSuccess { showMessage(successText) }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to update Platform Fee", true) }
        }
    }

    fun adminSetOrderGstPercent(percent: Double) {
        if (!_isAdminSession.value) return
        val sanitized = kotlin.math.round(percent.coerceIn(0.0, 28.0) * 100.0) / 100.0
        val updated = deliverySettings.value.copy(orderGstPercent = sanitized)
        val formattedPct = if (sanitized % 1.0 == 0.0) "${sanitized.toInt()}%"
        else String.format(java.util.Locale.US, "%.2f%%", sanitized)
        val successText = if (sanitized <= 0.0) {
            "Order GST disabled (0% — No GST charged at checkout)!"
        } else {
            val half = String.format(java.util.Locale.US, "%.2f", sanitized / 2.0).trimEnd('0').trimEnd('.')
            "Order GST set to $formattedPct (CGST $half% + SGST $half%)!"
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveDeliverySettings(updated)
            showMessage("$successText (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.saveDeliverySettings(updated)
                .onSuccess { showMessage(successText) }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to update Order GST", true) }
        }
    }

    fun adminSetDefaultPackagingCharge(amountInr: Double) {
        if (!_isAdminSession.value) return
        val sanitized = kotlin.math.round(amountInr.coerceIn(0.0, 1000.0) * 100.0) / 100.0
        val updated = deliverySettings.value.copy(defaultPackagingCharge = sanitized)
        val formatted = String.format(java.util.Locale.US, "₹%.2f", sanitized)
        val successText = if (sanitized <= 0.0) {
            "Default Packaging Charges set to ₹0.00 (Free unless shop sets its own)!"
        } else {
            "Default Packaging Charges set to $formatted per delivery order!"
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveDeliverySettings(updated)
            showMessage("$successText (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.saveDeliverySettings(updated)
                .onSuccess { showMessage(successText) }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to update Packaging Charges", true) }
        }
    }

    fun adminSetVendorPackagingCharge(vendor: Vendor, amountInr: Double) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        val sanitized = kotlin.math.round(amountInr.coerceIn(0.0, 10000.0) * 100.0) / 100.0
        val formatted = String.format(java.util.Locale.US, "₹%.2f", sanitized)
        val successText = if (sanitized <= 0.0) {
            "Cleared custom packaging charges for ${vendor.shopName} (uses default)!"
        } else {
            "Packaging Charges set to $formatted for ${vendor.shopName}!"
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateVendor(
                vendorId = vendor.id,
                transform = { it.copy(packagingFee = sanitized) },
                logType = "PACKAGING_UPDATED",
                logSummary = "Set packaging charges for ${vendor.shopName} to $formatted"
            )
            showMessage("$successText (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.updateVendorPackagingFee(vendor.id, sanitized)
                .onSuccess { showMessage(successText) }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to update Packaging Charges", true) }
        }
    }

    fun vendorSetPackagingCharge(vendor: Vendor, amountInr: Double) {
        val sanitized = kotlin.math.round(amountInr.coerceIn(0.0, 10000.0) * 100.0) / 100.0
        val formatted = String.format(java.util.Locale.US, "₹%.2f", sanitized)
        val successText = if (sanitized <= 0.0) {
            "Packaging Charges turned OFF (₹0.00) for ${vendor.shopName}!"
        } else {
            "Packaging Charges updated to $formatted for ${vendor.shopName}!"
        }
        if (demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_VENDORS)) {
            demoAdminStore.updateVendor(
                vendorId = vendor.id,
                transform = { it.copy(packagingFee = sanitized) },
                logType = "PACKAGING_UPDATED",
                logSummary = "Vendor updated packaging charges for ${vendor.shopName} to $formatted"
            )
        }
        viewModelScope.launch {
            repository.updateVendorPackagingFee(vendor.id, sanitized)
                .onSuccess { showMessage(successText) }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save Packaging Charges", true) }
        }
    }

    fun adminSaveCustomerFilterConfig(config: CustomerFilterConfig) {
        if (!_isAdminSession.value) return
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveCustomerFilterConfig(config)
            showMessage("Customer filter options updated live in app!")
            return
        }
        viewModelScope.launch {
            repository.saveCustomerFilterConfig(config)
                .onSuccess { showMessage("Customer filter options updated live!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save customer filters", true) }
        }
    }

    fun adminSaveGooglePayConfig(settings: GooglePayConfigSettings) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveGooglePayConfigSettings(settings)
            showMessage("Google Pay integration settings saved live in app!")
            return
        }
        viewModelScope.launch {
            repository.saveGooglePayConfigSettings(settings)
                .onSuccess { showMessage("Google Pay integration settings saved!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save Google Pay settings", true) }
        }
    }

    fun adminUpdatePartnerFull(
        partner: Account,
        fullName: String,
        phone: String,
        pinCode: String,
        vehicleType: String,
        vehicleNumber: String,
        preferredZonePin: String,
        shiftPreference: String,
        payoutUpiOrBank: String,
        commissionRate: Double,
        walletBalance: Double,
        codFloatBalance: Double,
        rating: Double,
        totalDeliveries: Int,
        approved: Boolean,
        blocked: Boolean,
        kycIdVerified: Boolean,
        kycLicenseVerified: Boolean,
        kycBankVerified: Boolean
    ) {
        if (!FormatUtils.isValidIndianPin(pinCode)) return showMessage("Enter valid 6-digit PIN", true)
        if (_isDemoAdminMode.value) {
            demoAdminStore.accounts.update { list ->
                list.map { a ->
                    if (a.id == partner.id) {
                        a.copy(
                            fullName = fullName.trim(),
                            phone = phone.trim(),
                            whatsappNumber = phone.trim(),
                            pinCode = pinCode.trim(),
                            vehicleType = vehicleType,
                            vehicleNumber = vehicleNumber,
                            preferredZonePin = preferredZonePin,
                            shiftPreference = shiftPreference,
                            payoutUpiOrBank = payoutUpiOrBank,
                            partnerCommissionRate = commissionRate,
                            walletBalance = walletBalance,
                            codFloatBalance = codFloatBalance,
                            rating = rating,
                            totalDeliveries = totalDeliveries,
                            approved = approved,
                            blocked = blocked,
                            kycIdVerified = kycIdVerified,
                            kycLicenseVerified = kycLicenseVerified,
                            kycBankVerified = kycBankVerified
                        )
                    } else a
                }
            }
            demoAdminStore.markScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS)
            showMessage("Delivery Partner '${fullName.trim()}' updated! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdatePartnerFull(
                partner = partner,
                fullName = fullName,
                phone = phone,
                pinCode = pinCode,
                vehicleType = vehicleType,
                vehicleNumber = vehicleNumber,
                preferredZonePin = preferredZonePin,
                shiftPreference = shiftPreference,
                payoutUpiOrBank = payoutUpiOrBank,
                commissionRate = commissionRate,
                walletBalance = walletBalance,
                codFloatBalance = codFloatBalance,
                rating = rating,
                totalDeliveries = totalDeliveries,
                approved = approved,
                blocked = blocked,
                kycIdVerified = kycIdVerified,
                kycLicenseVerified = kycLicenseVerified,
                kycBankVerified = kycBankVerified
            ).onSuccess { showMessage("Delivery Partner '${fullName.trim()}' updated!") }
                .onFailure { showMessage(it.localizedMessage ?: "Partner update failed", true) }
        }
    }

    fun adminManualAssignPartner(order: Order, partnerAccount: Account) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.assignPartnerToOrder(order, partnerAccount)
            showMessage("Assigned Order #${order.id.takeLast(6)} to ${partnerAccount.fullName}! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminManualAssignPartner(
                order = order,
                partnerAccount = partnerAccount,
                engine = commissionEngineSettings.value
            ).onSuccess { showMessage("Assigned Order #${order.id.takeLast(6)} to ${partnerAccount.fullName}!") }
                .onFailure { showMessage(it.localizedMessage ?: "Manual assignment failed", true) }
        }
    }

    fun adminSaveCommissionEngine(settings: CommissionEngineSettings) {
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveCommissionEngineSettings(settings)
            showMessage("Commission & payout engine rules saved live in app!")
            return
        }
        viewModelScope.launch {
            repository.saveCommissionEngineSettings(settings)
                .onSuccess { showMessage("Commission & payout engine rules saved!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save commission engine", true) }
        }
    }

    fun adminSavePartnerPayoutSettings(settings: PartnerPayoutSettings) {
        if (settings.baseDeliveryAmount < 0.0 || settings.perKmRate < 0.0 || settings.baseDistanceThresholdKm < 0.0) {
            return showMessage("Base pay, threshold km, and per-km rate must be non-negative.", true)
        }
        if (settings.partnerCommissionEnabled) {
            if (settings.partnerCommissionType == "PERCENTAGE" && settings.partnerCommissionValue !in 0.0..60.0) {
                return showMessage("Percentage commission must be between 0% and 60%.", true)
            }
            if (settings.partnerCommissionType == "FLAT" && settings.partnerCommissionValue < 0.0) {
                return showMessage("Flat commission must be non-negative.", true)
            }
        }
        if (settings.surgeEnabled && settings.surgeMultiplier < 1.0) {
            return showMessage("Surge multiplier must be at least 1.0x.", true)
        }
        if (settings.tipPassThroughPercent !in 0.0..100.0) {
            return showMessage("Tip pass-through percentage must be between 0% and 100%.", true)
        }
        if (_isDemoAdminMode.value) {
            demoAdminStore.savePartnerPayoutSettings(settings)
            showMessage("Partner Payout & Commission settings saved live in app!")
            return
        }
        viewModelScope.launch {
            repository.savePartnerPayoutSettings(settings)
                .onSuccess { showMessage("Partner Payout & Commission settings saved! Applies to new orders only.") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save partner payout settings", true) }
        }
    }

    fun adminSettlePartnerCod(partnerAccount: Account, amountSettled: Double, note: String) {
        if (amountSettled <= 0.0) return showMessage("Enter valid settlement amount", true)
        if (_isDemoAdminMode.value) {
            demoAdminStore.settlePartnerCod(partnerAccount, amountSettled, note)
            showMessage("COD cash float settled for ${partnerAccount.fullName} (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminSettlePartnerCodFloat(partnerAccount, amountSettled, note)
                .onSuccess { showMessage("COD cash float settled for ${partnerAccount.fullName}") }
                .onFailure { showMessage(it.localizedMessage ?: "COD settlement failed", true) }
        }
    }

    fun adminRecordAdjustment(
        targetAccount: Account,
        orderId: String?,
        type: String,
        direction: String,
        amount: Double,
        description: String
    ) {
        if (amount <= 0.0) return showMessage("Enter valid adjustment amount", true)
        if (_isDemoAdminMode.value) {
            demoAdminStore.recordAdjustment(targetAccount, type, amount, direction, description)
            showMessage("Ledger adjustment recorded for ${targetAccount.fullName} (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminRecordAdjustmentOrClawback(targetAccount, orderId, type, direction, amount, description)
                .onSuccess { showMessage("Ledger adjustment recorded for ${targetAccount.fullName}") }
                .onFailure { showMessage(it.localizedMessage ?: "Adjustment failed", true) }
        }
    }

    fun adminChangePassword(oldPassword: String, newPassword: String, confirmNewPassword: String) {
        if (_isDemoAdminMode.value) {
            return showMessage("Demo Admin password is fixed for Play Store review and cannot be changed.", true)
        }
        if (newPassword.length < 6) return showMessage("New password must be at least 6 characters", true)
        if (newPassword != confirmNewPassword) return showMessage("New passwords entered twice do not match", true)
        viewModelScope.launch {
            repository.changeAdminPassword(oldPassword, newPassword)
                .onSuccess { showMessage("Admin password updated successfully!") }
                .onFailure { showMessage(it.localizedMessage ?: "Password change failed", true) }
        }
    }

    // --- ADMIN VENDOR GOVERNANCE & AUDIT ACTIONS ---
    fun adminApproveVendorApplication(vendor: Vendor) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateVendor(
                vendorId = vendor.id,
                transform = { it.copy(vendorStatus = "ACTIVE", approved = true, blocked = false, rejectionReason = null) },
                logType = "VENDOR_APPROVED",
                logSummary = "Approved vendor application for ${vendor.shopName}"
            )
            showMessage("${vendor.shopName} approved & activated! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateVendorGovernance(
                vendor = vendor,
                vendorStatus = "ACTIVE",
                approved = true,
                blocked = false,
                fssaiVerified = vendor.fssaiVerified,
                complianceNotes = vendor.complianceNotes,
                adminStatusOverride = vendor.adminStatusOverride,
                requireMenuApproval = vendor.requireMenuApproval,
                rejectionReason = null,
                actionType = "VENDOR_APPROVED",
                auditSummary = "Approved vendor application for ${vendor.shopName}"
            ).onSuccess { showMessage("${vendor.shopName} approved & activated!") }
                .onFailure { showMessage(it.localizedMessage ?: "Approval failed", true) }
        }
    }

    fun adminRejectVendorApplication(vendor: Vendor, reason: String) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        val cleanReason = reason.trim().ifBlank { "Compliance or eligibility criteria not met" }
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateVendor(
                vendorId = vendor.id,
                transform = {
                    it.copy(
                        vendorStatus = "REJECTED",
                        approved = false,
                        blocked = false,
                        fssaiVerified = false,
                        adminStatusOverride = "NONE",
                        rejectionReason = cleanReason
                    )
                },
                logType = "VENDOR_REJECTED",
                logSummary = "Rejected vendor application for ${vendor.shopName}"
            )
            showMessage("${vendor.shopName} application rejected. (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateVendorGovernance(
                vendor = vendor,
                vendorStatus = "REJECTED",
                approved = false,
                blocked = false,
                fssaiVerified = false,
                complianceNotes = vendor.complianceNotes,
                adminStatusOverride = "NONE",
                requireMenuApproval = vendor.requireMenuApproval,
                rejectionReason = cleanReason,
                actionType = "VENDOR_REJECTED",
                auditSummary = "Rejected vendor application for ${vendor.shopName}",
                auditDetails = cleanReason
            ).onSuccess { showMessage("${vendor.shopName} application rejected.") }
                .onFailure { showMessage(it.localizedMessage ?: "Rejection failed", true) }
        }
    }

    fun adminSuspendOrReactivateVendor(vendor: Vendor, suspend: Boolean, note: String? = null) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateVendor(
                vendorId = vendor.id,
                transform = {
                    it.copy(
                        vendorStatus = if (suspend) "SUSPENDED" else "ACTIVE",
                        approved = !suspend,
                        blocked = suspend,
                        adminStatusOverride = "NONE",
                        complianceNotes = note?.takeIf { n -> n.isNotBlank() } ?: it.complianceNotes
                    )
                },
                logType = if (suspend) "VENDOR_SUSPENDED" else "VENDOR_REACTIVATED",
                logSummary = if (suspend) "Suspended store ${vendor.shopName}" else "Re-activated store ${vendor.shopName}"
            )
            showMessage(if (suspend) "${vendor.shopName} suspended. (Live in App)" else "${vendor.shopName} re-activated! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateVendorGovernance(
                vendor = vendor,
                vendorStatus = if (suspend) "SUSPENDED" else "ACTIVE",
                approved = !suspend,
                blocked = suspend,
                fssaiVerified = vendor.fssaiVerified,
                complianceNotes = note?.takeIf { it.isNotBlank() } ?: vendor.complianceNotes,
                adminStatusOverride = "NONE",
                requireMenuApproval = vendor.requireMenuApproval,
                rejectionReason = null,
                actionType = if (suspend) "VENDOR_SUSPENDED" else "VENDOR_REACTIVATED",
                auditSummary = if (suspend) "Suspended store ${vendor.shopName}" else "Re-activated store ${vendor.shopName}",
                auditDetails = note?.trim()?.takeIf { it.isNotBlank() }
            ).onSuccess { showMessage(if (suspend) "${vendor.shopName} suspended." else "${vendor.shopName} re-activated!") }
                .onFailure { showMessage(it.localizedMessage ?: "Action failed", true) }
        }
    }

    fun adminVerifyVendorCompliance(vendor: Vendor, verified: Boolean, notes: String) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateVendor(
                vendorId = vendor.id,
                transform = { it.copy(fssaiVerified = verified, complianceNotes = notes.trim()) },
                logType = "COMPLIANCE_VERIFIED",
                logSummary = if (verified) "Verified FSSAI & KYC compliance for ${vendor.shopName}" else "Marked compliance unverified for ${vendor.shopName}"
            )
            showMessage(if (verified) "Compliance verified for ${vendor.shopName}! (Live in App)" else "Compliance verification revoked. (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateVendorGovernance(
                vendor = vendor,
                vendorStatus = vendor.effectiveLifecycleStatus(),
                approved = vendor.approved,
                blocked = vendor.blocked,
                fssaiVerified = verified,
                complianceNotes = notes,
                adminStatusOverride = vendor.adminStatusOverride,
                requireMenuApproval = vendor.requireMenuApproval,
                rejectionReason = vendor.rejectionReason,
                actionType = "COMPLIANCE_VERIFIED",
                auditSummary = if (verified) "Verified FSSAI & KYC compliance for ${vendor.shopName}" else "Marked compliance unverified for ${vendor.shopName}",
                auditDetails = "FSSAI: ${vendor.fssaiLicenseNumber ?: "N/A"} | Notes: ${notes.trim()}"
            ).onSuccess { showMessage(if (verified) "Compliance verified for ${vendor.shopName}!" else "Compliance verification revoked.") }
                .onFailure { showMessage(it.localizedMessage ?: "Compliance update failed", true) }
        }
    }

    fun adminSetVendorMenuApprovalRequired(vendor: Vendor, required: Boolean) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateVendor(
                vendorId = vendor.id,
                transform = { it.copy(requireMenuApproval = required) },
                logType = "MENU_POLICY_UPDATED",
                logSummary = "${if (required) "Enabled" else "Disabled"} Admin menu/price approval for ${vendor.shopName}"
            )
            showMessage("Menu approval policy updated for ${vendor.shopName} (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminUpdateVendorGovernance(
                vendor = vendor,
                vendorStatus = vendor.effectiveLifecycleStatus(),
                approved = vendor.approved,
                blocked = vendor.blocked,
                fssaiVerified = vendor.fssaiVerified,
                complianceNotes = vendor.complianceNotes,
                adminStatusOverride = vendor.adminStatusOverride,
                requireMenuApproval = required,
                rejectionReason = vendor.rejectionReason,
                actionType = "MENU_POLICY_UPDATED",
                auditSummary = "${if (required) "Enabled" else "Disabled"} Admin menu/price approval requirement for ${vendor.shopName}"
            ).onSuccess { showMessage("Menu approval policy updated for ${vendor.shopName}") }
                .onFailure { showMessage(it.localizedMessage ?: "Policy update failed", true) }
        }
    }

    fun adminReviewMenuChange(product: Product, approve: Boolean, note: String? = null) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        if (_isDemoAdminMode.value) {
            demoAdminStore.updateProduct(product.id) { p ->
                if (approve) {
                    p.copy(
                        name = p.pendingName ?: p.name,
                        price = p.pendingPrice ?: p.price,
                        pendingMenuReview = false,
                        pendingPrice = null,
                        pendingName = null,
                        pendingChangeSummary = null,
                        approved = true
                    )
                } else {
                    p.copy(
                        pendingMenuReview = false,
                        pendingPrice = null,
                        pendingName = null,
                        pendingChangeSummary = null
                    )
                }
            }
            showMessage(
                if (approve) "Approved menu update for '${product.name}'! (Live in App)"
                else "Rejected menu update for '${product.name}'. (Live in App)"
            )
            return
        }
        viewModelScope.launch {
            repository.adminReviewMenuChange(product, approve, note)
                .onSuccess {
                    showMessage(if (approve) "Approved menu update for '${product.name}'!" else "Rejected menu update for '${product.name}'.")
                }
                .onFailure { showMessage(it.localizedMessage ?: "Menu review failed", true) }
        }
    }

    fun adminRefundOrder(order: Order, reason: String) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        if (_isDemoAdminMode.value) {
            demoAdminStore.refundOrder(order, reason)
            showMessage("Order #${order.id.takeLast(6)} refunded & logged. (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.adminMarkOrderRefunded(order, reason)
                .onSuccess { showMessage("Order #${order.id.takeLast(6)} refunded & logged.") }
                .onFailure { showMessage(it.localizedMessage ?: "Refund failed", true) }
        }
    }

    fun adminSeedStarterCatalog() {
        if (_isDemoAdminMode.value) {
            demoAdminStore.resetToSampleData()
            showMessage("Demo sample dataset refreshed! (Live in App)")
            return
        }
        viewModelScope.launch {
            repository.seedStarterIndianCatalog()
                .onSuccess { showMessage("Starter Indian stores (Food, Bakery, Grocery, Sabzi) added for 400001, 110001 & 560001!") }
                .onFailure { showMessage(it.localizedMessage ?: "Seeding failed", true) }
        }
    }

    // --- ADMIN MULTI-GATEWAY PAYMENT MANAGEMENT & REFUNDS ---

    fun adminSavePaymentGateways(
        publicConfig: PaymentGatewayPublicConfig,
        newRazorpayKeySecret: String,
        newRazorpayWebhookSecret: String,
        newPaytmMerchantKey: String,
        newPaytmWebhookSecret: String,
        newPaymentVaultSecret: String = ""
    ) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        val trimmedBackend = publicConfig.paymentBackendBaseUrl.trim()
        if (trimmedBackend.isNotBlank() && !PaymentSignatureVerifier.isSafeHttpsBackendUrl(trimmedBackend)) {
            return showMessage("Payment Backend URL must be a valid public HTTPS URL (no localhost or private IPs).", true)
        }
        val trimmedVaultSecret = newPaymentVaultSecret.trim()
        if (trimmedVaultSecret.isNotBlank() && trimmedVaultSecret.length < 8) {
            return showMessage("PAYMENT_VAULT_SECRET must be at least 8 characters long.", true)
        }
        if (publicConfig.razorpayEnabled && publicConfig.razorpayKeyId.trim().isBlank()) {
            return showMessage("Enter Razorpay Key ID before activating Razorpay.", true)
        }
        if (publicConfig.paytmEnabled && publicConfig.paytmMerchantId.trim().isBlank()) {
            return showMessage("Enter Paytm Merchant ID (MID) before activating Paytm.", true)
        }

        val currentVault = adminPaymentGatewaySecrets.value
        val previousPassphrase = resolveActivePaymentVaultSecret()
        val effectivePassphrase = if (trimmedVaultSecret.isNotBlank()) trimmedVaultSecret else previousPassphrase
        val vaultKeyRotated = trimmedVaultSecret.isNotBlank()

        fun encryptOrRotate(newRaw: String, existingEnc: String, existingMask: String): Pair<String, String> {
            val cleanRaw = newRaw.trim()
            return when {
                cleanRaw.isNotBlank() -> {
                    PaymentCredentialCipher.encrypt(cleanRaw, effectivePassphrase) to
                        PaymentCredentialCipher.maskSecret(cleanRaw)
                }
                vaultKeyRotated && existingEnc.isNotBlank() -> {
                    PaymentCredentialCipher.reEncrypt(existingEnc, previousPassphrase, effectivePassphrase) to existingMask
                }
                else -> existingEnc to existingMask
            }
        }

        val nextVault = runCatching {
            val (rzpSecretEnc, rzpSecretMask) = encryptOrRotate(
                newRazorpayKeySecret,
                currentVault.razorpayKeySecretEnc,
                currentVault.razorpayKeySecretMask
            )
            val (rzpWhEnc, rzpWhMask) = encryptOrRotate(
                newRazorpayWebhookSecret,
                currentVault.razorpayWebhookSecretEnc,
                currentVault.razorpayWebhookSecretMask
            )
            val (ptmKeyEnc, ptmKeyMask) = encryptOrRotate(
                newPaytmMerchantKey,
                currentVault.paytmMerchantKeyEnc,
                currentVault.paytmMerchantKeyMask
            )
            val (ptmWhEnc, ptmWhMask) = encryptOrRotate(
                newPaytmWebhookSecret,
                currentVault.paytmWebhookSecretEnc,
                currentVault.paytmWebhookSecretMask
            )
            PaymentGatewaySecretVault(
                razorpayKeySecretEnc = rzpSecretEnc,
                razorpayKeySecretMask = rzpSecretMask,
                razorpayWebhookSecretEnc = rzpWhEnc,
                razorpayWebhookSecretMask = rzpWhMask,
                paytmMerchantKeyEnc = ptmKeyEnc,
                paytmMerchantKeyMask = ptmKeyMask,
                paytmWebhookSecretEnc = ptmWhEnc,
                paytmWebhookSecretMask = ptmWhMask,
                encryptionVersion = "AES-256-GCM-v1"
            )
        }.getOrElse { err ->
            return showMessage("Credential encryption failed: ${err.localizedMessage}", true)
        }

        if (_isDemoAdminMode.value) {
            if (vaultKeyRotated) {
                demoAdminStore.paymentVaultSecretMask.value = PaymentCredentialCipher.maskSecret(trimmedVaultSecret)
            }
            demoAdminStore.savePaymentGateways(publicConfig, nextVault)
            showMessage(
                if (vaultKeyRotated) "PAYMENT_VAULT_SECRET & Payment Gateways saved! (Live in App)"
                else "Payment Gateway settings & encrypted secrets saved! (Live in App)"
            )
            return
        }

        viewModelScope.launch {
            repository.savePaymentGatewayConfigAndVault(publicConfig, nextVault)
                .onSuccess {
                    if (vaultKeyRotated) {
                        runCatching {
                            sessionStore?.savePaymentVaultSecret(trimmedVaultSecret)
                            _adminVaultSecretMask.value = PaymentCredentialCipher.maskSecret(trimmedVaultSecret)
                        }
                    }
                    showMessage(
                        if (vaultKeyRotated) "PAYMENT_VAULT_SECRET saved in Android Keystore & gateway keys encrypted!"
                        else "Payment Gateways updated & API secrets encrypted in vault!"
                    )
                }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save payment gateways", true) }
        }
    }

    fun adminUpdatePaymentVaultSecret(newPaymentVaultSecret: String) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        val trimmedVaultSecret = newPaymentVaultSecret.trim()
        if (trimmedVaultSecret.length < 8) {
            return showMessage("PAYMENT_VAULT_SECRET must be at least 8 characters long.", true)
        }

        val currentVault = adminPaymentGatewaySecrets.value
        val previousPassphrase = resolveActivePaymentVaultSecret()
        var unrotatedCount = 0

        fun rotateCiphertext(existingEnc: String): String {
            val clean = existingEnc.trim()
            if (clean.isBlank()) return ""
            val rotated = PaymentCredentialCipher.reEncrypt(clean, previousPassphrase, trimmedVaultSecret)
            if (rotated == clean) unrotatedCount++
            return rotated
        }

        val nextVault = runCatching {
            currentVault.copy(
                razorpayKeySecretEnc = rotateCiphertext(currentVault.razorpayKeySecretEnc),
                razorpayWebhookSecretEnc = rotateCiphertext(currentVault.razorpayWebhookSecretEnc),
                paytmMerchantKeyEnc = rotateCiphertext(currentVault.paytmMerchantKeyEnc),
                paytmWebhookSecretEnc = rotateCiphertext(currentVault.paytmWebhookSecretEnc),
                encryptionVersion = "AES-256-GCM-v1"
            )
        }.getOrElse { err ->
            return showMessage("Vault key rotation failed: ${err.localizedMessage}", true)
        }

        val nextMask = PaymentCredentialCipher.maskSecret(trimmedVaultSecret)

        if (_isDemoAdminMode.value) {
            demoAdminStore.paymentVaultSecretMask.value = nextMask
            demoAdminStore.paymentGatewaySecretVault.value = nextVault
            showMessage("Live PAYMENT_VAULT_SECRET updated! (Live in App)")
            return
        }

        if (!currentVault.hasAnySavedSecrets()) {
            runCatching {
                sessionStore?.savePaymentVaultSecret(trimmedVaultSecret)
                _adminVaultSecretMask.value = nextMask
            }.onSuccess {
                showMessage("Live PAYMENT_VAULT_SECRET saved in hardware Android Keystore! Enter Razorpay/Paytm secrets below whenever ready.")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Failed to store vault key in Keystore", true)
            }
            return
        }

        viewModelScope.launch {
            repository.savePaymentGatewaySecretVaultOnly(nextVault)
                .onSuccess {
                    runCatching {
                        sessionStore?.savePaymentVaultSecret(trimmedVaultSecret)
                        _adminVaultSecretMask.value = nextMask
                    }
                    if (unrotatedCount > 0) {
                        showMessage("Live PAYMENT_VAULT_SECRET saved on this device! Re-enter your Razorpay/Paytm secrets once below to re-encrypt them under the new key.")
                    } else {
                        showMessage("Live PAYMENT_VAULT_SECRET updated & existing gateway keys re-encrypted for your live payment server!")
                    }
                }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to update live vault key", true) }
        }
    }

    fun adminClearPaymentVaultSecret() {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        if (_isDemoAdminMode.value) {
            demoAdminStore.paymentVaultSecretMask.value = ""
            showMessage("Cleared Demo PAYMENT_VAULT_SECRET.")
            return
        }
        sessionStore?.savePaymentVaultSecret("")
        _adminVaultSecretMask.value = ""
        showMessage("Cleared Admin PAYMENT_VAULT_SECRET from this device. You can set a new live key here anytime.")
    }

    fun adminInitiateGatewayRefund(
        log: PaymentTransactionLog,
        amountInr: Double,
        reason: String
    ) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        if (amountInr <= 0.0 || amountInr > log.amount + 0.01) {
            return showMessage("Refund amount must be between ₹1 and ${FormatUtils.inr(log.amount)}", true)
        }
        if (log.status !in listOf("CAPTURED", "PARTIAL_REFUND")) {
            return showMessage("Only captured payments can be refunded.", true)
        }

        if (_isDemoAdminMode.value) {
            demoAdminStore.processDemoGatewayRefund(log, amountInr, reason)
            showMessage("Refunded ${FormatUtils.inr(amountInr)} via ${log.gateway}! (Live in App)")
            return
        }

        val gwCfg = paymentGatewayConfig.value
        if (!gwCfg.hasValidBackendUrl()) {
            return showMessage("Configure the HTTPS Payment Backend URL first to dispatch live/sandbox gateway refunds.", true)
        }

        viewModelScope.launch {
            val adminToken = repository.getCurrentFirebaseIdToken()
            if (adminToken.isNullOrBlank()) {
                return@launch showMessage("Admin Google session token missing. Please re-sign in to refund.", true)
            }
            val provider = PaymentGatewayProvider.fromCode(log.gateway)
            val refundResp = paymentGatewayClient.initiateRefund(
                backendBaseUrl = gwCfg.paymentBackendBaseUrl,
                orderId = log.orderId,
                paymentLogId = log.id,
                gateway = provider,
                gatewayPaymentId = log.gatewayPaymentId,
                gatewayOrderId = log.gatewayOrderId,
                amountInr = amountInr,
                reason = reason,
                adminIdToken = adminToken
            ).getOrElse { err ->
                return@launch showMessage(err.localizedMessage ?: "Gateway refund API call failed", true)
            }

            if (!refundResp.success) {
                return@launch showMessage(refundResp.message.ifBlank { "Gateway rejected refund request." }, true)
            }

            repository.recordAdminGatewayRefund(
                log = log,
                refundId = refundResp.refundId.ifBlank { "rfnd_${System.currentTimeMillis()}" },
                refundAmount = refundResp.refundedAmount,
                reason = reason
            ).onSuccess {
                showMessage("Refund ${refundResp.refundId} processed (${FormatUtils.inr(refundResp.refundedAmount)})!")
            }.onFailure { err ->
                showMessage(err.localizedMessage ?: "Refund sent to gateway, but failed to update Firestore log", true)
            }
        }
    }

    fun saveAppReleaseConfig(config: AppReleaseConfig) {
        if (!_isAdminSession.value) return showMessage("Admin privilege required", true)
        if (config.minSupportedVersionCode < 1 || config.latestVersionCode < config.minSupportedVersionCode) {
            return showMessage("Latest version code must be greater than or equal to minimum supported version code.", true)
        }
        val cleanPkg = config.playStorePackageName.trim().ifBlank { BuildConfig.APPLICATION_ID }
        if (!Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$").matches(cleanPkg)) {
            return showMessage("Enter a valid Google Play application package ID.", true)
        }
        val normalized = config.copy(
            playStorePackageName = cleanPkg,
            recommendedUpdateMode = config.recommendedUpdateMode.trim().uppercase()
                .takeIf { it in listOf("NONE", "FLEXIBLE", "IMMEDIATE") } ?: "FLEXIBLE"
        )
        if (_isDemoAdminMode.value) {
            demoAdminStore.saveAppReleaseConfig(normalized)
            showMessage("Release policy (v${normalized.minSupportedVersionCode}–v${normalized.latestVersionCode}, ${normalized.recommendedUpdateMode}) applied to live update checker!")
            return
        }
        viewModelScope.launch {
            val actor = activeAccount.value?.fullName?.ifBlank { "Admin" } ?: "Admin"
            repository.saveAppReleaseConfig(normalized, actorName = actor)
                .onSuccess {
                    showMessage(
                        if (normalized.maintenanceMode) {
                            "Maintenance Mode enabled & broadcast to all devices!"
                        } else {
                            "Play release policy (v${normalized.minSupportedVersionCode}–v${normalized.latestVersionCode}) synced to all devices!"
                        }
                    )
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Failed to save app release policy", true)
                }
        }
    }

    fun syncLiveReleaseFromCloud() {
        val liveRelease = liveCloudReleaseConfig.value
        if (_isDemoAdminMode.value) {
            demoAdminStore.appReleaseConfig.value = liveRelease
            syncLiveCloudDataIntoPlayReview(silent = true)
        }
        showMessage(
            "Checked live Cloud release (v${liveRelease.minSupportedVersionCode}–v${liveRelease.latestVersionCode}, ${liveRelease.recommendedUpdateMode}) & Google Play update status."
        )
    }

    fun syncLiveCloudDataIntoPlayReview(
        silent: Boolean = false,
        resetLocalOverrides: Boolean = false
    ) {
        if (!_isDemoAdminMode.value && !resetLocalOverrides) return
        if (resetLocalOverrides) {
            demoAdminStore.clearEditedScopes()
        }
        viewModelScope.launch {
            var syncedCount = 0
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_APP_RELEASE)) {
                runCatching { repository.observeAppReleaseConfig().first() }.onSuccess { cfg ->
                    demoAdminStore.appReleaseConfig.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_DELIVERY_SETTINGS)) {
                runCatching { repository.observeDeliverySettings().first() }.onSuccess { cfg ->
                    demoAdminStore.deliverySettings.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_LEGAL)) {
                runCatching { repository.observeLegalSettings().first() }.onSuccess { cfg ->
                    demoAdminStore.legalSettings.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_CANCELLATION_POLICY)) {
                runCatching { repository.observeCancellationFeePolicy().first() }.onSuccess { cfg ->
                    demoAdminStore.cancellationFeePolicy.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_REFER_EARN)) {
                runCatching { repository.observeReferEarnSettings().first() }.onSuccess { cfg ->
                    demoAdminStore.referEarnSettings.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_CUSTOMER_FILTERS)) {
                runCatching { repository.observeCustomerFilterConfig().first() }.onSuccess { cfg ->
                    demoAdminStore.customerFilterConfig.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_PAYMENT_GATEWAYS)) {
                runCatching { repository.observePaymentGatewayPublicConfig().first() }.onSuccess { cfg ->
                    demoAdminStore.paymentGatewayPublicConfig.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_COMMISSION_ENGINE)) {
                runCatching { repository.observeCommissionEngineSettings().first() }.onSuccess { cfg ->
                    demoAdminStore.commissionEngineSettings.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_PARTNER_PAYOUT)) {
                runCatching { repository.observePartnerPayoutSettings().first() }.onSuccess { cfg ->
                    demoAdminStore.partnerPayoutSettings.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_VENDOR_COMMISSION)) {
                runCatching { repository.observeVendorCommissionConfig().first() }.onSuccess { cfg ->
                    demoAdminStore.vendorCommissionConfig.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_MAPS_CONFIG)) {
                runCatching { repository.observeMapsConfigSettings().first() }.onSuccess { cfg ->
                    demoAdminStore.mapsConfigSettings.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_GOOGLE_PAY)) {
                runCatching { repository.observeGooglePayConfigSettings().first() }.onSuccess { cfg ->
                    demoAdminStore.googlePayConfigSettings.value = cfg
                    syncedCount++
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_VENDORS)) {
                runCatching { repository.observeApprovedVendors().first() }.onSuccess { liveVendors ->
                    if (liveVendors.isNotEmpty()) {
                        demoAdminStore.vendors.value = liveVendors
                        syncedCount++
                    }
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_PRODUCTS)) {
                runCatching { repository.observeApprovedProducts().first() }.onSuccess { liveProducts ->
                    if (liveProducts.isNotEmpty()) {
                        demoAdminStore.products.value = liveProducts
                        syncedCount++
                    }
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_CATEGORIES)) {
                runCatching { repository.observeActiveCatalogCategories().first() }.onSuccess { liveCategories ->
                    if (liveCategories.isNotEmpty()) {
                        demoAdminStore.categories.value = liveCategories
                        syncedCount++
                    }
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_SUBCATEGORIES)) {
                runCatching { repository.observeActiveCatalogSubCategories().first() }.onSuccess { liveSubs ->
                    if (liveSubs.isNotEmpty()) {
                        demoAdminStore.subCategories.value = liveSubs
                        syncedCount++
                    }
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_BANNERS)) {
                runCatching { repository.observeActiveAppBanners().first() }.onSuccess { liveBanners ->
                    if (liveBanners.isNotEmpty()) {
                        demoAdminStore.banners.value = liveBanners
                        syncedCount++
                    }
                }
            }
            if (resetLocalOverrides || !demoAdminStore.isScopeEdited(DemoAdminStore.SCOPE_COUPONS)) {
                runCatching { repository.observeActiveCoupons().first() }.onSuccess { liveCoupons ->
                    if (liveCoupons.isNotEmpty()) {
                        demoAdminStore.coupons.value = liveCoupons
                        syncedCount++
                    }
                }
            }
            runCatching { repository.observeGlobalSyncEventHistory().first() }.onSuccess { events ->
                if (events.isNotEmpty()) {
                    demoAdminStore.syncEvents.value = events
                    syncedCount++
                }
            }
            if (!silent) {
                showMessage(
                    if (resetLocalOverrides) {
                        "Reset local Play Review overrides & synced $syncedCount live Cloud Firestore streams."
                    } else {
                        "Synced $syncedCount live Cloud Firestore streams into Play Review Admin (keeping your active updates)."
                    }
                )
            }
        }
    }

    fun addAuthorizedReviewAdmin(email: String, label: String) {
        if (!_isAdminSession.value || _isDemoAdminMode.value) {
            showMessage("Sign in with a Primary Admin Google account to manage Play Review live cloud access.", true)
            return
        }
        viewModelScope.launch {
            repository.addAuthorizedReviewAdmin(email, label)
                .onSuccess { normalized ->
                    showMessage("Authorized $normalized for full Live Cloud Admin Sync!")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Failed to authorize Play reviewer email.", true)
                }
        }
    }

    fun removeAuthorizedReviewAdmin(emailKey: String) {
        if (!_isAdminSession.value || _isDemoAdminMode.value) {
            showMessage("Sign in with a Primary Admin Google account to revoke Play Review live cloud access.", true)
            return
        }
        viewModelScope.launch {
            repository.removeAuthorizedReviewAdmin(emailKey)
                .onSuccess {
                    showMessage("Revoked Live Cloud Admin Sync for $emailKey immediately.")
                }
                .onFailure { err ->
                    showMessage(err.localizedMessage ?: "Failed to revoke Play reviewer access.", true)
                }
        }
    }

    companion object {
        private const val TAG = "EmoKartVM"
    }
}
