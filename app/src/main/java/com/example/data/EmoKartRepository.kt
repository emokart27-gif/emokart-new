package com.example.data

import android.content.Context
import com.example.R
import com.example.model.Account
import com.example.model.AdminAuditLog
import com.example.model.AppBanner
import com.example.model.AppNotification
import com.example.model.AppReleaseConfig
import com.example.model.AuthorizedReviewAdmin
import com.example.model.BannerDisplaySettings
import com.example.model.BannerScrollMode
import com.example.model.Fast2SmsAuthMode
import com.example.model.WhatsAppAuthConfig
import com.example.model.CancellationAbuseEngine
import com.example.model.CancellationFeePolicy
import com.example.model.CancellationLog
import com.example.model.CatalogCategory
import com.example.model.CatalogSubCategory
import com.example.model.CatalogValidationUtils
import com.example.model.ChatMessage
import com.example.model.CommissionAuditLog
import com.example.model.CommissionEngineSettings
import com.example.model.CouponOffer
import com.example.model.CustomerFilterConfig
import com.example.model.CustomerFilterOption
import com.example.model.DeliverySettings
import com.example.model.LedgerTransaction
import com.example.model.LegalSettings
import com.example.model.MapsConfigSettings
import com.example.model.Order
import com.example.model.OrderCancellationOutcome
import com.example.model.OrderChatChannel
import com.example.model.OrderFinancialBreakdown
import com.example.model.PartnerPayoutCalculator
import com.example.model.PartnerPayoutSettings
import com.example.model.PartnerPresence
import com.example.model.Product
import com.example.model.ProductAddon
import com.example.model.Rating
import com.example.model.ReferEarnSettings
import com.example.model.ReferralRecord
import com.example.model.GooglePayConfigSettings
import com.example.model.SupportTicket
import com.example.model.SyncBroadcastEvent
import com.example.model.UpiConfigSettings
import com.example.model.UserNotificationState
import com.example.model.Vendor
import com.example.model.VendorCommissionCalculator
import com.example.model.VendorCommissionConfig
import com.example.model.VendorOrderStateMachine
import com.example.model.WithdrawalRequest
import com.example.notifications.NotificationPopupGuard
import com.example.sync.FirestoreSyncManager
import com.example.payment.GatewayEnvironmentMode
import com.example.payment.GatewayPaymentMethod
import com.example.payment.PaymentGatewayProvider
import com.example.payment.PaymentGatewayPublicConfig
import com.example.payment.PaymentGatewaySecretVault
import com.example.payment.PaymentTransactionLog
import com.example.util.FormatUtils
import com.example.util.GeoUtils
import com.example.util.PartnerPickupMatcher
import com.example.util.PasswordHasher
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import android.util.Log
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.DocumentSnapshot.ServerTimestampBehavior
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Date
import java.util.UUID

class EmoKartRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    init {
        FirestoreSyncManager.configureOfflinePersistence(db)
    }

    @Volatile
    private var activeSessionUid: String = ""

    fun setActiveSessionUid(uid: String) {
        activeSessionUid = uid.trim()
    }

    private fun requireUserId(): String =
        activeSessionUid.ifBlank { auth.currentUser?.uid.orEmpty() }
            .ifBlank { throw IllegalStateException("Please login to your Aaharee account to continue.") }

    private fun requireAdminGoogleUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Admin access requires Google Authentication.")

    private fun newId(prefix: String): String =
        "${prefix}_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    private fun <T> Flow<T>.handleStreamErrors(
        path: String,
        expectedUid: String? = null,
        operationType: OperationType = OperationType.LIST
    ): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val toLog = firestoreError ?: (error as? Exception)
            if (toLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
                handleFirestoreError(toLog, operationType, path)
            }
            throw error
        }

    // --- SETTINGS STREAMS ---
    fun observeLegalSettings(): Flow<LegalSettings> =
        db.collection("app_settings").document("legal")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) LegalSettings()
                else LegalSettings(
                    termsAndConditions = snap.getString("termsAndConditions") ?: LegalSettings.DEFAULT_TERMS,
                    privacyPolicy = snap.getString("privacyPolicy") ?: LegalSettings.DEFAULT_PRIVACY,
                    refundRules = snap.getString("refundRules") ?: LegalSettings.DEFAULT_REFUND
                )
            }
            .handleStreamErrors("app_settings/legal", operationType = OperationType.GET)

    fun observeReferEarnSettings(): Flow<ReferEarnSettings> =
        db.collection("app_settings").document("refer_earn")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) ReferEarnSettings()
                else ReferEarnSettings(
                    referEnabled = snap.getBoolean("referEnabled") ?: true,
                    referrerBonus = snap.getDouble("referrerBonus") ?: 50.0,
                    refereeBonus = snap.getDouble("refereeBonus") ?: 30.0
                )
            }
            .handleStreamErrors("app_settings/refer_earn", operationType = OperationType.GET)

    fun observeMapsConfigSettings(): Flow<MapsConfigSettings> =
        db.collection("app_settings").document("maps_config")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) MapsConfigSettings()
                else MapsConfigSettings(
                    googleMapsApiKey = snap.getString("googleMapsApiKey") ?: "",
                    defaultCommissionPercent = snap.getDouble("defaultCommissionPercent") ?: 12.0
                )
            }
            .handleStreamErrors("app_settings/maps_config", operationType = OperationType.GET)

    fun observeDeliverySettings(): Flow<DeliverySettings> =
        db.collection("app_settings").document("delivery_settings")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) DeliverySettings()
                else DeliverySettings(
                    enableShopWiseMinOrder = snap.getBoolean("enableShopWiseMinOrder") ?: false,
                    globalMinOrderAmount = snap.getDouble("globalMinOrderAmount") ?: 149.0,
                    freeDeliveryAmount = snap.getDouble("freeDeliveryAmount") ?: 499.0,
                    baseDeliveryCharge = snap.getDouble("baseDeliveryCharge") ?: 25.0,
                    perKmCharge = snap.getDouble("perKmCharge") ?: 8.0,
                    deliveryRadiusKm = snap.getDouble("deliveryRadiusKm") ?: 10.0,
                    platformFee = snap.getDouble("platformFee") ?: 5.0,
                    defaultPackagingCharge = (snap.getDouble("defaultPackagingCharge") ?: 0.0).coerceIn(0.0, 1000.0),
                    orderGstPercent = (snap.getDouble("orderGstPercent") ?: 0.0).coerceIn(0.0, 28.0),
                    partnerDispatchRadiusKm = snap.getDouble("partnerDispatchRadiusKm") ?: 5.0,
                    offerTimeoutSeconds = (snap.getLong("offerTimeoutSeconds") ?: 30L).toInt(),
                    codEnabled = snap.getBoolean("codEnabled") ?: true
                )
            }
            .handleStreamErrors("app_settings/delivery_settings", operationType = OperationType.GET)

    fun observeCancellationFeePolicy(): Flow<CancellationFeePolicy> =
        db.collection("app_settings").document("cancellation_policy")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) CancellationFeePolicy()
                else CancellationFeePolicy(
                    enabled = snap.getBoolean("enabled") ?: true,
                    freeBeforeVendorAccept = snap.getBoolean("freeBeforeVendorAccept") ?: true,
                    afterAcceptPercent = (snap.getDouble("afterAcceptPercent") ?: 10.0).coerceIn(0.0, 100.0),
                    afterPreparingPercent = (snap.getDouble("afterPreparingPercent") ?: 50.0).coerceIn(0.0, 100.0),
                    afterReadyOrPickedUpPercent = (snap.getDouble("afterReadyOrPickedUpPercent") ?: 100.0).coerceIn(0.0, 100.0),
                    flatMinimumFee = (snap.getDouble("flatMinimumFee") ?: 20.0).coerceIn(0.0, 500.0),
                    maxPenaltyCap = (snap.getDouble("maxPenaltyCap") ?: 250.0).coerceIn(0.0, 5000.0),
                    notifyVendorOnSuspiciousCancel = snap.getBoolean("notifyVendorOnSuspiciousCancel") ?: true,
                    notifyRiderOnSuspiciousCancel = snap.getBoolean("notifyRiderOnSuspiciousCancel") ?: true
                )
            }
            .handleStreamErrors("app_settings/cancellation_policy", operationType = OperationType.GET)

    fun observeUpiConfigSettings(): Flow<UpiConfigSettings> =
        db.collection("app_settings").document("upi_config")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) UpiConfigSettings()
                else UpiConfigSettings(
                    upiEnabled = snap.getBoolean("upiEnabled") ?: true,
                    merchantUpiId = snap.getString("merchantUpiId") ?: "emokart@okaxis",
                    merchantPayeeName = snap.getString("merchantPayeeName") ?: "Aaharee Marketplace",
                    merchantCode = snap.getString("merchantCode") ?: "5411",
                    transactionNotePrefix = snap.getString("transactionNotePrefix") ?: "Aaharee Order"
                )
            }
            .handleStreamErrors("app_settings/upi_config", operationType = OperationType.GET)

    fun observeGooglePayConfigSettings(): Flow<GooglePayConfigSettings> =
        db.collection("app_settings").document("google_pay_config")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) GooglePayConfigSettings()
                else GooglePayConfigSettings(
                    googlePayEnabled = snap.getBoolean("googlePayEnabled") ?: true,
                    environment = snap.getString("environment")?.uppercase()?.takeIf { it in listOf("TEST", "PRODUCTION") } ?: "TEST",
                    merchantId = snap.getString("merchantId") ?: "",
                    merchantName = snap.getString("merchantName") ?: "Aaharee Marketplace",
                    merchantVpa = snap.getString("merchantVpa") ?: "",
                    gatewayName = snap.getString("gatewayName") ?: "",
                    gatewayMerchantId = snap.getString("gatewayMerchantId") ?: "",
                    merchantCategoryCode = snap.getString("merchantCategoryCode") ?: "5411",
                    transactionNotePrefix = snap.getString("transactionNotePrefix") ?: "Aaharee Order"
                )
            }
            .handleStreamErrors("app_settings/google_pay_config", operationType = OperationType.GET)

    suspend fun getCurrentFirebaseIdToken(): String? = try {
        auth.currentUser?.getIdToken(false)?.await()?.token
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    fun observePaymentGatewayPublicConfig(): Flow<PaymentGatewayPublicConfig> =
        db.collection("app_settings").document("payment_gateways_public")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) PaymentGatewayPublicConfig()
                else {
                    @Suppress("UNCHECKED_CAST")
                    val rzpMethods = (snap.get("razorpayMethods") as? List<*>)
                        ?.mapNotNull { it?.toString()?.trim()?.uppercase()?.takeIf { s -> s.isNotBlank() } }
                        ?.takeIf { it.isNotEmpty() }
                        ?: GatewayPaymentMethod.defaultCodes
                    @Suppress("UNCHECKED_CAST")
                    val ptmMethods = (snap.get("paytmMethods") as? List<*>)
                        ?.mapNotNull { it?.toString()?.trim()?.uppercase()?.takeIf { s -> s.isNotBlank() } }
                        ?.takeIf { it.isNotEmpty() }
                        ?: GatewayPaymentMethod.defaultCodes
                    PaymentGatewayPublicConfig(
                        razorpayEnabled = snap.getBoolean("razorpayEnabled") ?: false,
                        razorpayMode = snap.getString("razorpayMode") ?: GatewayEnvironmentMode.SANDBOX.code,
                        razorpayKeyId = snap.getString("razorpayKeyId") ?: "",
                        razorpayMethods = rzpMethods,
                        paytmEnabled = snap.getBoolean("paytmEnabled") ?: false,
                        paytmMode = snap.getString("paytmMode") ?: GatewayEnvironmentMode.SANDBOX.code,
                        paytmMerchantId = snap.getString("paytmMerchantId") ?: "",
                        paytmWebsite = snap.getString("paytmWebsite") ?: "WEBSTAGING",
                        paytmIndustryType = snap.getString("paytmIndustryType") ?: "Retail",
                        paytmMethods = ptmMethods,
                        primaryGateway = snap.getString("primaryGateway") ?: PaymentGatewayProvider.RAZORPAY.code,
                        allowCustomerChoice = snap.getBoolean("allowCustomerChoice") ?: true,
                        paymentBackendBaseUrl = snap.getString("paymentBackendBaseUrl") ?: "",
                        updatedAt = snap.getTimestamp("updatedAt", ServerTimestampBehavior.ESTIMATE)
                    )
                }
            }
            .handleStreamErrors("app_settings/payment_gateways_public", operationType = OperationType.GET)

    fun observePaymentGatewaySecretVault(): Flow<PaymentGatewaySecretVault> =
        db.collection("admin_gateway_secrets").document("payment_gateways")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) PaymentGatewaySecretVault()
                else PaymentGatewaySecretVault(
                    razorpayKeySecretEnc = snap.getString("razorpayKeySecretEnc") ?: "",
                    razorpayKeySecretMask = snap.getString("razorpayKeySecretMask") ?: "",
                    razorpayWebhookSecretEnc = snap.getString("razorpayWebhookSecretEnc") ?: "",
                    razorpayWebhookSecretMask = snap.getString("razorpayWebhookSecretMask") ?: "",
                    paytmMerchantKeyEnc = snap.getString("paytmMerchantKeyEnc") ?: "",
                    paytmMerchantKeyMask = snap.getString("paytmMerchantKeyMask") ?: "",
                    paytmWebhookSecretEnc = snap.getString("paytmWebhookSecretEnc") ?: "",
                    paytmWebhookSecretMask = snap.getString("paytmWebhookSecretMask") ?: "",
                    encryptionVersion = snap.getString("encryptionVersion") ?: "AES-256-GCM-v1",
                    updatedAt = snap.getTimestamp("updatedAt", ServerTimestampBehavior.ESTIMATE)
                )
            }
            .handleStreamErrors("admin_gateway_secrets/payment_gateways", operationType = OperationType.GET)

    fun observeAllPaymentLogsForAdmin(): Flow<List<PaymentTransactionLog>> =
        db.collection("payment_logs")
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    runCatching {
                        doc.toObject(PaymentTransactionLog::class.java)?.copy(id = doc.id)
                    }.getOrNull()
                }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
            }
            .handleStreamErrors("payment_logs")

    fun observeCommissionEngineSettings(): Flow<CommissionEngineSettings> =
        db.collection("app_settings").document("commission_engine")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) CommissionEngineSettings()
                else CommissionEngineSettings(
                    foodCommissionPercent = snap.getDouble("foodCommissionPercent") ?: 18.0,
                    bakeryCommissionPercent = snap.getDouble("bakeryCommissionPercent") ?: 16.0,
                    groceryCommissionPercent = snap.getDouble("groceryCommissionPercent") ?: 10.0,
                    vegetablesCommissionPercent = snap.getDouble("vegetablesCommissionPercent") ?: 8.0,
                    tieredVolumeDiscountPercent = snap.getDouble("tieredVolumeDiscountPercent") ?: 2.0,
                    excludePackagingFromCommission = snap.getBoolean("excludePackagingFromCommission") ?: true,
                    promoPlatformSharePercent = snap.getDouble("promoPlatformSharePercent") ?: 50.0,
                    riderBasePickupFee = snap.getDouble("riderBasePickupFee") ?: 20.0,
                    riderPerKmRate = snap.getDouble("riderPerKmRate") ?: 8.0,
                    riderWaitingPayPerMin = snap.getDouble("riderWaitingPayPerMin") ?: 1.5,
                    defaultSurgeMultiplier = snap.getDouble("defaultSurgeMultiplier") ?: 1.0,
                    batchOrderBonus = snap.getDouble("batchOrderBonus") ?: 15.0,
                    streakTargetOrders = (snap.getLong("streakTargetOrders") ?: 15L).toInt(),
                    streakBonusAmount = snap.getDouble("streakBonusAmount") ?: 200.0,
                    hourlyGuaranteeAmount = snap.getDouble("hourlyGuaranteeAmount") ?: 120.0,
                    tipPassThroughPercent = snap.getDouble("tipPassThroughPercent") ?: 100.0,
                    codLimitAmount = snap.getDouble("codLimitAmount") ?: 5000.0,
                    gstOnCommissionPercent = snap.getDouble("gstOnCommissionPercent") ?: 18.0,
                    tcsPercent = snap.getDouble("tcsPercent") ?: 1.0,
                    vendorTdsPercent = snap.getDouble("vendorTdsPercent") ?: 1.0,
                    riderTdsPercent = snap.getDouble("riderTdsPercent") ?: 1.0,
                    vendorSettlementCycle = snap.getString("vendorSettlementCycle") ?: "WEEKLY",
                    partnerSettlementCycle = snap.getString("partnerSettlementCycle") ?: "DAILY"
                )
            }
            .handleStreamErrors("app_settings/commission_engine", operationType = OperationType.GET)

    fun observePartnerPayoutSettings(): Flow<PartnerPayoutSettings> =
        db.collection("app_settings").document("partner_payout_config")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) PartnerPayoutSettings()
                else PartnerPayoutSettings(
                    baseDeliveryAmount = snap.getDouble("baseDeliveryAmount") ?: 20.0,
                    baseDistanceThresholdKm = snap.getDouble("baseDistanceThresholdKm") ?: 2.0,
                    perKmRate = snap.getDouble("perKmRate") ?: 8.0,
                    incentivesEnabled = snap.getBoolean("incentivesEnabled") ?: true,
                    dailyTargetOrders = (snap.getLong("dailyTargetOrders") ?: 10L).toInt(),
                    dailyTargetBonus = snap.getDouble("dailyTargetBonus") ?: 150.0,
                    peakHourBonusEnabled = snap.getBoolean("peakHourBonusEnabled") ?: false,
                    peakHourBonusAmount = snap.getDouble("peakHourBonusAmount") ?: 20.0,
                    batchOrderBonus = snap.getDouble("batchOrderBonus") ?: 15.0,
                    partnerCommissionEnabled = snap.getBoolean("partnerCommissionEnabled") ?: true,
                    partnerCommissionType = snap.getString("partnerCommissionType") ?: "PERCENTAGE",
                    partnerCommissionValue = snap.getDouble("partnerCommissionValue") ?: 10.0,
                    surgeEnabled = snap.getBoolean("surgeEnabled") ?: false,
                    surgeMultiplier = snap.getDouble("surgeMultiplier") ?: 1.0,
                    rainSurgeFlatBonus = snap.getDouble("rainSurgeFlatBonus") ?: 0.0,
                    waitingPayEnabled = snap.getBoolean("waitingPayEnabled") ?: true,
                    waitingGraceMinutes = (snap.getLong("waitingGraceMinutes") ?: 5L).toInt(),
                    waitingChargePerMin = snap.getDouble("waitingChargePerMin") ?: 1.5,
                    tipsPassThroughEnabled = snap.getBoolean("tipsPassThroughEnabled") ?: true,
                    tipPassThroughPercent = snap.getDouble("tipPassThroughPercent") ?: 100.0
                )
            }
            .handleStreamErrors("app_settings/partner_payout_config", operationType = OperationType.GET)

    fun observeCustomerFilterConfig(): Flow<CustomerFilterConfig> =
        db.collection("app_settings").document("customer_filters")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) CustomerFilterConfig()
                else {
                    val rawOptions = snap.get("customOptions") as? List<*>
                    val parsedOptions = rawOptions
                        ?.mapNotNull { entry -> (entry as? Map<*, *>)?.let { CustomerFilterOption.fromMap(it) } }
                        ?: CustomerFilterConfig.defaultOptions()
                    CustomerFilterConfig(
                        filtersBarEnabled = snap.getBoolean("filtersBarEnabled") ?: true,
                        showSortSection = snap.getBoolean("showSortSection") ?: true,
                        showDietarySection = snap.getBoolean("showDietarySection") ?: true,
                        showPriceRangeSection = snap.getBoolean("showPriceRangeSection") ?: true,
                        showRatingSection = snap.getBoolean("showRatingSection") ?: true,
                        showOffersOnlyToggle = snap.getBoolean("showOffersOnlyToggle") ?: true,
                        showFastDeliveryToggle = snap.getBoolean("showFastDeliveryToggle") ?: true,
                        maxPriceSliderCap = (snap.getDouble("maxPriceSliderCap") ?: 1000.0).coerceIn(100.0, 50000.0),
                        customOptions = parsedOptions.sortedBy { it.sortOrder }
                    )
                }
            }
            .handleStreamErrors("app_settings/customer_filters", operationType = OperationType.GET)

    // --- ACCOUNTS ---
    fun observeMyAccounts(uid: String): Flow<List<Account>> = flow {
        require(uid.isNotBlank())
        emitAll(
            db.collection("accounts")
                .whereEqualTo("authUid", uid)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Account::class.java, ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleStreamErrors("accounts", uid)
        )
    }

    fun observeAllAccountsForAdmin(): Flow<List<Account>> =
        db.collection("accounts")
            .snapshots()
            .map { snap ->
                snap.toObjects(Account::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("accounts")

    suspend fun loadAccountById(accountId: String): Result<Account?> = try {
        val snap = db.collection("accounts").document(accountId).get().await()
        Result.success(snap.toObject(Account::class.java))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "accounts/$accountId")
        Result.failure(e)
    }

    private suspend fun findAccountsByIdentifier(identifier: String): List<Account> {
        val clean = identifier.trim()
        if (clean.isBlank()) return emptyList()
        val normalizedWa = FormatUtils.normalizeIndianWhatsApp(clean)
        val found = linkedMapOf<String, Account>()

        db.collection("accounts")
            .whereEqualTo("username", clean)
            .get()
            .await()
            .toObjects(Account::class.java)
            .forEach { found[it.id] = it }

        if (normalizedWa.isNotEmpty()) {
            db.collection("accounts")
                .whereEqualTo("phone", normalizedWa)
                .get()
                .await()
                .toObjects(Account::class.java)
                .forEach { found[it.id] = it }

            db.collection("accounts")
                .whereEqualTo("whatsappNumber", normalizedWa)
                .get()
                .await()
                .toObjects(Account::class.java)
                .forEach { found[it.id] = it }
        }

        if (found.isNotEmpty()) return found.values.toList()

        // Case-insensitive username or formatted WhatsApp fallback
        val all = db.collection("accounts").get().await().toObjects(Account::class.java)
        return all.filter { acc ->
            acc.username.equals(clean, ignoreCase = true) ||
                (normalizedWa.isNotEmpty() && (
                    FormatUtils.normalizeIndianWhatsApp(acc.phone) == normalizedWa ||
                        FormatUtils.normalizeIndianWhatsApp(acc.whatsappNumber.orEmpty()) == normalizedWa
                    ))
        }
    }

    private suspend fun findAccountByIdentifier(identifier: String): Account? =
        findAccountsByIdentifier(identifier).firstOrNull()

    suspend fun ensureDeveloperBypassAccount(
        role: String = "CUSTOMER",
        pinCode: String = "",
        locality: String = "",
        lat: Double = 0.0,
        lng: Double = 0.0
    ): Result<Account> = try {
        val normalizedRole = when (role.trim().uppercase()) {
            "VENDOR" -> "VENDOR"
            "PARTNER" -> "PARTNER"
            else -> "CUSTOMER"
        }
        val accountId = PasswordHasher.devBypassAccountId(normalizedRole)
        val authUid = PasswordHasher.devBypassAuthUid(normalizedRole)
        val validPin = if (FormatUtils.isValidIndianPin(pinCode)) pinCode.trim() else "751001"
        val cleanAddress = locality.trim().ifBlank { "PIN $validPin" }
        val roleDisplayName = when (normalizedRole) {
            "VENDOR" -> "Developer Test Vendor"
            "PARTNER" -> "Developer Test Partner"
            else -> "Developer Test User"
        }
        val docRef = db.collection("accounts").document(accountId)

        val existingSnap = try {
            docRef.get().await()
        } catch (_: Exception) {
            null
        }
        val existing = existingSnap?.toObject(Account::class.java)

        val account = if (existing != null) {
            val resolvedPin = existing.pinCode.takeIf { FormatUtils.isValidIndianPin(it) } ?: validPin
            existing.copy(approved = true, blocked = false, pinCode = resolvedPin)
        } else {
            val (salt, hash) = PasswordHasher.developerBypassSaltAndHash()
            val payload = mutableMapOf<String, Any>(
                "authUid" to authUid,
                "username" to PasswordHasher.DEV_BYPASS_USER_ID,
                "fullName" to roleDisplayName,
                "phone" to PasswordHasher.DEV_BYPASS_USER_ID,
                "whatsappNumber" to PasswordHasher.DEV_BYPASS_USER_ID,
                "passwordHash" to hash,
                "passwordSalt" to salt,
                "role" to normalizedRole,
                "pinCode" to validPin,
                "address" to cleanAddress,
                "latitude" to lat,
                "longitude" to lng,
                "approved" to true,
                "blocked" to false,
                "online" to false,
                "deletionRequested" to false,
                "acceptedLegal" to true,
                "walletBalance" to 0.0,
                "referralCode" to "EMODEVTEST",
                "partnerCommissionRate" to 0.0,
                "codFloatBalance" to 0.0,
                "kycIdVerified" to false,
                "kycLicenseVerified" to false,
                "kycBankVerified" to false,
                "preferredZonePin" to validPin,
                "shiftPreference" to "Flexible",
                "preferredNavApp" to "Google Maps",
                "notificationsEnabled" to true,
                "rating" to 4.8,
                "ratingCount" to 0,
                "totalDeliveries" to 0,
                "acceptanceRate" to 98.0,
                "onTimeRate" to 96.0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (normalizedRole == "PARTNER") {
                payload["vehicleType"] = "Bike"
                payload["vehicleNumber"] = "OD02DEV01"
            }
            try {
                docRef.set(payload).await()
            } catch (writeErr: Exception) {
                handleFirestoreError(writeErr, OperationType.CREATE, "accounts/$accountId")
            }
            Account(
                id = accountId,
                authUid = authUid,
                username = PasswordHasher.DEV_BYPASS_USER_ID,
                fullName = roleDisplayName,
                phone = PasswordHasher.DEV_BYPASS_USER_ID,
                whatsappNumber = PasswordHasher.DEV_BYPASS_USER_ID,
                passwordHash = hash,
                passwordSalt = salt,
                role = normalizedRole,
                pinCode = validPin,
                address = cleanAddress,
                latitude = lat,
                longitude = lng,
                approved = true,
                blocked = false,
                acceptedLegal = true,
                walletBalance = 0.0,
                referralCode = "EMODEVTEST",
                vehicleType = if (normalizedRole == "PARTNER") "Bike" else null,
                vehicleNumber = if (normalizedRole == "PARTNER") "OD02DEV01" else null
            )
        }
        activeSessionUid = authUid
        if (normalizedRole == "PARTNER") {
            syncPartnerPresenceFromAccount(account)
        }

        // If developer logs in as VENDOR, ensure an approved Developer Test Store exists
        if (normalizedRole == "VENDOR") {
            try {
                val vendorRef = db.collection("vendors").document(PasswordHasher.DEV_BYPASS_VENDOR_ID)
                val vendorSnap = vendorRef.get().await()
                if (!vendorSnap.exists()) {
                    val vendorPayload = mapOf(
                        "ownerAuthUid" to authUid,
                        "accountId" to accountId,
                        "shopName" to "Developer Test Store",
                        "category" to "FOOD",
                        "categories" to listOf("FOOD"),
                        "dietaryType" to "BOTH",
                        "pinCode" to validPin,
                        "servicePinCodes" to listOf(validPin),
                        "locality" to cleanAddress,
                        "latitude" to lat,
                        "longitude" to lng,
                        "rating" to 4.8,
                        "ratingCount" to 1,
                        "approved" to true,
                        "active" to true,
                        "blocked" to false,
                        "commissionRate" to 12.0,
                        "vendorStatus" to "ACTIVE",
                        "adminStatusOverride" to "NONE",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    vendorRef.set(vendorPayload).await()
                }
            } catch (vErr: Exception) {
                handleFirestoreError(vErr, OperationType.CREATE, "vendors/${PasswordHasher.DEV_BYPASS_VENDOR_ID}")
            }
        }

        activeSessionUid = authUid
        Result.success(account)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "accounts/${PasswordHasher.devBypassAccountId(role)}")
        Result.failure(e)
    }

    suspend fun loginAccountByCredentials(
        identifier: String,
        password: String,
        selectedRole: String = "CUSTOMER",
        pinCode: String = "",
        locality: String = "",
        lat: Double = 0.0,
        lng: Double = 0.0
    ): Result<Account> = try {
        val cleanId = identifier.trim()
        val cleanRole = when (selectedRole.trim().uppercase()) {
            "VENDOR" -> "VENDOR"
            "PARTNER" -> "PARTNER"
            else -> "CUSTOMER"
        }
        if (cleanId.isBlank() || password.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your Username / WhatsApp number and password."))
        }
        // Permanent Developer Test Login (Customer, Vendor, or Partner only — NEVER Admin)
        if (PasswordHasher.isDeveloperBypassUserId(cleanId)) {
            if (PasswordHasher.verifyDeveloperBypassCredentials(cleanId, password)) {
                return ensureDeveloperBypassAccount(
                    role = cleanRole,
                    pinCode = pinCode,
                    locality = locality,
                    lat = lat,
                    lng = lng
                )
            } else {
                return Result.failure(IllegalArgumentException("Incorrect password"))
            }
        }

        val matches = findAccountsByIdentifier(cleanId)
        if (matches.isEmpty()) {
            return Result.failure(IllegalArgumentException("No registered account found for '$cleanId'. Please register first."))
        }
        val roleMatches = matches.filter { it.role.equals(cleanRole, ignoreCase = true) }
        val match = roleMatches.firstOrNull {
            PasswordHasher.verifyPassword(password, it.passwordSalt, it.passwordHash)
        } ?: roleMatches.firstOrNull()

        if (match == null) {
            val availableRoles = matches.map {
                when (it.role.uppercase()) {
                    "VENDOR" -> "Vendor"
                    "PARTNER" -> "Partner"
                    else -> "Customer"
                }
            }.distinct().joinToString(" / ")
            return Result.failure(
                IllegalArgumentException("This account is registered as $availableRoles. Please select '$availableRoles' above to login.")
            )
        }
        if (match.blocked) {
            return Result.failure(IllegalStateException("Your account has been blocked by Admin."))
        }
        if (!PasswordHasher.verifyPassword(password, match.passwordSalt, match.passwordHash)) {
            return Result.failure(IllegalArgumentException("Incorrect password"))
        }
        activeSessionUid = match.authUid
        Result.success(match)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "accounts")
        Result.failure(e)
    }

    suspend fun findAccountForWhatsAppLogin(
        rawPhone: String,
        selectedRole: String = "CUSTOMER"
    ): Result<Account> = try {
        val normalized = FormatUtils.normalizeIndianWhatsApp(rawPhone)
        if (normalized.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a valid 10-digit Indian WhatsApp number (starts with 6–9)."))
        }
        val cleanRole = when (selectedRole.trim().uppercase()) {
            "VENDOR" -> "VENDOR"
            "PARTNER" -> "PARTNER"
            else -> "CUSTOMER"
        }
        val matches = findAccountsByIdentifier(normalized)
        if (matches.isEmpty()) {
            return Result.failure(
                IllegalArgumentException("No account registered with WhatsApp +91 $normalized. Please Register first.")
            )
        }
        val match = matches.firstOrNull { it.role.equals(cleanRole, ignoreCase = true) }
            ?: run {
                val availableRoles = matches.map {
                    when (it.role.uppercase()) {
                        "VENDOR" -> "Vendor"
                        "PARTNER" -> "Partner"
                        else -> "Customer"
                    }
                }.distinct().joinToString(" / ")
                return Result.failure(
                    IllegalArgumentException("This WhatsApp number is registered as $availableRoles. Select '$availableRoles' above to continue.")
                )
            }
        if (match.blocked) {
            return Result.failure(IllegalStateException("Your account has been blocked by Admin."))
        }
        Result.success(match)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "accounts")
        Result.failure(e)
    }

    suspend fun loginAccountViaVerifiedWhatsApp(
        rawPhone: String,
        selectedRole: String = "CUSTOMER"
    ): Result<Account> = try {
        val found = findAccountForWhatsAppLogin(rawPhone, selectedRole).getOrElse { return Result.failure(it) }
        if (!found.whatsappVerified) {
            runCatching {
                db.collection("accounts").document(found.id).update(
                    mapOf(
                        "whatsappVerified" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        activeSessionUid = found.authUid
        Result.success(found.copy(whatsappVerified = true))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts")
        Result.failure(e)
    }

    suspend fun findAccountForWhatsAppPasswordReset(identifier: String): Result<Account> = try {
        val cleanId = identifier.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your registered Username or Indian WhatsApp Number."))
        }
        if (PasswordHasher.isDeveloperBypassUserId(cleanId)) {
            return Result.failure(IllegalArgumentException("Built-in Developer Test account password cannot be modified."))
        }
        val match = findAccountByIdentifier(cleanId)
            ?: return Result.failure(IllegalArgumentException("No registered account found for '$cleanId'."))
        if (match.blocked) {
            return Result.failure(IllegalStateException("This account is blocked by Admin. Contact support."))
        }
        val waNum = FormatUtils.normalizeIndianWhatsApp(match.whatsappNumber ?: match.phone)
        if (waNum.isEmpty()) {
            return Result.failure(IllegalArgumentException("No valid Indian WhatsApp number is linked to this account."))
        }
        Result.success(match)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "accounts")
        Result.failure(e)
    }

    suspend fun verifyAccountForPasswordReset(
        identifier: String,
        pinCode: String
    ): Result<Account> = try {
        val cleanId = identifier.trim()
        val cleanPin = pinCode.trim()
        if (cleanId.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter your registered Username or Indian WhatsApp Number."))
        }
        if (!FormatUtils.isValidIndianPin(cleanPin)) {
            return Result.failure(IllegalArgumentException("Enter your registered 6-digit Indian PIN code to verify identity."))
        }
        if (PasswordHasher.isDeveloperBypassUserId(cleanId)) {
            return Result.failure(IllegalArgumentException("Built-in Developer Test account password cannot be modified."))
        }
        val match = findAccountByIdentifier(cleanId)
            ?: return Result.failure(IllegalArgumentException("No registered account found for '$cleanId'."))
        if (match.blocked) {
            return Result.failure(IllegalStateException("This account is blocked by Admin. Contact support."))
        }
        if (match.pinCode != cleanPin) {
            return Result.failure(IllegalArgumentException("Registered PIN code does not match this account."))
        }
        Result.success(match)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "accounts")
        Result.failure(e)
    }

    suspend fun resetAccountPassword(accountId: String, newPassword: String): Result<Unit> = try {
        if (newPassword.length < 6) {
            return Result.failure(IllegalArgumentException("New password must be at least 6 characters."))
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(newPassword, salt)
        db.collection("accounts").document(accountId).update(
            mapOf(
                "passwordHash" to hash,
                "passwordSalt" to salt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/$accountId")
        Result.failure(e)
    }

    suspend fun registerAccount(
        username: String,
        fullName: String,
        phone: String,
        email: String?,
        password: String,
        role: String,
        pinCode: String,
        address: String?,
        lat: Double,
        lng: Double,
        referredByCode: String?,
        shopName: String? = null,
        shopCategory: String = "FOOD",
        shopCategories: List<String> = emptyList(),
        vendorDietaryType: String = "BOTH",
        servicePinCodes: List<String> = emptyList(),
        vehicleType: String? = null,
        vehicleNumber: String? = null,
        preferredLanguage: String = "en",
        adminPreApproved: Boolean = false,
        whatsappVerified: Boolean = false
    ): Result<Account> = try {
        val normalizedWhatsApp = FormatUtils.normalizeIndianWhatsApp(phone)
        if (normalizedWhatsApp.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter a valid mandatory 10-digit Indian WhatsApp number (starts with 6-9)."))
        }
        val cleanUsername = username.trim()
        if (PasswordHasher.isDeveloperBypassUserId(cleanUsername) || normalizedWhatsApp == PasswordHasher.DEV_BYPASS_USER_ID) {
            return Result.failure(IllegalArgumentException("This ID is reserved for Developer Test login. Please use your own details."))
        }

        // Check duplicate username or WhatsApp number before creating
        if (findAccountByIdentifier(cleanUsername) != null) {
            return Result.failure(IllegalArgumentException("Username '$cleanUsername' is already registered. Please login or choose another."))
        }
        if (findAccountByIdentifier(normalizedWhatsApp) != null) {
            return Result.failure(IllegalArgumentException("Indian WhatsApp number +91 $normalizedWhatsApp is already registered. Please login or use Forgot Password."))
        }

        val accountId = newId("acc")
        val uid = if (adminPreApproved) {
            requireAdminGoogleUid()
            "usr_$accountId"
        } else {
            "usr_$accountId"
        }
        val salt = PasswordHasher.generateSalt()
        val hash = PasswordHasher.hashPassword(password, salt)
        val approved = adminPreApproved || role == "CUSTOMER"
        val referralCode = ("EMO" + cleanUsername.filter { it.isLetterOrDigit() }.uppercase().take(4) + accountId.takeLast(3)).take(12)

        val payload = mapOf(
            "authUid" to uid,
            "username" to cleanUsername,
            "fullName" to fullName.trim(),
            "phone" to normalizedWhatsApp,
            "whatsappNumber" to normalizedWhatsApp,
            "whatsappVerified" to whatsappVerified,
            "email" to email?.trim()?.takeIf { it.isNotBlank() },
            "passwordHash" to hash,
            "passwordSalt" to salt,
            "role" to role,
            "pinCode" to pinCode.trim(),
            "address" to address?.trim()?.takeIf { it.isNotBlank() },
            "latitude" to lat,
            "longitude" to lng,
            "approved" to approved,
            "blocked" to false,
            "online" to (role == "PARTNER" && approved),
            "deletionRequested" to false,
            "acceptedLegal" to true,
            "walletBalance" to 0.0,
            "referralCode" to referralCode,
            "referredBy" to referredByCode?.trim()?.takeIf { it.isNotBlank() },
            "vehicleType" to vehicleType?.trim()?.takeIf { it.isNotBlank() },
            "vehicleNumber" to vehicleNumber?.trim()?.takeIf { it.isNotBlank() },
            "partnerCommissionRate" to 0.0,
            "codFloatBalance" to 0.0,
            "kycIdVerified" to adminPreApproved,
            "kycLicenseVerified" to adminPreApproved,
            "kycBankVerified" to adminPreApproved,
            "preferredZonePin" to pinCode.trim(),
            "shiftPreference" to "Flexible",
            "preferredNavApp" to "Google Maps",
            "preferredLanguage" to preferredLanguage.trim().ifBlank { "en" }.take(12),
            "notificationsEnabled" to true,
            "rating" to 4.8,
            "ratingCount" to 0,
            "totalDeliveries" to 0,
            "acceptanceRate" to 98.0,
            "onTimeRate" to 96.0,
            "cancellationCount24h" to 0,
            "codDisabled" to false,
            "isFlagged" to false,
            "pendingCancellationFee" to 0.0,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        db.collection("accounts").document(accountId).set(payload).await()

        if (role == "PARTNER") {
            syncPartnerPresenceDoc(
                accountId = accountId,
                authUid = uid,
                fullName = fullName.trim(),
                phone = normalizedWhatsApp,
                vehicleType = vehicleType?.trim().orEmpty().ifBlank { "Bike" },
                vehicleNumber = vehicleNumber?.trim().orEmpty(),
                pinCode = pinCode.trim(),
                preferredZonePin = pinCode.trim(),
                lat = lat,
                lng = lng,
                online = approved,
                approved = approved,
                blocked = false,
                codFloatBalance = 0.0,
                rating = 4.8
            )
        }

        if (role == "VENDOR") {
            val vendorId = newId("vnd")
            val cleanCategories = (shopCategories.ifEmpty { listOf(shopCategory) })
                .map { it.trim().uppercase() }
                .filter { it.length >= 2 }
                .distinct()
                .ifEmpty { listOf("FOOD") }
            val cleanDiet = if (vendorDietaryType in listOf("PURE_VEG", "VEG", "NON_VEG", "BOTH")) vendorDietaryType else "BOTH"
            val vendorPayload = mapOf(
                "ownerAuthUid" to uid,
                "accountId" to accountId,
                "shopName" to (shopName?.trim()?.takeIf { it.isNotBlank() } ?: "$fullName Store"),
                "category" to cleanCategories.first(),
                "categories" to cleanCategories,
                "dietaryType" to cleanDiet,
                "pinCode" to pinCode.trim(),
                "servicePinCodes" to com.example.model.VendorDeliveryPinUtils.mergeDeliveryPins(pinCode, servicePinCodes),
                "locality" to (address?.trim()?.takeIf { it.isNotBlank() } ?: "PIN ${pinCode.trim()}"),
                "latitude" to lat,
                "longitude" to lng,
                "rating" to 0.0,
                "ratingCount" to 0,
                "approved" to approved,
                "active" to true,
                "blocked" to false,
                "vendorStatus" to if (approved) "ACTIVE" else "PENDING_APPROVAL",
                "adminStatusOverride" to "NONE",
                "ordersPaused" to false,
                "fssaiVerified" to false,
                "requireMenuApproval" to true,
                "operatingHours" to "09:00 AM - 11:00 PM",
                "autoScheduleEnabled" to false,
                "openingTimeMinutes" to com.example.model.VendorScheduleUtils.DEFAULT_OPENING_MINUTES,
                "closingTimeMinutes" to com.example.model.VendorScheduleUtils.DEFAULT_CLOSING_MINUTES,
                "openDaysOfWeek" to com.example.model.VendorScheduleUtils.ALL_DAYS,
                "deliveryRadiusKm" to 8.0,
                "defaultPrepTimeMinutes" to 20,
                "commissionRate" to 12.0,
                "minOrderAmount" to 0.0,
                "packagingFee" to 0.0,
                "merchantTier" to "STANDARD",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("vendors").document(vendorId).set(vendorPayload).await()
        }

        if (!referredByCode.isNullOrBlank()) {
            val refId = newId("ref")
            val refPayload = mapOf(
                "referrerAccountId" to referredByCode.trim(),
                "referrerAuthUid" to uid,
                "refereeAccountId" to accountId,
                "refereeAuthUid" to uid,
                "refereeName" to fullName.trim(),
                "codeUsed" to referredByCode.trim().uppercase(),
                "rewardAmount" to 30.0,
                "createdAt" to FieldValue.serverTimestamp()
            )
            db.collection("referrals").document(refId).set(refPayload).await()
            recordTransaction(
                userAuthUid = uid,
                accountId = accountId,
                type = "REFERRAL_BONUS",
                amount = 30.0,
                direction = "CREDIT",
                description = "Referral welcome bonus (${referredByCode.trim().uppercase()})"
            )
        }

        if (!adminPreApproved) {
            activeSessionUid = uid
        }
        val created = Account(
            id = accountId,
            authUid = uid,
            username = cleanUsername,
            fullName = fullName.trim(),
            phone = normalizedWhatsApp,
            whatsappNumber = normalizedWhatsApp,
            whatsappVerified = whatsappVerified,
            email = email,
            passwordHash = hash,
            passwordSalt = salt,
            role = role,
            pinCode = pinCode.trim(),
            address = address,
            latitude = lat,
            longitude = lng,
            approved = approved,
            blocked = false,
            online = (role == "PARTNER" && approved),
            deletionRequested = false,
            acceptedLegal = true,
            walletBalance = 0.0,
            referralCode = referralCode,
            referredBy = referredByCode,
            vehicleType = vehicleType,
            vehicleNumber = vehicleNumber,
            preferredLanguage = preferredLanguage.trim().ifBlank { "en" }.take(12)
        )
        Result.success(created)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "accounts")
        Result.failure(e)
    }

    suspend fun updateAccountProfile(
        accountId: String,
        fullName: String,
        phone: String,
        pinCode: String,
        address: String?,
        lat: Double,
        lng: Double,
        vehicleType: String? = null,
        vehicleNumber: String? = null
    ): Result<Unit> = try {
        requireUserId()
        val normalizedPhone = FormatUtils.normalizeIndianWhatsApp(phone).ifBlank { phone.trim() }
        val updates = mapOf(
            "fullName" to fullName.trim(),
            "phone" to normalizedPhone,
            "whatsappNumber" to normalizedPhone,
            "pinCode" to pinCode.trim(),
            "address" to address?.trim()?.takeIf { it.isNotBlank() },
            "latitude" to lat,
            "longitude" to lng,
            "vehicleType" to vehicleType?.trim()?.takeIf { it.isNotBlank() },
            "vehicleNumber" to vehicleNumber?.trim()?.takeIf { it.isNotBlank() },
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        val idempotencyKey = FirestoreSyncManager.generateIdempotencyKey(
            scope = "USER_TO_ADMIN",
            entityType = "ACCOUNT",
            entityId = accountId,
            actionToken = "${pinCode.trim()}_${lat}_${lng}"
        )
        FirestoreSyncManager.executeWithRetryBackoff(
            operationTag = "UPDATE_PROFILE",
            direction = "USERS_TO_ADMIN",
            idempotencyKey = idempotencyKey
        ) {
            db.collection("accounts").document(accountId).update(updates).await()
        }
        val snap = db.collection("accounts").document(accountId).get().await()
        val acc = snap.toObject(Account::class.java)
        if (acc?.role == "PARTNER") {
            syncPartnerPresenceFromAccount(acc.copy(latitude = lat, longitude = lng))
        }
        publishSyncBroadcastEvent(
            scope = "USER_TO_ADMIN",
            eventType = "PROFILE_ADDRESS_UPDATED",
            entityType = "ACCOUNT",
            entityId = accountId,
            actorRole = acc?.role ?: "CUSTOMER",
            actionToken = "${pinCode.trim()}_${System.currentTimeMillis() / 10_000L}",
            summary = "${acc?.role ?: "USER"} updated profile/address (PIN ${pinCode.trim()})"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/$accountId")
        Result.failure(e)
    }

    suspend fun updateAccountLanguage(accountId: String, languageCode: String): Result<Unit> = try {
        requireUserId()
        val clean = languageCode.trim().ifBlank { "en" }.take(12)
        db.collection("accounts").document(accountId).update(
            mapOf(
                "preferredLanguage" to clean,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/$accountId")
        Result.failure(e)
    }

    suspend fun updatePartnerProfileAndPreferences(
        account: Account,
        fullName: String,
        phone: String,
        pinCode: String,
        address: String?,
        lat: Double,
        lng: Double,
        vehicleType: String,
        vehicleNumber: String,
        photoData: String?,
        payoutUpiOrBank: String,
        preferredZonePin: String,
        shiftPreference: String,
        preferredNavApp: String,
        notificationsEnabled: Boolean,
        emergencyContact: String
    ): Result<Unit> = try {
        requireUserId()
        val normalizedPhone = FormatUtils.normalizeIndianWhatsApp(phone).ifBlank { phone.trim() }
        val updates = mutableMapOf<String, Any?>(
            "fullName" to fullName.trim(),
            "phone" to normalizedPhone,
            "whatsappNumber" to normalizedPhone,
            "pinCode" to pinCode.trim(),
            "address" to address?.trim()?.takeIf { it.isNotBlank() },
            "latitude" to lat,
            "longitude" to lng,
            "vehicleType" to vehicleType.trim().ifBlank { "Bike" },
            "vehicleNumber" to vehicleNumber.trim(),
            "payoutUpiOrBank" to payoutUpiOrBank.trim().takeIf { it.isNotBlank() },
            "preferredZonePin" to preferredZonePin.trim().ifBlank { pinCode.trim() },
            "shiftPreference" to shiftPreference.trim().ifBlank { "Flexible" },
            "preferredNavApp" to preferredNavApp.trim().ifBlank { "Google Maps" },
            "notificationsEnabled" to notificationsEnabled,
            "emergencyContact" to emergencyContact.trim().takeIf { it.isNotBlank() },
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!photoData.isNullOrBlank()) {
            updates["photoData"] = photoData
        }
        db.collection("accounts").document(account.id).update(updates).await()
        syncPartnerPresenceFromAccount(
            account.copy(
                fullName = fullName.trim(),
                phone = normalizedPhone,
                pinCode = pinCode.trim(),
                preferredZonePin = preferredZonePin.trim().ifBlank { pinCode.trim() },
                vehicleType = vehicleType.trim().ifBlank { "Bike" },
                vehicleNumber = vehicleNumber.trim(),
                latitude = lat,
                longitude = lng
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/${account.id}")
        Result.failure(e)
    }

    suspend fun requestAccountDeletion(accountId: String): Result<Unit> = try {
        requireUserId()
        db.collection("accounts").document(accountId).update(
            mapOf("deletionRequested" to true, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/$accountId")
        Result.failure(e)
    }

    suspend fun setPartnerOnline(account: Account, online: Boolean, lat: Double, lng: Double): Result<Unit> = try {
        requireUserId()
        db.collection("accounts").document(account.id).update(
            mapOf(
                "online" to online,
                "latitude" to lat,
                "longitude" to lng,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        syncPartnerPresenceFromAccount(account.copy(online = online, latitude = lat, longitude = lng))
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/${account.id}")
        Result.failure(e)
    }

    fun observeOnlinePartnerPresences(): Flow<List<PartnerPresence>> =
        db.collection("partner_presence")
            .whereEqualTo("online", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(PartnerPresence::class.java, ServerTimestampBehavior.ESTIMATE)
                    .filter { it.approved && !it.blocked }
            }
            .handleStreamErrors("partner_presence")

    suspend fun syncPartnerPresence(account: Account) {
        syncPartnerPresenceFromAccount(account)
    }

    private suspend fun syncPartnerPresenceFromAccount(account: Account) {
        if (account.role != "PARTNER") return
        val safePin = account.pinCode.trim().takeIf { FormatUtils.isValidIndianPin(it) } ?: "751001"
        val safePrefPin = account.preferredZonePin.orEmpty().trim().takeIf { FormatUtils.isValidIndianPin(it) } ?: safePin
        val safePhone = FormatUtils.normalizeIndianWhatsApp(account.phone).ifBlank { account.phone.trim() }
            .takeIf { it.length in 8..20 } ?: "9999999999"
        val safeLat = account.latitude?.takeIf { !it.isNaN() && !it.isInfinite() && it in -90.0..90.0 } ?: 0.0
        val safeLng = account.longitude?.takeIf { !it.isNaN() && !it.isInfinite() && it in -180.0..180.0 } ?: 0.0
        syncPartnerPresenceDoc(
            accountId = account.id,
            authUid = account.authUid,
            fullName = account.fullName.trim().ifBlank { "Delivery Partner" },
            phone = safePhone,
            vehicleType = account.vehicleType.orEmpty().ifBlank { "Bike" },
            vehicleNumber = account.vehicleNumber.orEmpty(),
            pinCode = safePin,
            preferredZonePin = safePrefPin,
            lat = safeLat,
            lng = safeLng,
            online = account.online == true,
            approved = account.approved,
            blocked = account.blocked,
            codFloatBalance = account.codFloatBalance,
            rating = account.rating
        )
    }

    private suspend fun syncPartnerPresenceDoc(
        accountId: String,
        authUid: String,
        fullName: String,
        phone: String,
        vehicleType: String,
        vehicleNumber: String,
        pinCode: String,
        preferredZonePin: String,
        lat: Double,
        lng: Double,
        online: Boolean,
        approved: Boolean,
        blocked: Boolean,
        codFloatBalance: Double,
        rating: Double
    ) {
        try {
            val safePin = pinCode.trim().takeIf { FormatUtils.isValidIndianPin(it) } ?: "751001"
            val safePhone = phone.trim().takeIf { it.length in 8..20 } ?: "9999999999"
            db.collection("partner_presence").document(accountId).set(
                mapOf(
                    "accountId" to accountId,
                    "authUid" to authUid,
                    "fullName" to fullName.trim().ifBlank { "Delivery Partner" }.take(120),
                    "phone" to safePhone,
                    "vehicleType" to vehicleType.trim().ifBlank { "Bike" }.take(50),
                    "vehicleNumber" to vehicleNumber.trim().take(30),
                    "pinCode" to safePin,
                    "preferredZonePin" to preferredZonePin.trim().ifBlank { safePin }.take(12),
                    "latitude" to lat.coerceIn(-90.0, 90.0),
                    "longitude" to lng.coerceIn(-180.0, 180.0),
                    "online" to online,
                    "approved" to approved,
                    "blocked" to blocked,
                    "codFloatBalance" to codFloatBalance.coerceIn(0.0, 1000000.0),
                    "rating" to rating.coerceIn(0.0, 5.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("EmoKartRepo", "partner_presence sync warning for $accountId: ${e.message}")
        }
    }

    suspend fun adminUpdateAccount(
        accountId: String,
        fullName: String,
        phone: String,
        pinCode: String,
        approved: Boolean,
        blocked: Boolean,
        walletBalance: Double
    ): Result<Unit> = try {
        requireUserId()
        db.collection("accounts").document(accountId).update(
            mapOf(
                "fullName" to fullName.trim(),
                "phone" to phone.trim(),
                "pinCode" to pinCode.trim(),
                "approved" to approved,
                "blocked" to blocked,
                "walletBalance" to walletBalance,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        val snap = db.collection("accounts").document(accountId).get().await()
        snap.toObject(Account::class.java)?.let {
            if (it.role == "PARTNER") syncPartnerPresenceFromAccount(it)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/$accountId")
        Result.failure(e)
    }

    suspend fun adminUpdatePartnerFull(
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
    ): Result<Unit> = try {
        requireUserId()
        val updates = mapOf(
            "fullName" to fullName.trim(),
            "phone" to phone.trim(),
            "pinCode" to pinCode.trim(),
            "vehicleType" to vehicleType.trim().ifBlank { "Bike" },
            "vehicleNumber" to vehicleNumber.trim(),
            "preferredZonePin" to preferredZonePin.trim().ifBlank { pinCode.trim() },
            "shiftPreference" to shiftPreference.trim().ifBlank { "Flexible" },
            "payoutUpiOrBank" to payoutUpiOrBank.trim().takeIf { it.isNotBlank() },
            "partnerCommissionRate" to commissionRate.coerceIn(0.0, 60.0),
            "walletBalance" to walletBalance.coerceIn(0.0, 1000000.0),
            "codFloatBalance" to codFloatBalance.coerceIn(0.0, 1000000.0),
            "rating" to rating.coerceIn(0.0, 5.0),
            "totalDeliveries" to totalDeliveries.coerceAtLeast(0),
            "approved" to approved,
            "blocked" to blocked,
            "kycIdVerified" to kycIdVerified,
            "kycLicenseVerified" to kycLicenseVerified,
            "kycBankVerified" to kycBankVerified,
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("accounts").document(partner.id).update(updates).await()
        syncPartnerPresenceFromAccount(
            partner.copy(
                fullName = fullName.trim(),
                phone = phone.trim(),
                pinCode = pinCode.trim(),
                vehicleType = vehicleType.trim().ifBlank { "Bike" },
                vehicleNumber = vehicleNumber.trim(),
                preferredZonePin = preferredZonePin.trim().ifBlank { pinCode.trim() },
                approved = approved,
                blocked = blocked,
                codFloatBalance = codFloatBalance.coerceIn(0.0, 1000000.0),
                rating = rating.coerceIn(0.0, 5.0)
            )
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/${partner.id}")
        Result.failure(e)
    }

    suspend fun adminUpdatePartnerCommission(
        accountId: String,
        commissionRate: Double
    ): Result<Unit> = try {
        requireUserId()
        db.collection("accounts").document(accountId).update(
            mapOf(
                "partnerCommissionRate" to commissionRate.coerceIn(0.0, 60.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/$accountId")
        Result.failure(e)
    }

    private fun DocumentSnapshot.toVendorSafe(): Vendor? {
        runCatching {
            toObject(Vendor::class.java, ServerTimestampBehavior.ESTIMATE)
        }.getOrNull()?.let { parsed ->
            return if (parsed.id.isBlank()) parsed.copy(id = id) else parsed
        }
        return runCatching {
            val data = data ?: return null
            fun str(k: String, def: String = ""): String = (data[k] as? String) ?: def
            fun strOrNull(k: String): String? = data[k] as? String
            fun dbl(k: String, def: Double = 0.0): Double = when (val v = data[k]) {
                is Number -> v.toDouble()
                is String -> v.toDoubleOrNull() ?: def
                else -> def
            }
            fun intVal(k: String, def: Int = 0): Int = when (val v = data[k]) {
                is Number -> v.toInt()
                is String -> v.toIntOrNull() ?: def
                else -> def
            }
            fun longOrNull(k: String): Long? = when (val v = data[k]) {
                is Number -> v.toLong()
                is String -> v.toLongOrNull()
                else -> null
            }
            fun boolVal(k: String, def: Boolean = false): Boolean = (data[k] as? Boolean) ?: def
            fun strList(k: String): List<String> = (data[k] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

            Vendor(
                id = id,
                ownerAuthUid = str("ownerAuthUid"),
                accountId = str("accountId"),
                shopName = str("shopName"),
                category = str("category", "FOOD"),
                categories = strList("categories"),
                dietaryType = str("dietaryType", "BOTH"),
                pinCode = str("pinCode", "400001"),
                servicePinCodes = strList("servicePinCodes"),
                locality = str("locality"),
                latitude = dbl("latitude", 19.0760),
                longitude = dbl("longitude", 72.8777),
                rating = dbl("rating", 0.0),
                ratingCount = intVal("ratingCount", 0),
                imageData = strOrNull("imageData"),
                logoData = strOrNull("logoData"),
                cuisineTags = strList("cuisineTags"),
                fssaiLicenseNumber = strOrNull("fssaiLicenseNumber"),
                fssaiVerified = boolVal("fssaiVerified", false),
                complianceNotes = strOrNull("complianceNotes"),
                operatingHours = str("operatingHours", "09:00 AM - 11:00 PM"),
                autoScheduleEnabled = boolVal("autoScheduleEnabled", false),
                openingTimeMinutes = com.example.model.VendorScheduleUtils.clampTimeMinutes(
                    intVal("openingTimeMinutes", com.example.model.VendorScheduleUtils.DEFAULT_OPENING_MINUTES)
                ),
                closingTimeMinutes = com.example.model.VendorScheduleUtils.clampTimeMinutes(
                    intVal("closingTimeMinutes", com.example.model.VendorScheduleUtils.DEFAULT_CLOSING_MINUTES)
                ),
                openDaysOfWeek = if (contains("openDaysOfWeek")) {
                    com.example.model.VendorScheduleUtils.normalizeOpenDays(strList("openDaysOfWeek"), allowEmpty = true)
                } else {
                    com.example.model.VendorScheduleUtils.ALL_DAYS
                },
                deliveryRadiusKm = dbl("deliveryRadiusKm", 8.0),
                defaultPrepTimeMinutes = com.example.model.VendorScheduleUtils.clampPrepMinutes(
                    intVal("defaultPrepTimeMinutes", 20)
                ),
                ordersPaused = boolVal("ordersPaused", false),
                pauseReason = strOrNull("pauseReason"),
                vendorStatus = str("vendorStatus"),
                rejectionReason = strOrNull("rejectionReason"),
                adminStatusOverride = str("adminStatusOverride", "NONE"),
                requireMenuApproval = boolVal("requireMenuApproval", true),
                approved = boolVal("approved", false),
                active = boolVal("active", true),
                blocked = boolVal("blocked", false),
                commissionRate = dbl("commissionRate", 12.0),
                useGlobalCommission = boolVal("useGlobalCommission", true),
                commissionModel = str("commissionModel", "PERCENTAGE"),
                flatCommissionFee = dbl("flatCommissionFee", 0.0),
                calculationBase = str("calculationBase", "SUBTOTAL"),
                payoutCycle = str("payoutCycle", "WEEKLY"),
                minPayoutThreshold = dbl("minPayoutThreshold", 200.0),
                commissionEffectiveFromMillis = longOrNull("commissionEffectiveFromMillis"),
                commissionEffectiveToMillis = longOrNull("commissionEffectiveToMillis"),
                payoutUpiOrBank = strOrNull("payoutUpiOrBank"),
                minOrderAmount = dbl("minOrderAmount", 0.0),
                packagingFee = dbl("packagingFee", 0.0),
                merchantTier = str("merchantTier", "STANDARD"),
                createdAt = getTimestamp("createdAt", ServerTimestampBehavior.ESTIMATE),
                updatedAt = getTimestamp("updatedAt", ServerTimestampBehavior.ESTIMATE)
            )
        }.onFailure { err ->
            Log.w("EmoKartRepository", "Skipping malformed vendor doc $id: ${err.message}")
        }.getOrNull()
    }

    private fun DocumentSnapshot.toProductSafe(): Product? {
        runCatching {
            toObject(Product::class.java, ServerTimestampBehavior.ESTIMATE)
        }.getOrNull()?.let { parsed ->
            return if (parsed.id.isBlank()) parsed.copy(id = id) else parsed
        }
        return runCatching {
            val data = data ?: return null
            fun str(k: String, def: String = ""): String = (data[k] as? String) ?: def
            fun strOrNull(k: String): String? = data[k] as? String
            fun dbl(k: String, def: Double = 0.0): Double = when (val v = data[k]) {
                is Number -> v.toDouble()
                is String -> v.toDoubleOrNull() ?: def
                else -> def
            }
            fun dblOrNull(k: String): Double? = when (val v = data[k]) {
                is Number -> v.toDouble()
                is String -> v.toDoubleOrNull()
                else -> null
            }
            fun intVal(k: String, def: Int = 0): Int = when (val v = data[k]) {
                is Number -> v.toInt()
                is String -> v.toIntOrNull() ?: def
                else -> def
            }
            fun intOrNull(k: String): Int? = when (val v = data[k]) {
                is Number -> v.toInt()
                is String -> v.toIntOrNull()
                else -> null
            }
            fun boolVal(k: String, def: Boolean = false): Boolean = (data[k] as? Boolean) ?: def
            fun strList(k: String): List<String> = (data[k] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            val safeAddons: List<Map<String, Any>> = (data["addons"] as? List<*>)?.mapNotNull { item ->
                val rawMap = item as? Map<*, *> ?: return@mapNotNull null
                val clean = buildMap<String, Any> {
                    rawMap.forEach { (k, v) ->
                        if (k is String && v != null) put(k, v)
                    }
                }
                clean.takeIf { it.isNotEmpty() }
            } ?: emptyList()

            Product(
                id = id,
                vendorId = str("vendorId"),
                vendorName = str("vendorName"),
                ownerAuthUid = str("ownerAuthUid"),
                name = str("name"),
                category = str("category", "FOOD"),
                subCategory = strOrNull("subCategory"),
                foodType = str("foodType", "VEG"),
                description = strOrNull("description"),
                price = dbl("price", 0.0),
                mrpPrice = dblOrNull("mrpPrice"),
                discountPercent = intOrNull("discountPercent"),
                offerTag = strOrNull("offerTag"),
                stockQty = intOrNull("stockQty"),
                unit = str("unit", "1 pack"),
                imageData = strOrNull("imageData"),
                addons = safeAddons,
                pendingMenuReview = boolVal("pendingMenuReview", false),
                pendingPrice = dblOrNull("pendingPrice"),
                pendingName = strOrNull("pendingName"),
                pendingChangeSummary = strOrNull("pendingChangeSummary"),
                approved = boolVal("approved", false),
                available = boolVal("available", true),
                rating = dbl("rating", 0.0),
                ratingCount = intVal("ratingCount", 0),
                pinCodes = strList("pinCodes"),
                createdAt = getTimestamp("createdAt", ServerTimestampBehavior.ESTIMATE),
                updatedAt = getTimestamp("updatedAt", ServerTimestampBehavior.ESTIMATE)
            )
        }.onFailure { err ->
            Log.w("EmoKartRepository", "Skipping malformed product doc $id: ${err.message}")
        }.getOrNull()
    }

    // --- VENDORS ---
    fun observeApprovedVendors(): Flow<List<Vendor>> =
        db.collection("vendors")
            .whereEqualTo("approved", true)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.toVendorSafe() }
                    .filter { !it.blocked }
                    .sortedByDescending { it.rating }
            }
            .handleStreamErrors("vendors")

    fun observeMyVendors(ownerAuthUid: String): Flow<List<Vendor>> =
        db.collection("vendors")
            .whereEqualTo("ownerAuthUid", ownerAuthUid)
            .snapshots()
            .map { snap -> snap.documents.mapNotNull { it.toVendorSafe() } }
            .handleStreamErrors("vendors", ownerAuthUid)

    fun observeAllVendorsForAdmin(): Flow<List<Vendor>> =
        db.collection("vendors")
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.toVendorSafe() }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("vendors")

    suspend fun updateVendorStore(
        vendorId: String,
        shopName: String,
        category: String,
        categories: List<String> = emptyList(),
        dietaryType: String = "BOTH",
        pinCode: String,
        servicePinCodes: List<String>,
        locality: String,
        imageData: String?,
        logoData: String? = null,
        cuisineTags: List<String> = emptyList(),
        fssaiLicenseNumber: String? = null,
        operatingHours: String = "09:00 AM - 11:00 PM",
        autoScheduleEnabled: Boolean = false,
        openingTimeMinutes: Int = com.example.model.VendorScheduleUtils.DEFAULT_OPENING_MINUTES,
        closingTimeMinutes: Int = com.example.model.VendorScheduleUtils.DEFAULT_CLOSING_MINUTES,
        openDaysOfWeek: List<String> = com.example.model.VendorScheduleUtils.ALL_DAYS,
        deliveryRadiusKm: Double = 8.0,
        defaultPrepTimeMinutes: Int = 20,
        payoutUpiOrBank: String? = null,
        ordersPaused: Boolean = false,
        pauseReason: String? = null,
        lat: Double,
        lng: Double,
        active: Boolean,
        includeActiveField: Boolean = true,
        minOrderAmount: Double = 0.0,
        packagingFee: Double = 0.0
    ): Result<Unit> = try {
        requireUserId()
        val pins = com.example.model.VendorDeliveryPinUtils.mergeDeliveryPins(pinCode, servicePinCodes)
        val cleanCats = (categories.ifEmpty { listOf(category) })
            .map { it.trim().uppercase() }
            .filter { it.length >= 2 }
            .distinct()
            .ifEmpty { listOf(category.uppercase()) }
        val cleanDiet = if (dietaryType in listOf("PURE_VEG", "VEG", "NON_VEG", "BOTH")) dietaryType else "BOTH"
        val cleanCuisines = cuisineTags.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(15)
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
        }.take(80)
        val updates = mutableMapOf<String, Any?>(
            "shopName" to shopName.trim(),
            "category" to cleanCats.first(),
            "categories" to cleanCats,
            "dietaryType" to cleanDiet,
            "pinCode" to pinCode.trim(),
            "servicePinCodes" to pins,
            "locality" to locality.trim().ifBlank { "PIN ${pinCode.trim()}" },
            "latitude" to lat,
            "longitude" to lng,
            "cuisineTags" to cleanCuisines,
            "fssaiLicenseNumber" to fssaiLicenseNumber?.trim()?.takeIf { it.isNotBlank() }?.take(40),
            "operatingHours" to formattedHours,
            "autoScheduleEnabled" to autoScheduleEnabled,
            "openingTimeMinutes" to cleanOpenMin,
            "closingTimeMinutes" to cleanCloseMin,
            "openDaysOfWeek" to cleanDays,
            "deliveryRadiusKm" to deliveryRadiusKm.coerceIn(1.0, 50.0),
            "defaultPrepTimeMinutes" to cleanPrep,
            "payoutUpiOrBank" to payoutUpiOrBank?.trim()?.takeIf { it.isNotBlank() }?.take(160),
            "ordersPaused" to ordersPaused,
            "pauseReason" to if (ordersPaused) pauseReason?.trim()?.takeIf { it.isNotBlank() }?.take(160) else null,
            "minOrderAmount" to minOrderAmount.coerceIn(0.0, 100000.0),
            "packagingFee" to packagingFee.coerceIn(0.0, 10000.0),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!imageData.isNullOrBlank()) updates["imageData"] = imageData
        if (!logoData.isNullOrBlank()) updates["logoData"] = logoData
        if (includeActiveField) updates["active"] = active
        db.collection("vendors").document(vendorId).update(updates).await()
        syncVendorProductsPinCodes(vendorId, pins)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "vendors/$vendorId")
        Result.failure(e)
    }

    suspend fun vendorUpdateScheduleAndPrepTime(
        vendorId: String,
        autoScheduleEnabled: Boolean,
        openingTimeMinutes: Int,
        closingTimeMinutes: Int,
        openDaysOfWeek: List<String>,
        defaultPrepTimeMinutes: Int
    ): Result<Unit> = try {
        requireUserId()
        val cleanOpenMin = com.example.model.VendorScheduleUtils.clampTimeMinutes(openingTimeMinutes)
        val cleanCloseMin = com.example.model.VendorScheduleUtils.clampTimeMinutes(closingTimeMinutes)
        val cleanDays = com.example.model.VendorScheduleUtils.normalizeOpenDays(openDaysOfWeek, allowEmpty = true)
        val cleanPrep = com.example.model.VendorScheduleUtils.clampPrepMinutes(defaultPrepTimeMinutes)
        val formattedHours = com.example.model.VendorScheduleUtils.formatOperatingHoursSummary(
            cleanOpenMin,
            cleanCloseMin,
            cleanDays
        ).take(80)
        db.collection("vendors").document(vendorId).update(
            mapOf(
                "autoScheduleEnabled" to autoScheduleEnabled,
                "openingTimeMinutes" to cleanOpenMin,
                "closingTimeMinutes" to cleanCloseMin,
                "openDaysOfWeek" to cleanDays,
                "operatingHours" to formattedHours,
                "defaultPrepTimeMinutes" to cleanPrep,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "vendors/$vendorId")
        Result.failure(e)
    }

    private suspend fun syncVendorProductsPinCodes(vendorId: String, pins: List<String>) {
        if (vendorId.isBlank() || pins.isEmpty()) return
        try {
            val snap = db.collection("products")
                .whereEqualTo("vendorId", vendorId)
                .get()
                .await()
            if (snap.isEmpty) return
            snap.documents.chunked(450).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "pinCodes" to pins,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            android.util.Log.w("EmoKartRepo", "syncVendorProductsPinCodes skipped for $vendorId: ${e.message}")
        }
    }

    suspend fun vendorToggleStoreOpen(vendor: Vendor, open: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("vendors").document(vendor.id).update(
            mapOf(
                "active" to open,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "vendors/${vendor.id}")
        Result.failure(e)
    }

    suspend fun vendorTogglePauseOrders(vendor: Vendor, paused: Boolean, reason: String?): Result<Unit> = try {
        requireUserId()
        val updates = mapOf<String, Any?>(
            "ordersPaused" to paused,
            "pauseReason" to if (paused) reason?.trim()?.takeIf { it.isNotBlank() }?.take(160) else null,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("vendors").document(vendor.id).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "vendors/${vendor.id}")
        Result.failure(e)
    }

    suspend fun adminUpdateVendor(
        vendorId: String,
        approved: Boolean,
        blocked: Boolean,
        commissionRate: Double
    ): Result<Unit> = try {
        requireUserId()
        val derivedStatus = when {
            blocked -> "SUSPENDED"
            approved -> "ACTIVE"
            else -> "PENDING_APPROVAL"
        }
        db.collection("vendors").document(vendorId).update(
            mapOf(
                "approved" to approved,
                "blocked" to blocked,
                "vendorStatus" to derivedStatus,
                "commissionRate" to commissionRate.coerceIn(0.0, 60.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "vendors/$vendorId")
        Result.failure(e)
    }

    suspend fun adminUpdateVendorGovernance(
        vendor: Vendor,
        vendorStatus: String,
        approved: Boolean,
        blocked: Boolean,
        fssaiVerified: Boolean,
        complianceNotes: String?,
        adminStatusOverride: String,
        requireMenuApproval: Boolean,
        rejectionReason: String?,
        actionType: String,
        auditSummary: String,
        auditDetails: String? = null,
        actorName: String = "Admin"
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanStatus = vendorStatus.trim().uppercase()
            .takeIf { it in listOf("PENDING_APPROVAL", "ACTIVE", "SUSPENDED", "REJECTED") }
            ?: vendor.effectiveLifecycleStatus()
        val cleanOverride = adminStatusOverride.trim().uppercase()
            .takeIf { it in listOf("NONE", "FORCE_OPEN", "FORCE_CLOSED") }
            ?: "NONE"
        val effectiveActive = when (cleanOverride) {
            "FORCE_OPEN" -> true
            "FORCE_CLOSED" -> false
            else -> vendor.active
        }
        val updates = mutableMapOf<String, Any?>(
            "vendorStatus" to cleanStatus,
            "approved" to approved,
            "blocked" to blocked,
            "active" to effectiveActive,
            "fssaiVerified" to fssaiVerified,
            "complianceNotes" to complianceNotes?.trim()?.takeIf { it.isNotBlank() }?.take(300),
            "adminStatusOverride" to cleanOverride,
            "requireMenuApproval" to requireMenuApproval,
            "rejectionReason" to if (cleanStatus == "REJECTED") rejectionReason?.trim()?.takeIf { it.isNotBlank() }?.take(300) else null,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("vendors").document(vendor.id).update(updates).await()

        // Keep owner account approved/blocked in sync when linked to an account doc
        if (vendor.accountId.isNotBlank() && vendor.accountId != "admin_seed") {
            try {
                db.collection("accounts").document(vendor.accountId).update(
                    mapOf(
                        "approved" to approved,
                        "blocked" to blocked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
            }
        }

        val shouldNotifyVendor = vendor.ownerAuthUid.isNotBlank() &&
            vendor.ownerAuthUid != uid &&
            vendor.id != PasswordHasher.DEV_BYPASS_VENDOR_ID
        if (shouldNotifyVendor) {
            val friendlyBody = when (actionType.trim().uppercase()) {
                "STORE_OVERRIDE_CHANGED" -> when (cleanOverride) {
                    "FORCE_OPEN" -> "${vendor.shopName} has been set to Open by Admin."
                    "FORCE_CLOSED" -> "${vendor.shopName} has been temporarily set to Closed by Admin."
                    else -> "${vendor.shopName} is back on its normal operating schedule."
                }
                else -> auditSummary
            }
            sendNotification(
                recipientAuthUid = vendor.ownerAuthUid,
                orderId = vendor.id,
                title = "Store Update: ${vendor.shopName}",
                body = friendlyBody,
                type = actionType,
                targetRole = "VENDOR"
            )
        }

        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = actionType,
            targetVendorId = vendor.id,
            targetVendorName = vendor.shopName,
            targetEntityId = vendor.id,
            summary = auditSummary,
            details = auditDetails
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "vendors/${vendor.id}")
        Result.failure(e)
    }

    suspend fun adminUpdateVendorStoreDetails(
        vendorId: String,
        shopName: String,
        categories: List<String>,
        dietaryType: String,
        pinCode: String,
        servicePinCodes: List<String> = emptyList(),
        locality: String = "",
        approved: Boolean,
        blocked: Boolean,
        active: Boolean = true,
        commissionRate: Double,
        merchantTier: String = "STANDARD",
        minOrderAmount: Double = 0.0,
        packagingFee: Double = 0.0
    ): Result<Unit> = try {
        requireUserId()
        val cleanCats = categories.map { it.trim().uppercase() }.filter { it.length >= 2 }.distinct().ifEmpty { listOf("FOOD") }
        val cleanDiet = if (dietaryType in listOf("PURE_VEG", "VEG", "NON_VEG", "BOTH")) dietaryType else "BOTH"
        val cleanTier = if (merchantTier in listOf("STANDARD", "GOLD", "PLATINUM")) merchantTier else "STANDARD"
        val cleanPins = com.example.model.VendorDeliveryPinUtils.mergeDeliveryPins(pinCode, servicePinCodes)
        val updates = mutableMapOf<String, Any>(
            "shopName" to shopName.trim(),
            "category" to cleanCats.first(),
            "categories" to cleanCats,
            "dietaryType" to cleanDiet,
            "pinCode" to pinCode.trim(),
            "servicePinCodes" to cleanPins,
            "approved" to approved,
            "blocked" to blocked,
            "active" to active,
            "commissionRate" to commissionRate.coerceIn(0.0, 60.0),
            "merchantTier" to cleanTier,
            "minOrderAmount" to minOrderAmount.coerceIn(0.0, 100000.0),
            "packagingFee" to packagingFee.coerceIn(0.0, 10000.0),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (locality.trim().isNotEmpty()) {
            updates["locality"] = locality.trim()
        }
        db.collection("vendors").document(vendorId).update(updates).await()
        syncVendorProductsPinCodes(vendorId, cleanPins)
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "vendors/$vendorId")
        Result.failure(e)
    }

    // --- PRODUCTS ---
    fun observeApprovedProducts(): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("approved", true)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.toProductSafe() }
                    .sortedByDescending { it.rating }
            }
            .handleStreamErrors("products")

    fun observeMyProducts(ownerAuthUid: String): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("ownerAuthUid", ownerAuthUid)
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.toProductSafe() }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("products", ownerAuthUid)

    fun observeAllProductsForAdmin(): Flow<List<Product>> =
        db.collection("products")
            .snapshots()
            .map { snap ->
                snap.documents
                    .mapNotNull { it.toProductSafe() }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("products")

    suspend fun addProduct(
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
        addons: List<ProductAddon> = emptyList(),
        available: Boolean = true,
        preApproved: Boolean = false
    ): Result<Unit> = try {
        val uid = requireUserId()
        val prodId = newId("prd")
        val cleanFoodType = if (foodType.equals("NON_VEG", ignoreCase = true)) "NON_VEG" else "VEG"
        val resolvedMrp = mrpPrice?.takeIf { it >= price && it > 0.0 }
        val resolvedDiscount = discountPercent?.coerceIn(0, 95)
            ?: if (resolvedMrp != null && resolvedMrp > price) (((resolvedMrp - price) / resolvedMrp) * 100.0).toInt().coerceIn(0, 95) else null
        val cleanOfferTag = offerTag?.trim()?.takeIf { it.isNotBlank() }?.take(60)
        val cleanAddons = addons.filter { it.name.isNotBlank() }.take(20).map { it.toMap() }
        val payload = mapOf(
            "vendorId" to vendor.id,
            "vendorName" to vendor.shopName,
            "ownerAuthUid" to uid,
            "name" to name.trim(),
            "category" to category.trim().uppercase(),
            "subCategory" to subCategory?.trim()?.takeIf { it.isNotBlank() },
            "foodType" to cleanFoodType,
            "description" to description?.trim()?.takeIf { it.isNotBlank() },
            "price" to price,
            "mrpPrice" to resolvedMrp,
            "discountPercent" to resolvedDiscount,
            "offerTag" to cleanOfferTag,
            "stockQty" to stockQty?.coerceIn(0, 100000),
            "unit" to unit.trim().ifBlank { "1 pack" },
            "imageData" to imageData?.takeIf { it.isNotBlank() },
            "addons" to cleanAddons,
            "pendingMenuReview" to !preApproved,
            "pendingChangeSummary" to if (!preApproved) "New menu item awaiting Admin approval" else null,
            "approved" to preApproved,
            "available" to available,
            "rating" to 0.0,
            "ratingCount" to 0,
            "pinCodes" to vendor.effectiveServicePinCodes(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("products").document(prodId).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "products")
        Result.failure(e)
    }

    suspend fun vendorUpdateProduct(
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
    ): Result<Boolean> = try {
        requireUserId()
        val cleanName = name.trim()
        val cleanFoodType = if (foodType.equals("NON_VEG", ignoreCase = true)) "NON_VEG" else "VEG"
        val cleanOfferTag = offerTag?.trim()?.takeIf { it.isNotBlank() }?.take(60)
        val cleanAddons = addons.filter { it.name.isNotBlank() }.take(20).map { it.toMap() }
        val priceChanged = kotlin.math.abs(price - product.price) > 0.009
        val nameChanged = !cleanName.equals(product.name, ignoreCase = false)
        val requiresReview = vendor.requireMenuApproval && product.approved && (priceChanged || nameChanged)

        val updates = mutableMapOf<String, Any?>(
            "category" to category.trim().uppercase(),
            "subCategory" to subCategory?.trim()?.takeIf { it.isNotBlank() },
            "foodType" to cleanFoodType,
            "description" to description?.trim()?.takeIf { it.isNotBlank() },
            "offerTag" to cleanOfferTag,
            "stockQty" to stockQty?.coerceIn(0, 100000),
            "unit" to unit.trim().ifBlank { "1 pack" },
            "addons" to cleanAddons,
            "available" to available,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!imageData.isNullOrBlank()) {
            updates["imageData"] = imageData
        }
        val resolvedMrp = mrpPrice?.takeIf { it >= price && it > 0.0 }
        val resolvedDiscount = discountPercent?.coerceIn(0, 95)
            ?: if (resolvedMrp != null && resolvedMrp > price) {
                (((resolvedMrp - price) / resolvedMrp) * 100.0).toInt().coerceIn(0, 95)
            } else null

        if (requiresReview) {
            val summaryParts = mutableListOf<String>()
            if (nameChanged) summaryParts += "Name: '${product.name}' -> '$cleanName'"
            if (priceChanged) summaryParts += "Price: ${FormatUtils.inr(product.price)} -> ${FormatUtils.inr(price)}"
            updates["pendingMenuReview"] = true
            updates["pendingPrice"] = if (priceChanged) price else null
            updates["pendingName"] = if (nameChanged) cleanName else null
            updates["pendingChangeSummary"] = summaryParts.joinToString(" | ").take(240)
            updates["mrpPrice"] = resolvedMrp
            updates["discountPercent"] = resolvedDiscount
        } else {
            updates["name"] = cleanName
            updates["price"] = price
            updates["mrpPrice"] = resolvedMrp
            updates["discountPercent"] = resolvedDiscount
        }
        db.collection("products").document(product.id).update(updates).await()
        Result.success(requiresReview)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "products/${product.id}")
        Result.failure(e)
    }

    suspend fun vendorToggleProductAvailability(productId: String, available: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("products").document(productId).update(
            mapOf("available" to available, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "products/$productId")
        Result.failure(e)
    }

    suspend fun adminReviewMenuChange(
        product: Product,
        approve: Boolean,
        note: String? = null,
        actorName: String = "Admin"
    ): Result<Unit> = try {
        val uid = requireUserId()
        val updates = mutableMapOf<String, Any?>(
            "pendingMenuReview" to false,
            "pendingPrice" to null,
            "pendingName" to null,
            "pendingChangeSummary" to null,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (approve) {
            updates["approved"] = true
            product.pendingPrice?.takeIf { it > 0.0 }?.let { newP ->
                updates["price"] = newP
                val mrp = product.mrpPrice
                if (mrp != null && mrp > newP) {
                    updates["discountPercent"] = (((mrp - newP) / mrp) * 100.0).toInt().coerceIn(0, 95)
                }
            }
            product.pendingName?.takeIf { it.trim().length >= 2 }?.let { newN ->
                updates["name"] = newN.trim()
            }
        }
        db.collection("products").document(product.id).update(updates).await()

        val summary = if (approve) {
            "Approved menu item/change for '${product.name}' (${product.pendingChangeSummary ?: "New listing"})"
        } else {
            "Rejected menu change for '${product.name}'${note?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: ""}"
        }
        if (product.ownerAuthUid.isNotBlank() &&
            product.ownerAuthUid != uid &&
            product.vendorId != PasswordHasher.DEV_BYPASS_VENDOR_ID
        ) {
            sendNotification(
                recipientAuthUid = product.ownerAuthUid,
                orderId = product.id,
                title = if (approve) "Menu Change Approved" else "Menu Change Rejected",
                body = summary,
                type = if (approve) "MENU_CHANGE_APPROVED" else "MENU_CHANGE_REJECTED",
                targetRole = "VENDOR"
            )
        }
        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = if (approve) "MENU_CHANGE_APPROVED" else "MENU_CHANGE_REJECTED",
            targetVendorId = product.vendorId,
            targetVendorName = product.vendorName,
            targetEntityId = product.id,
            summary = summary,
            details = note?.trim()?.takeIf { it.isNotBlank() }
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "products/${product.id}")
        Result.failure(e)
    }

    suspend fun adminUpdateProductFull(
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
    ): Result<Unit> = try {
        requireUserId()
        val cleanFoodType = if (foodType.equals("NON_VEG", ignoreCase = true)) "NON_VEG" else "VEG"
        val resolvedMrp = mrpPrice?.takeIf { it >= price && it > 0.0 }
        val resolvedDiscount = discountPercent?.coerceIn(0, 95)
            ?: if (resolvedMrp != null && resolvedMrp > price) (((resolvedMrp - price) / resolvedMrp) * 100.0).toInt().coerceIn(0, 95) else null
        val updates = mutableMapOf<String, Any?>(
            "name" to name.trim(),
            "category" to category.trim().uppercase(),
            "subCategory" to subCategory?.trim()?.takeIf { it.isNotBlank() },
            "foodType" to cleanFoodType,
            "description" to description?.trim()?.takeIf { it.isNotBlank() },
            "price" to price,
            "mrpPrice" to resolvedMrp,
            "discountPercent" to resolvedDiscount,
            "stockQty" to stockQty?.coerceIn(0, 100000),
            "unit" to unit.trim().ifBlank { "1 pack" },
            "available" to available,
            "approved" to approved,
            "pendingMenuReview" to false,
            "pendingPrice" to null,
            "pendingName" to null,
            "pendingChangeSummary" to null,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (!imageData.isNullOrBlank()) {
            updates["imageData"] = imageData
        }
        db.collection("products").document(productId).update(updates).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "products/$productId")
        Result.failure(e)
    }

    suspend fun adminApproveProduct(productId: String, approved: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("products").document(productId).update(
            mapOf(
                "approved" to approved,
                "pendingMenuReview" to false,
                "pendingChangeSummary" to null,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "products/$productId")
        Result.failure(e)
    }

    suspend fun adminUpdateProductFoodType(productId: String, foodType: String): Result<Unit> = try {
        requireUserId()
        val cleanFoodType = if (foodType.equals("NON_VEG", ignoreCase = true)) "NON_VEG" else "VEG"
        db.collection("products").document(productId).update(
            mapOf("foodType" to cleanFoodType, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "products/$productId")
        Result.failure(e)
    }

    suspend fun deleteProduct(productId: String): Result<Unit> = try {
        requireUserId()
        db.collection("products").document(productId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "products/$productId")
        Result.failure(e)
    }

    // --- CATEGORIES, SUB-CATEGORIES & APP BANNERS ---
    fun observeActiveCatalogCategories(): Flow<List<CatalogCategory>> =
        db.collection("catalog_categories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(CatalogCategory::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .handleStreamErrors("catalog_categories")

    fun observeAllCatalogCategoriesForAdmin(): Flow<List<CatalogCategory>> =
        db.collection("catalog_categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(CatalogCategory::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .handleStreamErrors("catalog_categories")

    suspend fun saveCatalogCategory(
        existingId: String?,
        code: String,
        name: String,
        iconName: String,
        imageData: String?,
        active: Boolean,
        sortOrder: Int,
        slug: String = "",
        description: String? = null,
        imageUrl: String? = null
    ): Result<Unit> = try {
        requireUserId()
        val cleanName = name.trim().take(60)
        val cleanCode = code.trim().ifBlank { CatalogValidationUtils.toCategoryCode(cleanName) }
            .uppercase().replace(" ", "_").take(40)
        val cleanSlug = slug.trim().ifBlank { CatalogValidationUtils.toSlug(cleanName) }.take(60)
        val cleanIcon = iconName.trim().ifBlank { "Storefront" }
        val docId = existingId?.takeIf { it.isNotBlank() } ?: newId("cat")
        val existingCreatedAt = if (!existingId.isNullOrBlank()) {
            db.collection("catalog_categories").document(docId).get().await().getTimestamp("createdAt")
        } else null
        val payload = mutableMapOf<String, Any>(
            "code" to cleanCode,
            "name" to cleanName,
            "slug" to cleanSlug,
            "iconName" to cleanIcon,
            "active" to active,
            "sortOrder" to sortOrder.coerceIn(0, 1000),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        description?.trim()?.takeIf { it.isNotBlank() }?.let { payload["description"] = it.take(300) }
        imageUrl?.trim()?.takeIf { it.isNotBlank() }?.let { payload["imageUrl"] = it.take(400) }
        if (!imageData.isNullOrBlank()) payload["imageData"] = imageData
        db.collection("catalog_categories").document(docId).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "catalog_categories")
        Result.failure(e)
    }

    suspend fun toggleCatalogCategoryActive(
        category: CatalogCategory,
        active: Boolean,
        cascadeToChildren: Boolean
    ): Result<Unit> = try {
        requireUserId()
        db.collection("catalog_categories").document(category.id).update(
            mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        if (cascadeToChildren) {
            val childDocs = db.collection("catalog_subcategories")
                .whereEqualTo("categoryCode", category.code.uppercase())
                .get()
                .await()
            for (doc in childDocs.documents) {
                doc.reference.update(
                    mapOf("active" to active, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "catalog_categories/${category.id}")
        Result.failure(e)
    }

    suspend fun updateCatalogCategorySortOrder(categoryId: String, sortOrder: Int): Result<Unit> = try {
        requireUserId()
        db.collection("catalog_categories").document(categoryId).update(
            mapOf("sortOrder" to sortOrder.coerceIn(0, 1000), "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "catalog_categories/$categoryId")
        Result.failure(e)
    }

    suspend fun deleteCatalogCategory(categoryId: String): Result<Unit> = try {
        requireUserId()
        db.collection("catalog_categories").document(categoryId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "catalog_categories/$categoryId")
        Result.failure(e)
    }

    suspend fun deleteCatalogCategoryWithCascade(
        category: CatalogCategory,
        deleteChildren: Boolean
    ): Result<Int> = try {
        requireUserId()
        val childDocs = db.collection("catalog_subcategories")
            .whereEqualTo("categoryCode", category.code.uppercase())
            .get()
            .await()
        var affectedChildren = 0
        for (doc in childDocs.documents) {
            if (deleteChildren) {
                doc.reference.delete().await()
            } else {
                doc.reference.update(
                    mapOf("active" to false, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
            affectedChildren++
        }
        db.collection("catalog_categories").document(category.id).delete().await()
        Result.success(affectedChildren)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "catalog_categories/${category.id}")
        Result.failure(e)
    }

    fun observeActiveCatalogSubCategories(): Flow<List<CatalogSubCategory>> =
        db.collection("catalog_subcategories")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(CatalogSubCategory::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .handleStreamErrors("catalog_subcategories")

    fun observeAllCatalogSubCategoriesForAdmin(): Flow<List<CatalogSubCategory>> =
        db.collection("catalog_subcategories")
            .snapshots()
            .map { snap ->
                snap.toObjects(CatalogSubCategory::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .handleStreamErrors("catalog_subcategories")

    suspend fun saveCatalogSubCategory(
        existingId: String?,
        categoryCode: String,
        categoryName: String,
        name: String,
        iconName: String,
        imageData: String?,
        active: Boolean,
        sortOrder: Int,
        categoryId: String = "",
        slug: String = "",
        description: String? = null,
        imageUrl: String? = null
    ): Result<Unit> = try {
        requireUserId()
        val cleanName = name.trim().take(60)
        val cleanSlug = slug.trim().ifBlank { CatalogValidationUtils.toSlug(cleanName) }.take(60)
        val docId = existingId?.takeIf { it.isNotBlank() } ?: newId("sub")
        val existingCreatedAt = if (!existingId.isNullOrBlank()) {
            db.collection("catalog_subcategories").document(docId).get().await().getTimestamp("createdAt")
        } else null
        val payload = mutableMapOf<String, Any>(
            "categoryCode" to categoryCode.trim().uppercase(),
            "categoryName" to categoryName.trim(),
            "name" to cleanName,
            "slug" to cleanSlug,
            "iconName" to iconName.trim().ifBlank { "Category" },
            "active" to active,
            "sortOrder" to sortOrder.coerceIn(0, 1000),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (categoryId.isNotBlank()) payload["categoryId"] = categoryId.trim()
        description?.trim()?.takeIf { it.isNotBlank() }?.let { payload["description"] = it.take(300) }
        imageUrl?.trim()?.takeIf { it.isNotBlank() }?.let { payload["imageUrl"] = it.take(400) }
        if (!imageData.isNullOrBlank()) payload["imageData"] = imageData
        db.collection("catalog_subcategories").document(docId).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "catalog_subcategories")
        Result.failure(e)
    }

    suspend fun updateCatalogSubCategorySortOrder(subCategoryId: String, sortOrder: Int): Result<Unit> = try {
        requireUserId()
        db.collection("catalog_subcategories").document(subCategoryId).update(
            mapOf("sortOrder" to sortOrder.coerceIn(0, 1000), "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "catalog_subcategories/$subCategoryId")
        Result.failure(e)
    }

    suspend fun deleteCatalogSubCategory(subCategoryId: String): Result<Unit> = try {
        requireUserId()
        db.collection("catalog_subcategories").document(subCategoryId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "catalog_subcategories/$subCategoryId")
        Result.failure(e)
    }

    suspend fun seedSampleCategoriesAndSubcategories(): Result<Unit> = try {
        requireUserId()
        data class SeedCat(
            val code: String,
            val name: String,
            val desc: String,
            val icon: String,
            val order: Int,
            val subs: List<Triple<String, String, String>> // name, desc, icon
        )
        val seeds = listOf(
            SeedCat(
                code = "FOOD",
                name = "Food",
                desc = "Freshly prepared meals, biryani, thalis & restaurant specials",
                icon = "Restaurant",
                order = 0,
                subs = listOf(
                    Triple("Biryani", "Aromatic dum biryani & pulao bowls", "Restaurant"),
                    Triple("South Indian", "Dosa, idli, vada & filter coffee combos", "Restaurant"),
                    Triple("Pizza", "Wood-fired & hand-tossed gourmet pizzas", "LocalPizza"),
                    Triple("Burgers", "Crispy & grilled gourmet burgers", "Fastfood")
                )
            ),
            SeedCat(
                code = "GROCERY",
                name = "Grocery",
                desc = "Daily kirana essentials, staples, oils & pantry supplies",
                icon = "ShoppingBasket",
                order = 1,
                subs = listOf(
                    Triple("Rice & Grains", "Basmati rice, atta & whole grains", "ShoppingBasket"),
                    Triple("Pulses & Dal", "Toor, moong, masoor & organic dals", "ShoppingBasket"),
                    Triple("Dairy & Breakfast", "Milk, curd, paneer & cereals", "LocalCafe")
                )
            ),
            SeedCat(
                code = "BAKERY",
                name = "Bakery",
                desc = "Artisan cakes, pastries, breads & festive mithai",
                icon = "BakeryDining",
                order = 2,
                subs = listOf(
                    Triple("Cakes", "Celebration & eggless truffle cakes", "Cake"),
                    Triple("Breads & Puffs", "Croissants, buns & flaky snacks", "BakeryDining")
                )
            ),
            SeedCat(
                code = "VEGETABLES",
                name = "Vegetables",
                desc = "Farm-fresh daily sabzi, leafy greens & seasonal fruits",
                icon = "Eco",
                order = 3,
                subs = listOf(
                    Triple("Daily Veggies", "Tomatoes, onions, potatoes & okra", "Eco"),
                    Triple("Exotic Greens", "Broccoli, lettuce, herbs & salads", "Spa")
                )
            ),
            SeedCat(
                code = "BEVERAGES",
                name = "Beverages",
                desc = "Hot coffee, chilled coolers, shakes & fresh cold-pressed juices",
                icon = "LocalCafe",
                order = 4,
                subs = listOf(
                    Triple("Hot Coffee", "Espresso, cappuccino & South Indian filter coffee", "LocalCafe"),
                    Triple("Cold Drinks", "Chilled sodas, iced teas & mojitos", "LocalDrink"),
                    Triple("Juices", "Freshly squeezed fruit & detox juices", "LocalDrink")
                )
            ),
            SeedCat(
                code = "MAINS",
                name = "Mains",
                desc = "Hearty pizzas, burgers, pastas & chef signature platters",
                icon = "Fastfood",
                order = 5,
                subs = listOf(
                    Triple("Pizza", "Artisan thin-crust & cheese burst pizzas", "LocalPizza"),
                    Triple("Burgers", "Double-patty & crispy veg burgers", "Fastfood"),
                    Triple("Biryani", "Royal Hyderabadi & Lucknowi biryanis", "Restaurant")
                )
            )
        )

        val existingCats = db.collection("catalog_categories").get().await()
            .toObjects(CatalogCategory::class.java)
            .associateBy { it.code.uppercase() }
        val existingSubs = db.collection("catalog_subcategories").get().await()
            .toObjects(CatalogSubCategory::class.java)

        for (cat in seeds) {
            val catDocId = existingCats[cat.code]?.id ?: "cat_${cat.code.lowercase()}"
            if (existingCats[cat.code] == null) {
                db.collection("catalog_categories").document(catDocId).set(
                    mapOf(
                        "code" to cat.code,
                        "name" to cat.name,
                        "slug" to CatalogValidationUtils.toSlug(cat.name),
                        "description" to cat.desc,
                        "iconName" to cat.icon,
                        "active" to true,
                        "sortOrder" to cat.order,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            cat.subs.forEachIndexed { idx, (subName, subDesc, subIcon) ->
                val exists = existingSubs.any {
                    it.categoryCode.equals(cat.code, ignoreCase = true) &&
                        it.name.equals(subName, ignoreCase = true)
                }
                if (!exists) {
                    val subDocId = "sub_${cat.code.lowercase()}_${CatalogValidationUtils.toSlug(subName).replace("-", "_")}"
                    db.collection("catalog_subcategories").document(subDocId).set(
                        mapOf(
                            "categoryId" to catDocId,
                            "categoryCode" to cat.code,
                            "categoryName" to cat.name,
                            "name" to subName,
                            "slug" to CatalogValidationUtils.toSlug(subName),
                            "description" to subDesc,
                            "iconName" to subIcon,
                            "active" to true,
                            "sortOrder" to idx,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "catalog_categories")
        Result.failure(e)
    }

    fun observeActiveAppBanners(): Flow<List<AppBanner>> =
        db.collection("app_banners")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppBanner::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
                    .take(10)
            }
            .handleStreamErrors("app_banners")

    fun observeAllAppBannersForAdmin(): Flow<List<AppBanner>> =
        db.collection("app_banners")
            .snapshots()
            .map { snap ->
                snap.toObjects(AppBanner::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .handleStreamErrors("app_banners")

    suspend fun saveAppBanner(
        existingId: String?,
        title: String,
        subtitle: String?,
        badgeText: String?,
        targetCategoryCode: String?,
        imageData: String?,
        active: Boolean,
        sortOrder: Int
    ): Result<Unit> = try {
        requireUserId()
        if (existingId.isNullOrBlank()) {
            val currentCount = db.collection("app_banners").get().await().size()
            if (currentCount >= 10) {
                return Result.failure(IllegalStateException("Maximum 10 app banners allowed. Edit or delete an existing banner."))
            }
        }
        val docId = existingId?.takeIf { it.isNotBlank() } ?: newId("ban")
        val existingCreatedAt = if (!existingId.isNullOrBlank()) {
            db.collection("app_banners").document(docId).get().await().getTimestamp("createdAt")
        } else null
        val payload = mutableMapOf<String, Any>(
            "title" to title.trim().take(120),
            "active" to active,
            "sortOrder" to sortOrder.coerceIn(1, 10),
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        subtitle?.trim()?.takeIf { it.isNotBlank() }?.let { payload["subtitle"] = it.take(240) }
        badgeText?.trim()?.takeIf { it.isNotBlank() }?.let { payload["badgeText"] = it.take(40) }
        targetCategoryCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() }?.let { payload["targetCategoryCode"] = it.take(40) }
        if (!imageData.isNullOrBlank()) payload["imageData"] = imageData
        db.collection("app_banners").document(docId).set(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_banners")
        Result.failure(e)
    }

    suspend fun deleteAppBanner(bannerId: String): Result<Unit> = try {
        requireUserId()
        db.collection("app_banners").document(bannerId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "app_banners/$bannerId")
        Result.failure(e)
    }

    fun observeBannerDisplaySettings(): Flow<BannerDisplaySettings> =
        db.collection("app_settings")
            .document("banner_settings")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) BannerDisplaySettings()
                else snap.toObject(BannerDisplaySettings::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: BannerDisplaySettings()
            }
            .handleStreamErrors("banner_settings")

    suspend fun saveBannerDisplaySettings(settings: BannerDisplaySettings): Result<Unit> = try {
        requireUserId()
        val resolvedMode = BannerScrollMode.fromCode(settings.scrollMode).code
        val clampedInterval = settings.intervalSeconds.coerceIn(2, 15)
        db.collection("app_settings").document("banner_settings").set(
            mapOf(
                "scrollMode" to resolvedMode,
                "autoPlayEnabled" to settings.autoPlayEnabled,
                "intervalSeconds" to clampedInterval,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/banner_settings")
        Result.failure(e)
    }

    fun observeWhatsAppAuthConfig(): Flow<WhatsAppAuthConfig> =
        db.collection("app_settings")
            .document("whatsapp_auth_config")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) WhatsAppAuthConfig()
                else snap.toObject(WhatsAppAuthConfig::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?: WhatsAppAuthConfig()
            }
            .handleStreamErrors("whatsapp_auth_config")

    suspend fun saveWhatsAppAuthConfig(config: WhatsAppAuthConfig): Result<Unit> = try {
        requireAdminGoogleUid()
        val cleanProxy = config.backendProxyBaseUrl.trim().take(300)
        if (cleanProxy.isNotEmpty() && !cleanProxy.startsWith("https://", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Backend Proxy URL must start with https:// (or leave blank)."))
        }
        val cleanApiVersion = com.example.auth.Fast2SmsWhatsAppAuthService.sanitizeGraphVersion(config.metaApiVersion)
        db.collection("app_settings").document("whatsapp_auth_config").set(
            mapOf(
                "enabled" to config.enabled,
                "requireOnRegistration" to config.requireOnRegistration,
                "apiMode" to Fast2SmsAuthMode.fromCode(config.apiMode).code,
                "otpTemplateId" to config.otpTemplateId.trim().take(120),
                "smartOtpVariablesValues" to config.smartOtpVariablesValues.trim().take(200),
                "whatsappMessageId" to config.whatsappMessageId.trim().take(120),
                "whatsappPhoneNumberId" to config.whatsappPhoneNumberId.trim().take(120),
                "metaTemplateName" to config.metaTemplateName.trim().take(120),
                "metaLanguageCode" to config.metaLanguageCode.trim().ifBlank { "en_US" }.take(20),
                "metaApiVersion" to cleanApiVersion,
                "otpLength" to config.otpLength.coerceIn(4, 8),
                "otpExpiryMinutes" to config.otpExpiryMinutes.coerceIn(1, 15),
                "resendCooldownSeconds" to config.resendCooldownSeconds.coerceIn(15, 120),
                "backendProxyBaseUrl" to cleanProxy,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/whatsapp_auth_config")
        Result.failure(e)
    }

    suspend fun saveFast2SmsSecretVault(
        encryptedApiKey: String,
        maskedApiKey: String,
        encryptionVersion: String
    ): Result<Unit> = try {
        requireAdminGoogleUid()
        db.collection("admin_gateway_secrets").document("whatsapp_auth").set(
            mapOf(
                "fast2smsApiKeyEnc" to encryptedApiKey.trim().take(2000),
                "fast2smsApiKeyMask" to maskedApiKey.trim().take(40),
                "encryptionVersion" to encryptionVersion.trim().ifBlank { "AES256-GCM-v1" }.take(60),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "admin_gateway_secrets/whatsapp_auth")
        Result.failure(e)
    }

    suspend fun loadFast2SmsSecretVaultMask(): String = try {
        requireAdminGoogleUid()
        val snap = db.collection("admin_gateway_secrets").document("whatsapp_auth").get().await()
        if (snap.exists()) snap.getString("fast2smsApiKeyMask")?.trim().orEmpty() else ""
    } catch (_: Exception) {
        ""
    }

    // --- ADMIN COUPONS, OFFERS & LOCATION DISCOUNTS ---
    fun observeActiveCoupons(): Flow<List<CouponOffer>> =
        db.collection("coupons")
            .whereEqualTo("active", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(CouponOffer::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("coupons")

    fun observeAllCouponsForAdmin(): Flow<List<CouponOffer>> =
        db.collection("coupons")
            .snapshots()
            .map { snap ->
                snap.toObjects(CouponOffer::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("coupons")

    suspend fun saveCouponOffer(
        existingId: String?,
        code: String,
        title: String,
        description: String?,
        discountType: String,
        discountValue: Double,
        maxDiscountAmount: Double,
        minOrderAmount: Double,
        locationScope: String,
        targetPinCodes: List<String>,
        targetCityAreas: List<String>,
        applicableCategoryCode: String?,
        usageLimit: Int,
        expiresAtMillis: Long,
        active: Boolean,
        badgeText: String?
    ): Result<Unit> = try {
        val uid = requireAdminGoogleUid()
        val cleanCode = code.trim().uppercase().replace(" ", "")
        if (cleanCode.length !in 3..24) {
            return Result.failure(IllegalArgumentException("Coupon code must be 3–24 characters."))
        }
        if (title.trim().length < 2) {
            return Result.failure(IllegalArgumentException("Offer title is required."))
        }
        val cleanType = when (discountType.trim().uppercase()) {
            "PERCENTAGE", "FLAT", "FREE_DELIVERY" -> discountType.trim().uppercase()
            else -> "PERCENTAGE"
        }
        if (cleanType == "PERCENTAGE" && (discountValue <= 0.0 || discountValue > 100.0)) {
            return Result.failure(IllegalArgumentException("Percentage discount must be between 1% and 100%."))
        }
        if (cleanType == "FLAT" && discountValue <= 0.0) {
            return Result.failure(IllegalArgumentException("Flat discount must be greater than ₹0."))
        }
        val cleanScope = when (locationScope.trim().uppercase()) {
            "PIN_CODES", "CITY_AREA", "ALL" -> locationScope.trim().uppercase()
            else -> "ALL"
        }
        val cleanPins = targetPinCodes.map { it.trim() }.filter { FormatUtils.isValidIndianPin(it) }.distinct().take(50)
        val cleanAreas = targetCityAreas.map { it.trim() }.filter { it.length >= 2 }.distinct().take(30)
        if (cleanScope == "PIN_CODES" && cleanPins.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter at least one valid 6-digit Indian PIN code."))
        }
        if (cleanScope == "CITY_AREA" && cleanAreas.isEmpty()) {
            return Result.failure(IllegalArgumentException("Enter at least one city or locality name."))
        }

        // Prevent duplicate coupon codes across different documents
        val dupSnap = db.collection("coupons").whereEqualTo("code", cleanCode).get().await()
        val hasConflict = dupSnap.documents.any { it.id != existingId }
        if (hasConflict) {
            return Result.failure(IllegalArgumentException("Coupon code '$cleanCode' already exists."))
        }

        val docId = existingId?.takeIf { it.isNotBlank() } ?: newId("cpn")
        val existingDoc = if (!existingId.isNullOrBlank()) {
            db.collection("coupons").document(docId).get().await()
        } else null
        val existingCreatedAt = existingDoc?.getTimestamp("createdAt")
        val existingUsedCount = existingDoc?.getLong("usedCount")?.toInt() ?: 0

        val payload = mutableMapOf<String, Any>(
            "code" to cleanCode,
            "title" to title.trim().take(120),
            "discountType" to cleanType,
            "discountValue" to when (cleanType) {
                "FREE_DELIVERY" -> 0.0
                "PERCENTAGE" -> discountValue.coerceIn(0.0, 100.0)
                else -> discountValue.coerceIn(0.0, 50000.0)
            },
            "maxDiscountAmount" to maxDiscountAmount.coerceIn(0.0, 50000.0),
            "minOrderAmount" to minOrderAmount.coerceIn(0.0, 500000.0),
            "targetLocationType" to cleanScope,
            "targetPinCodes" to if (cleanScope == "PIN_CODES") cleanPins else emptyList<String>(),
            "targetLocationNames" to if (cleanScope == "CITY_AREA") cleanAreas else emptyList<String>(),
            "usageLimit" to usageLimit.coerceIn(0, 1000000),
            "usedCount" to existingUsedCount.coerceIn(0, 1000000),
            "active" to active,
            "createdAt" to (existingCreatedAt ?: FieldValue.serverTimestamp()),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (expiresAtMillis > 0L) {
            payload["validUntilMillis"] = expiresAtMillis
        }
        description?.trim()?.takeIf { it.isNotBlank() }?.let { payload["description"] = it.take(300) }
        applicableCategoryCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() && it != "ALL" }
            ?.let { payload["categoryCode"] = it.take(40) }
        badgeText?.trim()?.takeIf { it.isNotBlank() }?.let { payload["badgeText"] = it.take(40) }

        val idempotencyKey = FirestoreSyncManager.generateIdempotencyKey(
            scope = "GLOBAL",
            entityType = "COUPON",
            entityId = docId,
            actionToken = "${cleanCode}_${active}_${discountValue}"
        )
        FirestoreSyncManager.executeWithRetryBackoff(
            operationTag = "SAVE_COUPON",
            direction = "ADMIN_TO_USERS",
            idempotencyKey = idempotencyKey
        ) {
            db.collection("coupons").document(docId).set(payload).await()
        }
        publishSyncBroadcastEvent(
            scope = "GLOBAL",
            eventType = "PROMO_UPDATED",
            entityType = "COUPON",
            entityId = docId,
            actorRole = "ADMIN",
            actionToken = "${cleanCode}_${active}_${System.currentTimeMillis() / 5_000L}",
            summary = "Promotion $cleanCode ${if (active) "activated" else "paused"} across all devices"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "coupons")
        Result.failure(e)
    }

    suspend fun toggleCouponActive(couponId: String, active: Boolean): Result<Unit> = try {
        requireAdminGoogleUid()
        db.collection("coupons").document(couponId).update(
            mapOf(
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "coupons/$couponId")
        Result.failure(e)
    }

    suspend fun deleteCouponOffer(couponId: String): Result<Unit> = try {
        requireAdminGoogleUid()
        db.collection("coupons").document(couponId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "coupons/$couponId")
        Result.failure(e)
    }

    suspend fun incrementCouponUsage(couponId: String): Result<Unit> = try {
        db.collection("coupons").document(couponId).update(
            mapOf(
                "usedCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "coupons/$couponId")
        Result.failure(e)
    }

    // --- ORDERS & TRACKING ---
    private fun parseOrdersSafely(snap: com.google.firebase.firestore.QuerySnapshot): List<Order> =
        snap.documents.mapNotNull { doc ->
            runCatching { doc.toObject(Order::class.java, ServerTimestampBehavior.ESTIMATE) }.getOrNull()
        }

    fun observeCustomerOrders(uid: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("customerAuthUid", uid)
            .snapshots()
            .map { snap ->
                parseOrdersSafely(snap)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("orders", uid)

    fun observeVendorOrders(uid: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("vendorOwnerAuthUid", uid)
            .snapshots()
            .map { snap ->
                parseOrdersSafely(snap)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("orders", uid)

    fun observePartnerAssignedOrders(uid: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("partnerAuthUid", uid)
            .snapshots()
            .map { snap ->
                parseOrdersSafely(snap)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("orders", uid)

    // Single-field equality query on partnerAuthUid avoids unprovisioned composite index failures.
    fun observeAvailableOrdersForPartners(): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("partnerAuthUid", "")
            .snapshots()
            .map { snap ->
                parseOrdersSafely(snap)
                    .filter { it.status.trim().uppercase() in PartnerPickupMatcher.AVAILABLE_PICKUP_STATUSES }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("orders")

    fun observeAllOrdersForAdmin(): Flow<List<Order>> =
        db.collection("orders")
            .snapshots()
            .map { snap ->
                parseOrdersSafely(snap)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("orders")

    suspend fun placeOrder(
        customerAccount: Account,
        vendor: Vendor,
        deliveryAddress: String,
        pinCode: String,
        customerLat: Double,
        customerLng: Double,
        items: List<Map<String, Any>>,
        paymentMethod: String,
        upiTransactionRef: String? = null,
        surgeMultiplier: Double,
        breakdown: OrderFinancialBreakdown,
        appliedCouponCode: String? = null,
        appliedCouponId: String? = null,
        couponDiscountAmount: Double = 0.0,
        walletDiscountAmount: Double = 0.0
    ): Result<String> = try {
        val uid = customerAccount.authUid.trim().ifBlank { requireUserId() }
        val orderId = newId("ord")
        val cleanPaymentMethod = when (paymentMethod.uppercase()) {
            "COD" -> "COD"
            "GOOGLE_PAY" -> "GOOGLE_PAY"
            else -> "ONLINE"
        }
        val paymentGatewayTag = if (cleanPaymentMethod == "GOOGLE_PAY") "GOOGLE_PAY" else null
        val paymentStatus = if (cleanPaymentMethod == "COD") "PENDING_COD" else "PAID"
        val deliveryOtp = (1000..9999).random().toString()
        val safeVendorOwnerUid = vendor.ownerAuthUid.trim().ifBlank { vendor.accountId.ifBlank { vendor.id } }

        val pBreakdown = breakdown.partnerBreakdown
        val pSnap = breakdown.partnerPayoutSnapshot
        val payload = mapOf(
            "customerAuthUid" to uid,
            "customerAccountId" to customerAccount.id,
            "customerName" to customerAccount.fullName,
            "customerPhone" to customerAccount.phone,
            "deliveryAddress" to deliveryAddress.trim().take(400),
            "pinCode" to pinCode.trim(),
            "customerLat" to customerLat,
            "customerLng" to customerLng,
            "vendorId" to vendor.id,
            "vendorOwnerAuthUid" to safeVendorOwnerUid,
            "vendorName" to vendor.shopName,
            "vendorLat" to vendor.latitude,
            "vendorLng" to vendor.longitude,
            "partnerAuthUid" to "",
            "partnerAccountId" to "",
            "partnerName" to "",
            "partnerLat" to vendor.latitude,
            "partnerLng" to vendor.longitude,
            "items" to items,
            "subtotal" to breakdown.subtotal.coerceAtLeast(0.0),
            "deliveryFee" to breakdown.deliveryFee.coerceAtLeast(0.0),
            "tipAmount" to breakdown.tipAmount.coerceAtLeast(0.0),
            "discountAmount" to breakdown.discountAmount.coerceAtLeast(0.0),
            "appliedCouponCode" to appliedCouponCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() },
            "appliedCouponId" to appliedCouponId?.trim()?.takeIf { it.isNotBlank() },
            "couponDiscountAmount" to couponDiscountAmount.coerceAtLeast(0.0),
            "walletDiscountAmount" to walletDiscountAmount.coerceAtLeast(0.0),
            "totalAmount" to breakdown.totalAmount.coerceAtLeast(0.0),
            "commissionPercent" to breakdown.commissionPercent.coerceIn(0.0, 60.0),
            "commissionAmount" to breakdown.commissionAmount,
            "vendorNetAmount" to breakdown.vendorNetAmount,
            "vendorCommissionModel" to breakdown.vendorCommissionModel,
            "vendorFlatCommissionFee" to breakdown.vendorFlatCommissionFee,
            "vendorCalculationBase" to breakdown.vendorCalculationBase,
            "vendorUsedCustomOverride" to breakdown.vendorUsedCustomOverride,
            "vendorRefundAmount" to 0.0,
            "partnerCommissionPercent" to if (pBreakdown.commissionType == "PERCENTAGE") pBreakdown.commissionValueApplied else 0.0,
            "partnerCommissionAmount" to pBreakdown.commissionDeduction,
            "partnerPayoutAmount" to pBreakdown.netPayout.coerceAtLeast(0.0),
            "paymentMethod" to cleanPaymentMethod,
            "paymentGateway" to paymentGatewayTag,
            "distanceKm" to breakdown.distanceKm,
            "platformFee" to breakdown.platformFee,
            "packagingFee" to breakdown.packagingFee,
            "orderGstPercent" to breakdown.orderGstPercent.coerceIn(0.0, 28.0),
            "orderGstAmount" to breakdown.orderGstAmount.coerceAtLeast(0.0),
            "cancellationFeeAmount" to 0.0,
            "previousCancellationFeeDue" to breakdown.pendingCancellationFeeDue.coerceAtLeast(0.0),
            "surgeMultiplier" to if (pSnap.surgeEnabled) pSnap.surgeMultiplier.coerceIn(1.0, 5.0) else surgeMultiplier.coerceIn(1.0, 5.0),
            "waitingPay" to pBreakdown.waitingPay,
            "gstAmount" to breakdown.gstAmount,
            "tcsAmount" to breakdown.tcsAmount,
            "vendorTdsAmount" to breakdown.vendorTdsAmount,
            "riderTdsAmount" to pBreakdown.tdsDeduction,
            "promoPlatformShare" to breakdown.promoPlatformShare,
            "promoVendorShare" to breakdown.promoVendorShare,
            "platformNetRevenue" to breakdown.platformNetRevenue,
            "partnerBasePay" to pBreakdown.basePay,
            "partnerDistancePay" to pBreakdown.distancePay,
            "partnerBillableKm" to pBreakdown.billableDistanceKm,
            "partnerIncentiveAmount" to pBreakdown.incentivePay,
            "partnerSurgeBonusAmount" to pBreakdown.surgePay,
            "partnerExtrasAmount" to pBreakdown.extrasTotal,
            "partnerCommissionType" to pBreakdown.commissionType,
            "partnerGrossPay" to pBreakdown.grossTotal,
            "partnerWaitingMinutes" to 0,
            "partnerPayoutSnapshot" to pSnap.toMap(),
            "codCollected" to false,
            "deliveryOtp" to deliveryOtp,
            "otpVerified" to false,
            "offeredPartnerAuthUid" to "",
            "offeredPartnerAccountId" to "",
            "offerExpiresAtMillis" to 0L,
            "declinedPartnerUids" to emptyList<String>(),
            "upiTransactionRef" to upiTransactionRef?.trim()?.takeIf { it.isNotBlank() },
            "paymentStatus" to paymentStatus,
            "status" to "PLACED",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("orders").document(orderId).set(payload).await()

        if (breakdown.pendingCancellationFeeDue > 0.0 && customerAccount.id.isNotBlank()) {
            runCatching {
                db.collection("accounts").document(customerAccount.id).update(
                    mapOf(
                        "pendingCancellationFee" to 0.0,
                        "lastFeeSettledOrderId" to orderId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordTransaction(
                userAuthUid = uid,
                accountId = customerAccount.id,
                vendorId = vendor.id,
                orderId = orderId,
                type = "CANCELLATION_FEE",
                amount = breakdown.pendingCancellationFeeDue,
                direction = "DEBIT",
                description = "Settled previous stage-based cancellation fee with order #${orderId.takeLast(6)}"
            )
        }

        recordTransaction(
            userAuthUid = uid,
            accountId = customerAccount.id,
            vendorId = vendor.id,
            orderId = orderId,
            type = "ORDER_PAYMENT",
            amount = breakdown.totalAmount,
            direction = "DEBIT",
            description = "$cleanPaymentMethod Order from ${vendor.shopName} (${breakdown.distanceKm} km)${if (!upiTransactionRef.isNullOrBlank()) " [Ref: $upiTransactionRef]" else ""}"
        )
        if (breakdown.tipAmount > 0) {
            recordTransaction(
                userAuthUid = uid,
                accountId = customerAccount.id,
                vendorId = vendor.id,
                orderId = orderId,
                type = "TIP",
                amount = breakdown.tipAmount,
                direction = "DEBIT",
                description = "100% pass-through Rider Tip for order #${orderId.takeLast(6)}"
            )
        }
        sendNotification(
            recipientAuthUid = uid,
            orderId = orderId,
            title = "Order Placed at ${vendor.shopName}",
            body = "Order #${orderId.takeLast(6)} ($cleanPaymentMethod) confirmed! Share Delivery OTP: $deliveryOtp with rider.",
            type = "PLACED",
            targetRole = "CUSTOMER",
            orderStatus = "PLACED"
        )
        if (vendor.ownerAuthUid.isNotBlank() && vendor.ownerAuthUid != uid) {
            sendNotification(
                recipientAuthUid = vendor.ownerAuthUid,
                orderId = orderId,
                title = "New Order #${orderId.takeLast(6)} (${FormatUtils.inr(breakdown.totalAmount)})",
                body = "${customerAccount.fullName} ordered ${items.size} item(s) • $cleanPaymentMethod • PIN $pinCode.",
                type = "NEW_ORDER",
                targetRole = "VENDOR",
                orderStatus = "PLACED"
            )
        }
        if (!appliedCouponId.isNullOrBlank()) {
            incrementCouponUsage(appliedCouponId)
        }
        Result.success(orderId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "orders")
        Result.failure(e)
    }

    suspend fun dispatchNearestPartnerForOrder(
        order: Order,
        dispatchRadiusKm: Double,
        offerTimeoutSeconds: Int,
        codLimitAmount: Double,
        declinedUidsOverride: List<String>? = null
    ): Result<String?> = try {
        requireUserId()
        val excluded = (declinedUidsOverride ?: order.declinedPartnerUids).toSet()
        val snap = db.collection("partner_presence")
            .whereEqualTo("online", true)
            .get()
            .await()
        val candidates = snap.documents
            .mapNotNull { doc -> runCatching { doc.toObject(PartnerPresence::class.java) }.getOrNull() }
            .filter { p ->
                PartnerPickupMatcher.isPartnerCandidateForDispatch(
                    presence = p,
                    order = order,
                    excludedUids = excluded,
                    dispatchRadiusKm = dispatchRadiusKm,
                    codLimitAmount = codLimitAmount
                )
            }
            .sortedWith(
                compareBy<PartnerPresence> { PartnerPickupMatcher.dispatchSortDistanceKm(it, order) }
                    .thenByDescending { it.rating }
            )

        val chosen = candidates.firstOrNull()
        val expiresAt = if (chosen != null) System.currentTimeMillis() + (offerTimeoutSeconds.coerceIn(10, 180) * 1000L) else 0L
        db.collection("orders").document(order.id).update(
            mapOf(
                "offeredPartnerAuthUid" to (chosen?.authUid ?: ""),
                "offeredPartnerAccountId" to (chosen?.accountId ?: ""),
                "offerExpiresAtMillis" to expiresAt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (chosen != null) {
            val pickupDistText = PartnerPickupMatcher.formatPickupDistanceLabel(
                partnerLat = chosen.latitude,
                partnerLng = chosen.longitude,
                vendorLat = order.vendorLat,
                vendorLng = order.vendorLng,
                orderPinCode = order.pinCode,
                partnerPinCode = chosen.pinCode,
                preferredZonePin = chosen.preferredZonePin
            )
            sendNotification(
                recipientAuthUid = chosen.authUid,
                orderId = order.id,
                title = "Incoming Order Offer: ${FormatUtils.inr(order.partnerPayoutAmount)}",
                body = "${order.vendorName} -> PIN ${order.pinCode} ($pickupDistText). Accept within ${offerTimeoutSeconds}s!",
                type = "ORDER_OFFER",
                targetRole = "PARTNER"
            )
        }
        Result.success(chosen?.fullName)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun vendorAdvanceOrderStatus(
        order: Order,
        nextStatus: String,
        defaultPrepMinutes: Int = 20
    ): Result<Unit> = try {
        requireUserId()
        val cleanNext = nextStatus.trim().uppercase()
        if (!VendorOrderStateMachine.canVendorTransition(order.status, cleanNext)) {
            return Result.failure(
                IllegalStateException("Invalid order transition: ${order.status} -> $cleanNext")
            )
        }
        val nowMs = System.currentTimeMillis()
        val updates = mutableMapOf<String, Any>(
            "status" to cleanNext,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        when (cleanNext) {
            "ACCEPTED" -> {
                updates["acceptedAtMillis"] = nowMs
                updates["prepTimeMinutes"] = defaultPrepMinutes.coerceIn(5, 180)
            }
            "PREPARING" -> {
                if (order.acceptedAtMillis == null) updates["acceptedAtMillis"] = nowMs
                if (order.prepTimeMinutes == null) updates["prepTimeMinutes"] = defaultPrepMinutes.coerceIn(5, 180)
            }
            "READY_FOR_PICKUP" -> {
                updates["readyAtMillis"] = nowMs
                val startMs = order.acceptedAtMillis ?: order.createdAt?.toDate()?.time
                if (startMs != null && nowMs > startMs) {
                    updates["prepTimeMinutes"] = ((nowMs - startMs) / 60000L).toInt().coerceIn(1, 180)
                }
            }
        }
        db.collection("orders").document(order.id).update(updates).await()

        val (title, body) = when (cleanNext) {
            "ACCEPTED" -> "Order Accepted" to "${order.vendorName} accepted your order (Est. prep ${defaultPrepMinutes} mins)."
            "PREPARING" -> "Order Preparing" to "${order.vendorName} has started preparing your order."
            "READY_FOR_PICKUP" -> "Ready for Pickup" to "Your order at ${order.vendorName} is packed and ready for rider pickup!"
            "CANCELLED" -> "Order Cancelled by Store" to "Order #${order.id.takeLast(6)} was cancelled by ${order.vendorName}."
            else -> "Order Updated" to "Order status changed to $cleanNext."
        }
        sendNotification(
            recipientAuthUid = order.customerAuthUid,
            orderId = order.id,
            title = title,
            body = body,
            type = cleanNext,
            targetRole = "CUSTOMER",
            orderStatus = cleanNext
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun vendorUpdateOrderPrepTime(
        order: Order,
        prepTimeMinutes: Int
    ): Result<Unit> = try {
        requireUserId()
        val cleanPrep = com.example.model.VendorScheduleUtils.clampPrepMinutes(prepTimeMinutes)
        db.collection("orders").document(order.id).update(
            mapOf(
                "prepTimeMinutes" to cleanPrep,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        sendNotification(
            recipientAuthUid = order.customerAuthUid,
            orderId = order.id,
            title = "Preparation Time Updated",
            body = "${order.vendorName} updated estimated preparation time for Order #${order.id.takeLast(6)} to $cleanPrep mins.",
            type = order.status.ifBlank { "PREPARING" },
            targetRole = "CUSTOMER",
            orderStatus = order.status.ifBlank { "PREPARING" }
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun adminMarkOrderRefunded(
        order: Order,
        reason: String,
        actorName: String = "Admin"
    ): Result<Unit> = try {
        val uid = requireUserId()
        if (!VendorOrderStateMachine.canAdminRefund(order.status)) {
            return Result.failure(IllegalStateException("Order is already refunded."))
        }
        val cleanReason = reason.trim().ifBlank { "Admin-approved refund" }.take(240)
        db.collection("orders").document(order.id).update(
            mapOf(
                "status" to "REFUNDED",
                "paymentStatus" to "REFUNDED",
                "refundReason" to cleanReason,
                "vendorRefundAmount" to order.subtotal,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recordTransaction(
            userAuthUid = order.customerAuthUid,
            accountId = order.customerAccountId,
            vendorId = order.vendorId,
            orderId = order.id,
            type = "REFUND",
            amount = order.totalAmount,
            direction = "CREDIT",
            description = "Refund for Order #${order.id.takeLast(6)}: $cleanReason"
        )
        sendNotification(
            recipientAuthUid = order.customerAuthUid,
            orderId = order.id,
            title = "Order Refunded",
            body = "Order #${order.id.takeLast(6)} (${FormatUtils.inr(order.totalAmount)}) has been refunded. Reason: $cleanReason",
            type = "REFUNDED",
            targetRole = "CUSTOMER",
            orderStatus = "REFUNDED"
        )
        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "ORDER_REFUNDED",
            targetVendorId = order.vendorId,
            targetVendorName = order.vendorName,
            targetEntityId = order.id,
            summary = "Refunded Order #${order.id.takeLast(6)} (${FormatUtils.inr(order.totalAmount)})",
            details = cleanReason
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun updateOrderStatus(order: Order, newStatus: String): Result<Unit> = try {
        val uid = requireUserId()
        val isCodDelivery = newStatus == "DELIVERED" && order.paymentMethod == "COD"
        val orderUpdates = mutableMapOf<String, Any>(
            "status" to newStatus,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (isCodDelivery) {
            orderUpdates["codCollected"] = true
            orderUpdates["paymentStatus"] = "PAID"
        }
        if (newStatus == "DELIVERED") {
            orderUpdates["otpVerified"] = true
        }
        db.collection("orders").document(order.id).update(orderUpdates).await()

        if (newStatus == "DELIVERED") {
            postDeliverySettlementLedger(order, uid, isCodDelivery)
        }

        val (title, body) = when (newStatus) {
            "ACCEPTED" -> "Order Accepted" to "${order.vendorName} accepted your order."
            "PREPARING" -> "Order Preparing" to "${order.vendorName} has started preparing your order."
            "READY_FOR_PICKUP" -> "Ready for Pickup" to "Your order at ${order.vendorName} is ready for pickup!"
            "DRIVER_ASSIGNED" -> "Rider Assigned" to "${order.partnerName.ifBlank { "Delivery Partner" }} is heading to ${order.vendorName}."
            "REACHED_SHOP" -> "Rider at Restaurant" to "${order.partnerName.ifBlank { "Delivery Partner" }} reached ${order.vendorName}."
            "PICKED_UP" -> "Order Picked Up" to "${order.partnerName.ifBlank { "Delivery Partner" }} picked up your order!"
            "OUT_FOR_DELIVERY" -> "Out for Delivery" to "${order.partnerName.ifBlank { "Delivery Partner" }} is on the way! Keep OTP ${order.deliveryOtp} ready."
            "DELIVERED" -> "Order Delivered!" to "Your order from ${order.vendorName} has been delivered. Rate your experience!"
            "CANCELLED" -> "Order Cancelled" to "Order #${order.id.takeLast(6)} has been cancelled."
            "REFUNDED" -> "Order Refunded" to "Order #${order.id.takeLast(6)} has been refunded."
            else -> "Order Updated" to "Order status changed to $newStatus."
        }
        sendNotification(
            recipientAuthUid = order.customerAuthUid,
            orderId = order.id,
            title = title,
            body = body,
            type = newStatus,
            targetRole = "CUSTOMER",
            orderStatus = newStatus
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    private suspend fun postDeliverySettlementLedger(order: Order, actorUid: String, isCodDelivery: Boolean) {
        val taxTotal = order.gstAmount + order.tcsAmount + order.vendorTdsAmount + order.riderTdsAmount
        recordTransaction(
            userAuthUid = order.vendorOwnerAuthUid,
            accountId = order.vendorId,
            vendorId = order.vendorId,
            orderId = order.id,
            type = "VENDOR_EARNING",
            amount = order.vendorNetAmount,
            direction = "CREDIT",
            description = "Net merchant payout (${order.commissionPercent}% comm, GST/TCS/TDS deducted)"
        )
        val payoutDesc = if (order.partnerGrossPay > 0.0) {
            "Rider payout (Base ${FormatUtils.inr(order.partnerBasePay)} + Dist ${FormatUtils.inr(order.partnerDistancePay)} + Inc ${FormatUtils.inr(order.partnerIncentiveAmount)} + Extras ${FormatUtils.inr(order.partnerExtrasAmount)} - Ded ${FormatUtils.inr(order.partnerCommissionAmount + order.riderTdsAmount)})"
        } else {
            "Rider payout (${order.distanceKm} km, ${order.surgeMultiplier}x, ${FormatUtils.inr(order.tipAmount)} tip)"
        }
        recordTransaction(
            userAuthUid = order.partnerAuthUid.ifBlank { actorUid },
            accountId = order.partnerAccountId.ifBlank { actorUid },
            vendorId = order.vendorId,
            orderId = order.id,
            type = "PARTNER_EARNING",
            amount = order.partnerPayoutAmount,
            direction = "CREDIT",
            description = payoutDesc
        )
        if (order.partnerCommissionAmount > 0) {
            val commDesc = if (order.partnerCommissionType == "FLAT") {
                "Partner platform fee (Flat ${FormatUtils.inr(order.partnerCommissionAmount)})"
            } else {
                "Partner platform fee (${order.partnerCommissionPercent}%)"
            }
            recordTransaction(
                userAuthUid = order.partnerAuthUid.ifBlank { actorUid },
                accountId = order.partnerAccountId.ifBlank { actorUid },
                vendorId = order.vendorId,
                orderId = order.id,
                type = "COMMISSION",
                amount = order.partnerCommissionAmount,
                direction = "DEBIT",
                description = commDesc
            )
        }
        if (order.platformFee + order.commissionAmount > 0) {
            recordTransaction(
                userAuthUid = "platform_ledger",
                accountId = order.vendorId,
                vendorId = order.vendorId,
                orderId = order.id,
                type = "PLATFORM_FEE",
                amount = order.platformFee + order.commissionAmount,
                direction = "CREDIT",
                description = "Platform split (Fee ${FormatUtils.inr(order.platformFee)} + Comm ${FormatUtils.inr(order.commissionAmount)})"
            )
        }
        if (taxTotal > 0) {
            recordTransaction(
                userAuthUid = "platform_ledger",
                accountId = order.vendorId,
                vendorId = order.vendorId,
                orderId = order.id,
                type = "TAX_WITHHOLDING",
                amount = taxTotal,
                direction = "DEBIT",
                description = "Tax split: GST ${FormatUtils.inr(order.gstAmount)}, TCS ${FormatUtils.inr(order.tcsAmount)}, TDS ${FormatUtils.inr(order.vendorTdsAmount + order.riderTdsAmount)}"
            )
        }
        if (isCodDelivery && order.partnerAccountId.isNotBlank()) {
            db.collection("accounts").document(order.partnerAccountId).update(
                mapOf(
                    "codFloatBalance" to FieldValue.increment(order.totalAmount),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordTransaction(
                userAuthUid = order.partnerAuthUid.ifBlank { actorUid },
                accountId = order.partnerAccountId,
                vendorId = order.vendorId,
                orderId = order.id,
                type = "COD_COLLECTED",
                amount = order.totalAmount,
                direction = "DEBIT",
                description = "COD cash liability collected from customer (#${order.id.takeLast(6)})"
            )
        }
    }

    suspend fun partnerAcceptAndTrackOrder(
        order: Order,
        partnerAccount: Account,
        partnerLat: Double,
        partnerLng: Double,
        engine: CommissionEngineSettings
    ): Result<Unit> = try {
        val uid = requireUserId()
        if (order.paymentMethod == "COD" && partnerAccount.codFloatBalance >= engine.codLimitAmount && engine.codLimitAmount > 0) {
            return Result.failure(
                IllegalStateException(
                    "COD float limit reached (${FormatUtils.inr(partnerAccount.codFloatBalance)} / ${FormatUtils.inr(engine.codLimitAmount)}). Deposit or offset collected COD cash with Admin first."
                )
            )
        }
        val orderRef = db.collection("orders").document(order.id)
        db.runTransaction { tx ->
            val snap = tx.get(orderRef)
            val currentStatus = snap.getString("status") ?: ""
            val existingPartner = snap.getString("partnerAuthUid") ?: ""
            if (currentStatus == "CANCELLED") {
                throw IllegalStateException("This order was cancelled by the customer.")
            }
            if (currentStatus == "DELIVERED") {
                throw IllegalStateException("This order has already been delivered.")
            }
            if (existingPartner.isNotBlank() && existingPartner != uid) {
                throw IllegalStateException("Order was already claimed by another delivery partner.")
            }

            val orderBreakdown = computeOrderPartnerPayoutFromSnapshot(
                order = order,
                partnerAccount = partnerAccount,
                fallbackEngine = engine,
                waitingMinutes = order.partnerWaitingMinutes
            )
            val updatedPlatRev = PartnerPayoutCalculator.round2(
                order.commissionAmount + order.platformFee + order.deliveryFee -
                    orderBreakdown.grossBeforeTip + orderBreakdown.commissionDeduction - order.promoPlatformShare
            )

            tx.update(
                orderRef,
                mapOf(
                    "partnerAuthUid" to uid,
                    "partnerAccountId" to partnerAccount.id,
                    "partnerName" to partnerAccount.fullName,
                    "partnerLat" to partnerLat,
                    "partnerLng" to partnerLng,
                    "partnerBasePay" to orderBreakdown.basePay,
                    "partnerDistancePay" to orderBreakdown.distancePay,
                    "partnerBillableKm" to orderBreakdown.billableDistanceKm,
                    "partnerIncentiveAmount" to orderBreakdown.incentivePay,
                    "partnerSurgeBonusAmount" to orderBreakdown.surgePay,
                    "partnerExtrasAmount" to orderBreakdown.extrasTotal,
                    "partnerCommissionType" to orderBreakdown.commissionType,
                    "partnerGrossPay" to orderBreakdown.grossTotal,
                    "partnerCommissionPercent" to if (orderBreakdown.commissionType == "PERCENTAGE") orderBreakdown.commissionValueApplied else 0.0,
                    "partnerCommissionAmount" to orderBreakdown.commissionDeduction,
                    "riderTdsAmount" to orderBreakdown.tdsDeduction,
                    "partnerPayoutAmount" to orderBreakdown.netPayout,
                    "platformNetRevenue" to updatedPlatRev,
                    "offeredPartnerAuthUid" to "",
                    "offeredPartnerAccountId" to "",
                    "offerExpiresAtMillis" to 0L,
                    "status" to "DRIVER_ASSIGNED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            Unit
        }.await()

        sendNotification(
            recipientAuthUid = order.customerAuthUid,
            orderId = order.id,
            title = "Delivery Partner Assigned",
            body = "${partnerAccount.fullName} accepted your order and is heading to ${order.vendorName}.",
            type = "DRIVER_ASSIGNED",
            targetRole = "CUSTOMER",
            orderStatus = "DRIVER_ASSIGNED"
        )
        if (order.vendorOwnerAuthUid.isNotBlank() && order.vendorOwnerAuthUid != uid) {
            sendNotification(
                recipientAuthUid = order.vendorOwnerAuthUid,
                orderId = order.id,
                title = "Rider Assigned: ${partnerAccount.fullName}",
                body = "${partnerAccount.fullName} (${partnerAccount.vehicleType ?: "Bike"}) is on the way to pick up #${order.id.takeLast(6)}.",
                type = "DRIVER_ASSIGNED",
                targetRole = "VENDOR",
                orderStatus = "DRIVER_ASSIGNED"
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun partnerRejectOrTimeoutOrder(
        order: Order,
        partnerAuthUid: String,
        reason: String,
        dispatchRadiusKm: Double,
        offerTimeoutSeconds: Int,
        codLimitAmount: Double
    ): Result<String?> = try {
        requireUserId()
        val updatedDeclined = (order.declinedPartnerUids + partnerAuthUid).distinct()
        val orderRef = db.collection("orders").document(order.id)
        val stillOpen = db.runTransaction { tx ->
            val snap = tx.get(orderRef)
            val existingPartner = snap.getString("partnerAuthUid") ?: ""
            val status = snap.getString("status") ?: ""
            if (existingPartner.isNotBlank() || status in listOf("DELIVERED", "CANCELLED")) {
                false
            } else {
                tx.update(
                    orderRef,
                    mapOf(
                        "offeredPartnerAuthUid" to "",
                        "offeredPartnerAccountId" to "",
                        "offerExpiresAtMillis" to 0L,
                        "declinedPartnerUids" to updatedDeclined,
                        "lastDeclineReason" to reason.trim().takeIf { it.isNotBlank() },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                true
            }
        }.await()
        if (stillOpen) {
            dispatchNearestPartnerForOrder(
                order = order.copy(declinedPartnerUids = updatedDeclined),
                dispatchRadiusKm = dispatchRadiusKm,
                offerTimeoutSeconds = offerTimeoutSeconds,
                codLimitAmount = codLimitAmount,
                declinedUidsOverride = updatedDeclined
            )
        } else {
            Result.success(null)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun partnerAdvanceDeliveryStep(
        order: Order,
        partnerAccount: Account,
        nextStatus: String,
        enteredOtp: String = "",
        waitingMinutes: Int = 0,
        fallbackEngine: CommissionEngineSettings = CommissionEngineSettings()
    ): Result<Double> = try {
        val uid = requireUserId()
        if (nextStatus == "DELIVERED" && order.deliveryOtp.isNotBlank()) {
            if (enteredOtp.trim() != order.deliveryOtp.trim()) {
                return Result.failure(IllegalArgumentException("Incorrect 4-digit Customer OTP. Ask customer for OTP shown in Track Orders."))
            }
        }
        val isCodDelivery = nextStatus == "DELIVERED" && order.paymentMethod == "COD"
        val cleanWaitMin = waitingMinutes.coerceIn(0, 240)
        val updates = mutableMapOf<String, Any>(
            "status" to nextStatus,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        var finalizedOrder = order
        if (nextStatus == "DELIVERED") {
            updates["otpVerified"] = true
            if (isCodDelivery) {
                updates["codCollected"] = true
                updates["paymentStatus"] = "PAID"
            }
            val finalBreakdown = computeOrderPartnerPayoutFromSnapshot(
                order = order,
                partnerAccount = partnerAccount,
                fallbackEngine = fallbackEngine,
                waitingMinutes = cleanWaitMin
            )
            val updatedPlatRev = PartnerPayoutCalculator.round2(
                order.commissionAmount + order.platformFee + order.deliveryFee -
                    finalBreakdown.grossBeforeTip + finalBreakdown.commissionDeduction - order.promoPlatformShare
            )
            updates["partnerWaitingMinutes"] = cleanWaitMin
            updates["waitingPay"] = finalBreakdown.waitingPay
            updates["partnerBasePay"] = finalBreakdown.basePay
            updates["partnerDistancePay"] = finalBreakdown.distancePay
            updates["partnerBillableKm"] = finalBreakdown.billableDistanceKm
            updates["partnerIncentiveAmount"] = finalBreakdown.incentivePay
            updates["partnerSurgeBonusAmount"] = finalBreakdown.surgePay
            updates["partnerExtrasAmount"] = finalBreakdown.extrasTotal
            updates["partnerCommissionType"] = finalBreakdown.commissionType
            updates["partnerGrossPay"] = finalBreakdown.grossTotal
            updates["partnerCommissionPercent"] = if (finalBreakdown.commissionType == "PERCENTAGE") finalBreakdown.commissionValueApplied else 0.0
            updates["partnerCommissionAmount"] = finalBreakdown.commissionDeduction
            updates["riderTdsAmount"] = finalBreakdown.tdsDeduction
            updates["partnerPayoutAmount"] = finalBreakdown.netPayout
            updates["platformNetRevenue"] = updatedPlatRev
            finalizedOrder = order.copy(
                partnerWaitingMinutes = cleanWaitMin,
                waitingPay = finalBreakdown.waitingPay,
                partnerBasePay = finalBreakdown.basePay,
                partnerDistancePay = finalBreakdown.distancePay,
                partnerBillableKm = finalBreakdown.billableDistanceKm,
                partnerIncentiveAmount = finalBreakdown.incentivePay,
                partnerSurgeBonusAmount = finalBreakdown.surgePay,
                partnerExtrasAmount = finalBreakdown.extrasTotal,
                partnerCommissionType = finalBreakdown.commissionType,
                partnerGrossPay = finalBreakdown.grossTotal,
                partnerCommissionPercent = if (finalBreakdown.commissionType == "PERCENTAGE") finalBreakdown.commissionValueApplied else 0.0,
                partnerCommissionAmount = finalBreakdown.commissionDeduction,
                riderTdsAmount = finalBreakdown.tdsDeduction,
                partnerPayoutAmount = finalBreakdown.netPayout,
                platformNetRevenue = updatedPlatRev
            )
        }
        db.collection("orders").document(order.id).update(updates).await()

        if (nextStatus == "DELIVERED") {
            postDeliverySettlementLedger(finalizedOrder, uid, isCodDelivery)
            db.collection("accounts").document(partnerAccount.id).update(
                mapOf(
                    "totalDeliveries" to (partnerAccount.totalDeliveries + 1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (isCodDelivery) {
                syncPartnerPresenceFromAccount(
                    partnerAccount.copy(
                        codFloatBalance = partnerAccount.codFloatBalance + order.totalAmount,
                        totalDeliveries = partnerAccount.totalDeliveries + 1
                    )
                )
            }
            sendNotification(
                recipientAuthUid = uid,
                orderId = order.id,
                title = "Delivery Completed! +${FormatUtils.inr(finalizedOrder.partnerPayoutAmount)}",
                body = "Order #${order.id.takeLast(6)} verified with OTP & credited to your wallet.",
                type = "DELIVERED",
                targetRole = "PARTNER",
                orderStatus = "DELIVERED"
            )
        }

        val (custTitle, custBody) = when (nextStatus) {
            "REACHED_SHOP" -> "Rider Reached Store" to "${partnerAccount.fullName} is at ${order.vendorName} waiting for your order."
            "PICKED_UP" -> "Order Picked Up" to "${partnerAccount.fullName} picked up your order from ${order.vendorName}."
            "OUT_FOR_DELIVERY" -> "Out for Delivery" to "${partnerAccount.fullName} is on the way! Share OTP ${order.deliveryOtp} on arrival."
            "DELIVERED" -> "Order Delivered!" to "Verified & delivered by ${partnerAccount.fullName}. Rate your experience!"
            else -> "Order Updated" to "Order status updated to $nextStatus."
        }
        sendNotification(
            recipientAuthUid = order.customerAuthUid,
            orderId = order.id,
            title = custTitle,
            body = custBody,
            type = nextStatus,
            targetRole = "CUSTOMER",
            orderStatus = nextStatus
        )
        if (order.vendorOwnerAuthUid.isNotBlank() && order.vendorOwnerAuthUid != uid) {
            sendNotification(
                recipientAuthUid = order.vendorOwnerAuthUid,
                orderId = order.id,
                title = "Order #${order.id.takeLast(6)}: $nextStatus",
                body = "${partnerAccount.fullName} updated status to $nextStatus.",
                type = nextStatus,
                targetRole = "VENDOR",
                orderStatus = nextStatus
            )
        }
        Result.success(finalizedOrder.partnerPayoutAmount)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    private fun computeOrderPartnerPayoutFromSnapshot(
        order: Order,
        partnerAccount: Account,
        fallbackEngine: CommissionEngineSettings,
        waitingMinutes: Int
    ): com.example.model.PartnerPayoutBreakdown {
        val snap = order.partnerPayoutSnapshot
        val overridePct = if (partnerAccount.partnerCommissionRate > 0.0) partnerAccount.partnerCommissionRate else null
        return if (snap != null) {
            PartnerPayoutCalculator.calculate(
                settings = snap.toSettings(),
                distanceKmRaw = order.distanceKm,
                waitingMinutesRaw = waitingMinutes,
                tipAmountRaw = order.tipAmount,
                completedOrdersCount = partnerAccount.totalDeliveries,
                isPeakHour = snap.isPeakHour,
                riderTdsPercent = snap.riderTdsPercent,
                partnerAccountCommissionPercent = overridePct
            )
        } else {
            val legacySettings = PartnerPayoutSettings(
                baseDeliveryAmount = fallbackEngine.riderBasePickupFee,
                baseDistanceThresholdKm = 0.0,
                perKmRate = fallbackEngine.riderPerKmRate,
                incentivesEnabled = false,
                partnerCommissionEnabled = (overridePct ?: 0.0) > 0.0,
                partnerCommissionType = "PERCENTAGE",
                partnerCommissionValue = overridePct ?: 0.0,
                surgeEnabled = order.surgeMultiplier > 1.0,
                surgeMultiplier = order.surgeMultiplier.coerceAtLeast(1.0),
                waitingPayEnabled = true,
                waitingGraceMinutes = 0,
                waitingChargePerMin = fallbackEngine.riderWaitingPayPerMin,
                tipsPassThroughEnabled = true,
                tipPassThroughPercent = fallbackEngine.tipPassThroughPercent
            )
            PartnerPayoutCalculator.calculate(
                settings = legacySettings,
                distanceKmRaw = order.distanceKm,
                waitingMinutesRaw = waitingMinutes,
                tipAmountRaw = order.tipAmount,
                completedOrdersCount = partnerAccount.totalDeliveries,
                isPeakHour = false,
                applyDailyBonusOverride = false,
                riderTdsPercent = fallbackEngine.riderTdsPercent,
                partnerAccountCommissionPercent = overridePct
            )
        }
    }

    suspend fun adminManualAssignPartner(
        order: Order,
        partnerAccount: Account,
        engine: CommissionEngineSettings
    ): Result<Unit> = try {
        requireUserId()
        val orderBreakdown = computeOrderPartnerPayoutFromSnapshot(
            order = order,
            partnerAccount = partnerAccount,
            fallbackEngine = engine,
            waitingMinutes = order.partnerWaitingMinutes
        )
        val pPayout = orderBreakdown.netPayout
        val updatedPlatRev = PartnerPayoutCalculator.round2(
            order.commissionAmount + order.platformFee + order.deliveryFee -
                orderBreakdown.grossBeforeTip + orderBreakdown.commissionDeduction - order.promoPlatformShare
        )

        db.collection("orders").document(order.id).update(
            mapOf(
                "partnerAuthUid" to partnerAccount.authUid,
                "partnerAccountId" to partnerAccount.id,
                "partnerName" to partnerAccount.fullName,
                "partnerLat" to (partnerAccount.latitude ?: order.vendorLat),
                "partnerLng" to (partnerAccount.longitude ?: order.vendorLng),
                "partnerBasePay" to orderBreakdown.basePay,
                "partnerDistancePay" to orderBreakdown.distancePay,
                "partnerBillableKm" to orderBreakdown.billableDistanceKm,
                "partnerIncentiveAmount" to orderBreakdown.incentivePay,
                "partnerSurgeBonusAmount" to orderBreakdown.surgePay,
                "partnerExtrasAmount" to orderBreakdown.extrasTotal,
                "partnerCommissionType" to orderBreakdown.commissionType,
                "partnerGrossPay" to orderBreakdown.grossTotal,
                "partnerCommissionPercent" to if (orderBreakdown.commissionType == "PERCENTAGE") orderBreakdown.commissionValueApplied else 0.0,
                "partnerCommissionAmount" to orderBreakdown.commissionDeduction,
                "riderTdsAmount" to orderBreakdown.tdsDeduction,
                "partnerPayoutAmount" to pPayout,
                "platformNetRevenue" to updatedPlatRev,
                "offeredPartnerAuthUid" to "",
                "offeredPartnerAccountId" to "",
                "offerExpiresAtMillis" to 0L,
                "status" to if (order.status in PartnerPickupMatcher.AVAILABLE_PICKUP_STATUSES) "DRIVER_ASSIGNED" else order.status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        sendNotification(
            recipientAuthUid = partnerAccount.authUid,
            orderId = order.id,
            title = "Admin Assigned Order #${order.id.takeLast(6)}",
            body = "Pickup at ${order.vendorName} -> Deliver to ${order.deliveryAddress}. Payout: ${FormatUtils.inr(pPayout)}",
            type = "DRIVER_ASSIGNED",
            targetRole = "PARTNER",
            orderStatus = "DRIVER_ASSIGNED"
        )
        sendNotification(
            recipientAuthUid = order.customerAuthUid,
            orderId = order.id,
            title = "Delivery Partner Assigned",
            body = "${partnerAccount.fullName} has been assigned to deliver your order.",
            type = "DRIVER_ASSIGNED",
            targetRole = "CUSTOMER",
            orderStatus = "DRIVER_ASSIGNED"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun updatePartnerLiveCoordinates(orderId: String, lat: Double, lng: Double): Result<Unit> = try {
        requireUserId()
        db.collection("orders").document(orderId).update(
            mapOf(
                "partnerLat" to lat,
                "partnerLng" to lng,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
        Result.failure(e)
    }

    // --- FREE POST-ORDER ROLE-CHANNEL CHAT ---
    fun observeOrderMessages(orderId: String, uid: String, isAdmin: Boolean): Flow<List<ChatMessage>> {
        val query = if (isAdmin || auth.currentUser == null) {
            db.collection("orders").document(orderId).collection("messages")
        } else {
            db.collection("orders").document(orderId).collection("messages")
                .whereArrayContains("participantAuthUids", uid)
        }
        return query.snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("orders/$orderId/messages", uid)
    }

    suspend fun sendOrderMessage(
        order: Order,
        channel: OrderChatChannel,
        senderName: String,
        senderRole: String,
        text: String
    ): Result<Unit> = try {
        if (!OrderChatChannel.isOrderEligibleForFreeChat(order)) {
            return Result.failure(IllegalStateException(OrderChatChannel.ineligibleReasonFor(order)))
        }
        val normalizedRole = senderRole.trim().uppercase()
        if (!channel.allowsRole(normalizedRole)) {
            return Result.failure(IllegalArgumentException("Your role ($normalizedRole) cannot chat in ${channel.code}."))
        }
        if ((channel == OrderChatChannel.CUSTOMER_PARTNER || channel == OrderChatChannel.PARTNER_ADMIN) &&
            order.partnerAuthUid.isBlank()
        ) {
            return Result.failure(IllegalStateException("A Rider Partner has not been assigned to this order yet."))
        }

        val uid = if (normalizedRole == "ADMIN") requireAdminGoogleUid() else requireUserId()
        val msgId = newId("msg")
        val participants = listOf(order.customerAuthUid, order.vendorOwnerAuthUid, order.partnerAuthUid, uid)
            .filter { it.isNotBlank() }
            .distinct()
        val payload = mapOf(
            "orderId" to order.id,
            "channel" to channel.code,
            "participantAuthUids" to participants,
            "senderAuthUid" to uid,
            "senderName" to senderName.trim().ifBlank { normalizedRole },
            "senderRole" to normalizedRole,
            "text" to text.trim(),
            "createdAt" to FieldValue.serverTimestamp()
        )
        db.collection("orders").document(order.id).collection("messages").document(msgId).set(payload).await()

        val targetRole = channel.counterpartyRoleFor(normalizedRole)
        val targetUid = when (targetRole) {
            "CUSTOMER" -> order.customerAuthUid
            "VENDOR" -> order.vendorOwnerAuthUid
            "PARTNER" -> order.partnerAuthUid
            else -> ""
        }
        if (targetUid.isNotBlank() && targetUid != uid) {
            sendNotification(
                recipientAuthUid = targetUid,
                orderId = order.id,
                title = "New Order Chat from ${senderName.trim()}",
                body = text.trim().take(120),
                type = "ORDER_CHAT",
                targetRole = targetRole
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "orders/${order.id}/messages")
        Result.failure(e)
    }

    // --- 5-STAR RATINGS (CREATE & EDIT) ---
    fun observeMyRatings(uid: String): Flow<List<Rating>> =
        db.collection("ratings")
            .whereEqualTo("customerAuthUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Rating::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("ratings", uid)

    suspend fun submitOrUpdateRating(
        existingRating: Rating?,
        orderId: String,
        vendorId: String,
        productId: String,
        customerName: String,
        stars: Int,
        comment: String
    ): Result<Unit> = try {
        val uid = requireUserId()
        val clampedStars = stars.coerceIn(1, 5)
        if (existingRating != null) {
            db.collection("ratings").document(existingRating.id).update(
                mapOf(
                    "stars" to clampedStars,
                    "comment" to comment.trim().takeIf { it.isNotBlank() },
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
            ).await()
        } else {
            val ratingId = newId("rat")
            val payload = mapOf(
                "orderId" to orderId,
                "vendorId" to vendorId,
                "productId" to productId,
                "customerAuthUid" to uid,
                "customerName" to customerName,
                "stars" to clampedStars,
                "comment" to comment.trim().takeIf { it.isNotBlank() },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("ratings").document(ratingId).set(payload).await()
        }

        // Recalculate vendor average rating from vendor ratings
        val vendorRatings = db.collection("ratings").whereEqualTo("vendorId", vendorId).get().await()
            .toObjects(Rating::class.java)
        if (vendorRatings.isNotEmpty()) {
            val avg = vendorRatings.map { it.stars }.average()
            db.collection("vendors").document(vendorId).update(
                mapOf(
                    "rating" to avg,
                    "ratingCount" to vendorRatings.size,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        if (productId.isNotBlank()) {
            val prodRatings = db.collection("ratings").whereEqualTo("productId", productId).get().await()
                .toObjects(Rating::class.java)
            if (prodRatings.isNotEmpty()) {
                val pAvg = prodRatings.map { it.stars }.average()
                db.collection("products").document(productId).update(
                    mapOf(
                        "rating" to pAvg,
                        "ratingCount" to prodRatings.size,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "ratings")
        Result.failure(e)
    }

    // --- TRANSACTIONS & WITHDRAWALS ---
    fun observeMyTransactions(uid: String): Flow<List<LedgerTransaction>> =
        db.collection("transactions")
            .whereEqualTo("userAuthUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(LedgerTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("transactions", uid)

    fun observeAllTransactionsForAdmin(): Flow<List<LedgerTransaction>> =
        db.collection("transactions")
            .snapshots()
            .map { snap ->
                snap.toObjects(LedgerTransaction::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("transactions")

    private suspend fun recordTransaction(
        userAuthUid: String,
        accountId: String,
        vendorId: String? = null,
        orderId: String? = null,
        type: String,
        amount: Double,
        direction: String,
        description: String
    ) {
        val txId = newId("tx")
        val payload = mapOf(
            "userAuthUid" to userAuthUid,
            "accountId" to accountId,
            "vendorId" to vendorId,
            "orderId" to orderId,
            "type" to type,
            "amount" to amount,
            "direction" to direction,
            "description" to description.take(280),
            "status" to "COMPLETED",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        db.collection("transactions").document(txId).set(payload).await()
    }

    fun observeMyWithdrawals(uid: String): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .whereEqualTo("requesterAuthUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("withdrawals", uid)

    fun observeAllWithdrawalsForAdmin(): Flow<List<WithdrawalRequest>> =
        db.collection("withdrawals")
            .snapshots()
            .map { snap ->
                snap.toObjects(WithdrawalRequest::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("withdrawals")

    suspend fun requestWithdrawal(
        account: Account,
        amount: Double,
        upiOrBank: String,
        settlementCycle: String = "INSTANT",
        saveDestinationOnAccount: Boolean = true
    ): Result<Unit> = try {
        val uid = requireUserId()
        val wId = newId("wdl")
        val cleanDest = upiOrBank.trim()
        val idempotencyKey = "idem_${account.id}_${System.currentTimeMillis() / 10000L}_${UUID.randomUUID().toString().take(8)}"
        val payload = mapOf(
            "requesterAuthUid" to uid,
            "accountId" to account.id,
            "requesterName" to account.fullName,
            "role" to account.role,
            "amount" to VendorCommissionCalculator.round2(amount),
            "upiOrBank" to cleanDest,
            "status" to "PENDING",
            "idempotencyKey" to idempotencyKey,
            "settlementCycle" to settlementCycle.trim().ifBlank { "INSTANT" },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("withdrawals").document(wId).set(payload).await()
        if (saveDestinationOnAccount && cleanDest.length >= 3 && account.payoutUpiOrBank != cleanDest) {
            runCatching {
                db.collection("accounts").document(account.id).update(
                    mapOf("payoutUpiOrBank" to cleanDest, "updatedAt" to FieldValue.serverTimestamp())
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "withdrawals")
        Result.failure(e)
    }

    suspend fun adminSettlePartnerCodFloat(
        partnerAccount: Account,
        amountSettled: Double,
        note: String
    ): Result<Unit> = try {
        requireUserId()
        val cleanSettled = amountSettled.coerceIn(0.0, partnerAccount.codFloatBalance)
        val remaining = (partnerAccount.codFloatBalance - cleanSettled).coerceAtLeast(0.0)
        db.collection("accounts").document(partnerAccount.id).update(
            mapOf(
                "codFloatBalance" to remaining,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        if (cleanSettled > 0) {
            recordTransaction(
                userAuthUid = partnerAccount.authUid,
                accountId = partnerAccount.id,
                type = "COD_SETTLEMENT",
                amount = cleanSettled,
                direction = "CREDIT",
                description = note.trim().ifBlank { "Admin cleared COD cash deposit (${FormatUtils.inr(cleanSettled)})" }
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/${partnerAccount.id}")
        Result.failure(e)
    }

    suspend fun adminRecordAdjustmentOrClawback(
        targetAccount: Account,
        orderId: String?,
        type: String,
        direction: String,
        amount: Double,
        description: String
    ): Result<Unit> = try {
        requireUserId()
        val cleanType = if (type in listOf("ADJUSTMENT_CLAWBACK", "SURGE_BONUS", "REFUND")) type else "ADJUSTMENT_CLAWBACK"
        val cleanDir = if (direction == "CREDIT") "CREDIT" else "DEBIT"
        val delta = if (cleanDir == "CREDIT") amount else -amount
        val newWallet = (targetAccount.walletBalance + delta).coerceIn(0.0, 1000000.0)
        db.collection("accounts").document(targetAccount.id).update(
            mapOf(
                "walletBalance" to newWallet,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recordTransaction(
            userAuthUid = targetAccount.authUid,
            accountId = targetAccount.id,
            orderId = orderId?.takeIf { it.isNotBlank() },
            type = cleanType,
            amount = amount,
            direction = cleanDir,
            description = description.trim().ifBlank { "Admin ledger adjustment ($cleanType)" }
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "transactions")
        Result.failure(e)
    }

    suspend fun adminUpdateWithdrawalStatus(
        withdrawal: WithdrawalRequest,
        newStatus: String,
        adminNote: String?,
        payoutReference: String? = null,
        batchId: String? = null
    ): Result<Unit> = try {
        requireUserId()
        val cleanStatus = newStatus.uppercase().takeIf {
            it in listOf("PENDING", "PROCESSING", "APPROVED", "PAID", "FAILED", "REJECTED")
        } ?: "PENDING"
        val updates = mutableMapOf<String, Any>(
            "status" to cleanStatus,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        adminNote?.trim()?.takeIf { it.isNotBlank() }?.let { updates["adminNote"] = it.take(300) }
        payoutReference?.trim()?.takeIf { it.isNotBlank() }?.let { updates["payoutReference"] = it.take(100) }
        batchId?.trim()?.takeIf { it.isNotBlank() }?.let { updates["batchId"] = it.take(80) }
        db.collection("withdrawals").document(withdrawal.id).update(updates).await()
        if (cleanStatus == "PAID" && withdrawal.status != "PAID") {
            val refSuffix = payoutReference?.takeIf { it.isNotBlank() }?.let { " • Ref: $it" } ?: ""
            recordTransaction(
                userAuthUid = withdrawal.requesterAuthUid,
                accountId = withdrawal.accountId,
                type = "WITHDRAWAL",
                amount = withdrawal.amount,
                direction = "DEBIT",
                description = "Payout transferred to ${withdrawal.upiOrBank}$refSuffix (${withdrawal.idempotencyKey ?: withdrawal.id})"
            )
            sendNotification(
                recipientAuthUid = withdrawal.requesterAuthUid,
                orderId = withdrawal.id,
                title = "Payout Paid: ${FormatUtils.inr(withdrawal.amount)}",
                body = "Your withdrawal to ${withdrawal.upiOrBank} has been settled$refSuffix.",
                type = "PAYOUT_PAID",
                targetRole = withdrawal.role
            )
        } else if (cleanStatus in listOf("FAILED", "REJECTED")) {
            sendNotification(
                recipientAuthUid = withdrawal.requesterAuthUid,
                orderId = withdrawal.id,
                title = "Withdrawal $cleanStatus",
                body = "Your withdrawal of ${FormatUtils.inr(withdrawal.amount)} was marked $cleanStatus. ${adminNote.orEmpty()}".trim(),
                type = "PAYOUT_UPDATE",
                targetRole = withdrawal.role
            )
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "withdrawals/${withdrawal.id}")
        Result.failure(e)
    }

    suspend fun adminBatchUpdateWithdrawals(
        withdrawals: List<WithdrawalRequest>,
        targetStatus: String,
        note: String
    ): Result<Int> = try {
        requireUserId()
        val batchId = "BATCH_${System.currentTimeMillis() % 1000000}"
        var count = 0
        for (w in withdrawals) {
            val res = adminUpdateWithdrawalStatus(
                withdrawal = w,
                newStatus = targetStatus,
                adminNote = note,
                payoutReference = if (targetStatus == "PAID") "UTR_${batchId}_${w.id.takeLast(4)}" else null,
                batchId = batchId
            )
            if (res.isSuccess) count++
        }
        Result.success(count)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    // --- NOTIFICATIONS, SUPPORT, REFERRALS ---
    sealed interface LiveNotificationSnapshotEvent {
        data class InitialBaseline(val notifications: List<AppNotification>) : LiveNotificationSnapshotEvent
        data class LiveAdded(val notification: AppNotification) : LiveNotificationSnapshotEvent
    }

    /**
     * Read-only Inbox / Notification Center stream.
     * Kept completely separate from live popup/OS-alert triggers so historical items
     * remain browsable without ever replaying popups on app open.
     */
    fun observeMyNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereEqualTo("recipientAuthUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                    .filter { !it.dismissed }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("notifications", uid)

    /**
     * Real-time live notification stream strictly filtered for post-cutoff events:
     * 1. Absorbs the initial attach snapshot as [LiveNotificationSnapshotEvent.InitialBaseline]
     *    so historical DB records NEVER replay as popups on app launch or listener attach.
     * 2. Emits [LiveNotificationSnapshotEvent.LiveAdded] ONLY for subsequent newly added docs
     *    whose `createdAt` is strictly greater than [sinceMillis].
     * 3. Automatically detaches the Firestore snapshot listener via [awaitClose] on logout,
     *    account switch, or ViewModel unmount.
     */
    fun observeLiveNotificationEvents(
        uid: String,
        sinceMillis: Long
    ): Flow<LiveNotificationSnapshotEvent> = callbackFlow {
        if (uid.isBlank()) {
            close()
            return@callbackFlow
        }
        var initialSnapshotHandled = false
        val registration = db.collection("notifications")
            .whereEqualTo("recipientAuthUid", uid)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "notifications(live/$uid)")
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener

                if (!initialSnapshotHandled) {
                    initialSnapshotHandled = true
                    val baseline = snap.toObjects(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                    trySend(LiveNotificationSnapshotEvent.InitialBaseline(baseline))
                    return@addSnapshotListener
                }

                snap.documentChanges
                    .filter { it.type == DocumentChange.Type.ADDED }
                    .forEach { change ->
                        val notif = runCatching {
                            change.document.toObject(AppNotification::class.java, ServerTimestampBehavior.ESTIMATE)
                        }.getOrNull() ?: return@forEach
                        val createdMs = notif.createdAt?.toDate()?.time ?: 0L
                        if (createdMs > sinceMillis) {
                            trySend(LiveNotificationSnapshotEvent.LiveAdded(notif))
                        } else {
                            NotificationPopupGuard.logDecision(
                                shown = false,
                                notificationId = notif.id,
                                collapseKey = NotificationPopupGuard.computeCollapseKey(notif),
                                reason = NotificationPopupGuard.SkipReason.OLDER_THAN_CUTOFF.code
                            )
                        }
                    }
            }
        awaitClose { registration.remove() }
    }

    suspend fun loadUserNotificationState(uid: String): UserNotificationState? = try {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) {
            null
        } else {
            val doc = db.collection("notification_states").document(cleanUid).get().await()
            if (!doc.exists()) null
            else doc.toObject(UserNotificationState::class.java, ServerTimestampBehavior.ESTIMATE)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        null
    }

    suspend fun saveUserNotificationState(
        uid: String,
        lastSeenNotificationId: String,
        lastReadAtMillis: Long,
        lastSessionTimestampMillis: Long,
        seenNotificationIds: Collection<String>
    ): Result<Unit> = try {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) {
            Result.success(Unit)
        } else {
            val boundedIds = seenNotificationIds.map { it.trim() }.filter { it.isNotBlank() }.distinct().takeLast(200)
            db.collection("notification_states").document(cleanUid).set(
                mapOf(
                    "lastSeenNotificationId" to lastSeenNotificationId.trim().take(128),
                    "lastReadAtMillis" to lastReadAtMillis.coerceAtLeast(0L),
                    "lastSessionTimestampMillis" to lastSessionTimestampMillis.coerceAtLeast(0L),
                    "seenNotificationIds" to boundedIds,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun sendNotification(
        recipientAuthUid: String,
        orderId: String,
        title: String,
        body: String,
        type: String,
        targetRole: String = "",
        orderStatus: String = "",
        ttlMillis: Long? = null
    ) {
        try {
            val notifId = newId("ntf")
            val normalizedType = type.trim().ifBlank { "ORDER_UPDATE" }
            val resolvedOrderStatus = orderStatus.trim().uppercase().ifBlank {
                if (NotificationPopupGuard.isOrderStatusNotification(normalizedType)) {
                    if (normalizedType.equals("ORDER_CANCELLED", ignoreCase = true)) "CANCELLED" else normalizedType.uppercase()
                } else ""
            }
            val collapseKey = when {
                orderId.isNotBlank() && resolvedOrderStatus.isNotBlank() ->
                    "order_${orderId.trim()}_$resolvedOrderStatus"
                orderId.isNotBlank() ->
                    "order_${orderId.trim()}_${normalizedType.uppercase()}"
                else -> "notif_$notifId"
            }.take(160)
            val resolvedTtl = ttlMillis ?: NotificationPopupGuard.computeDefaultTtlMillis(normalizedType, resolvedOrderStatus)
            val expiresAtMillis = System.currentTimeMillis() + resolvedTtl
            val cleanRole = targetRole.trim().uppercase().takeIf {
                it in setOf("CUSTOMER", "VENDOR", "PARTNER", "ADMIN")
            }.orEmpty()

            db.collection("notifications").document(notifId).set(
                mapOf(
                    "recipientAuthUid" to recipientAuthUid,
                    "orderId" to orderId,
                    "title" to title,
                    "body" to body,
                    "type" to normalizedType,
                    "read" to false,
                    "dismissed" to false,
                    "collapseKey" to collapseKey,
                    "targetRole" to cleanRole,
                    "orderStatus" to resolvedOrderStatus,
                    "expiresAtMillis" to expiresAtMillis,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> = try {
        requireUserId()
        db.collection("notifications").document(notificationId).update("read", true).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun dismissNotification(notificationId: String): Result<Unit> = try {
        requireUserId()
        db.collection("notifications").document(notificationId).update(
            mapOf(
                "read" to true,
                "dismissed" to true
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun markAllNotificationsRead(notificationIds: List<String>): Result<Unit> = try {
        requireUserId()
        val uniqueIds = notificationIds.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        uniqueIds.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { id ->
                batch.update(db.collection("notifications").document(id), "read", true)
            }
            batch.commit().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun observeMySupportTickets(uid: String): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .whereEqualTo("userAuthUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("support_tickets", uid)

    fun observeAllSupportTicketsForAdmin(): Flow<List<SupportTicket>> =
        db.collection("support_tickets")
            .snapshots()
            .map { snap ->
                snap.toObjects(SupportTicket::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("support_tickets")

    suspend fun submitSupportTicket(
        userName: String,
        userRole: String,
        subject: String,
        message: String,
        orderId: String? = null,
        ledgerEntryId: String? = null,
        disputeType: String? = null
    ): Result<Unit> = try {
        val uid = requireUserId()
        val id = newId("tkt")
        val payload = mapOf(
            "userAuthUid" to uid,
            "userName" to userName,
            "userRole" to userRole,
            "subject" to subject.trim(),
            "message" to message.trim(),
            "status" to "OPEN",
            "orderId" to orderId?.takeIf { it.isNotBlank() },
            "ledgerEntryId" to ledgerEntryId?.takeIf { it.isNotBlank() },
            "disputeType" to disputeType?.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }
        val idempotencyKey = FirestoreSyncManager.generateIdempotencyKey(
            scope = "USER_TO_ADMIN",
            entityType = "SUPPORT_TICKET",
            entityId = id,
            actionToken = "${uid}_${subject.trim().take(24)}"
        )
        FirestoreSyncManager.executeWithRetryBackoff(
            operationTag = "CREATE_SUPPORT_TICKET",
            direction = "USERS_TO_ADMIN",
            idempotencyKey = idempotencyKey
        ) {
            db.collection("support_tickets").document(id).set(payload).await()
        }
        publishSyncBroadcastEvent(
            scope = "USER_TO_ADMIN",
            eventType = "SUPPORT_REQUEST_CREATED",
            entityType = "SUPPORT_TICKET",
            entityId = id,
            actorRole = userRole.trim().uppercase().ifBlank { "CUSTOMER" },
            actionToken = id,
            summary = "New support/refund request submitted (${disputeType ?: "GENERAL"})"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "support_tickets")
        Result.failure(e)
    }

    suspend fun adminReplySupportTicket(ticketId: String, reply: String, resolved: Boolean): Result<Unit> = try {
        requireUserId()
        db.collection("support_tickets").document(ticketId).update(
            mapOf(
                "adminReply" to reply.trim(),
                "status" to if (resolved) "RESOLVED" else "OPEN",
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "support_tickets/$ticketId")
        Result.failure(e)
    }

    fun observeMyReferrals(uid: String): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .whereEqualTo("referrerAuthUid", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(ReferralRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("referrals", uid)

    fun observeAllReferralsForAdmin(): Flow<List<ReferralRecord>> =
        db.collection("referrals")
            .snapshots()
            .map { snap ->
                snap.toObjects(ReferralRecord::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("referrals")

    // --- ADMIN SETTINGS & SECURITY ---
    suspend fun verifyAdminLogin(username: String, password: String): Result<Boolean> = try {
        if (PasswordHasher.isDeveloperBypassUserId(username)) {
            return Result.failure(
                IllegalArgumentException("Developer test login is for Users only and is not permitted for Admin.")
            )
        }
        val uid = requireAdminGoogleUid()
        val snap = db.collection("app_settings").document("admin_credentials").get().await()
        val ok = if (!snap.exists()) {
            val defaultValid = PasswordHasher.verifyDefaultAdminCredentials(username, password)
            if (defaultValid) {
                val (salt, hash) = PasswordHasher.defaultAdminCredentialsPair()
                db.collection("app_settings").document("admin_credentials").set(
                    mapOf(
                        "adminUsername" to PasswordHasher.DEFAULT_ADMIN_USERNAME,
                        "passwordHash" to hash,
                        "passwordSalt" to salt,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            defaultValid
        } else {
            val storedUser = snap.getString("adminUsername") ?: PasswordHasher.DEFAULT_ADMIN_USERNAME
            val storedSalt = snap.getString("passwordSalt") ?: ""
            val storedHash = snap.getString("passwordHash") ?: ""
            username.trim() == storedUser && PasswordHasher.verifyPassword(password, storedSalt, storedHash)
        }
        if (ok) {
            // Ensure an /admins/{uid} marker exists for fast rule resolution
            val email = auth.currentUser?.email ?: "admin@emokart.in"
            runCatching {
                val markerRef = db.collection("admins").document(uid)
                if (!markerRef.get().await().exists()) {
                    markerRef.set(
                        mapOf(
                            "userId" to uid,
                            "email" to email,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
        Result.success(ok)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.GET, "app_settings/admin_credentials")
        val email = auth.currentUser?.email ?: "not signed in"
        Result.failure(
            IllegalStateException(
                "Google account ($email) is not authorized for Admin Firestore access. Please deploy updated rules or sign in with an authorized Admin Google email."
            )
        )
    }

    suspend fun verifyGoogleAdminSession(): Result<String> = try {
        val uid = requireAdminGoogleUid()
        val email = auth.currentUser?.email ?: "admin@emokart.in"
        val normalizedEmail = email.trim().lowercase()
        // Verify live Firestore Admin RBAC (passes for Primary Admins, Authorized Play Review Admins, and /admins/{uid})
        db.collection("admin_audit_logs").limit(1).get().await()
        // Only Primary Admins persist /admins/{uid} markers so revoking a Play reviewer in /authorized_review_admins takes effect immediately
        if (normalizedEmail == "emokart27@gmail.com" || normalizedEmail == "debibratam@gmail.com") {
            runCatching {
                val markerRef = db.collection("admins").document(uid)
                if (!markerRef.get().await().exists()) {
                    markerRef.set(
                        mapOf(
                            "userId" to uid,
                            "email" to email,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }
        }
        Result.success(email)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.LIST, "admin_audit_logs")
        val email = auth.currentUser?.email ?: "not signed in"
        // Sign out unauthorized Google accounts so a rejected Admin sign-in never blocks Customer/Vendor/Partner writes.
        runCatching { auth.signOut() }
        Result.failure(
            IllegalStateException(
                "Google account ($email) is not authorized for live Admin Firestore access. Ask a Primary Admin to add this email under Play Review Live Cloud Sync Access."
            )
        )
    }

    suspend fun changeAdminPassword(oldPassword: String, newPassword: String): Result<Unit> = try {
        requireAdminGoogleUid()
        val docRef = db.collection("app_settings").document("admin_credentials")
        val snap = docRef.get().await()
        val oldValid = if (!snap.exists()) {
            PasswordHasher.verifyDefaultAdminCredentials(PasswordHasher.DEFAULT_ADMIN_USERNAME, oldPassword)
        } else {
            val salt = snap.getString("passwordSalt") ?: ""
            val hash = snap.getString("passwordHash") ?: ""
            PasswordHasher.verifyPassword(oldPassword, salt, hash)
        }
        if (!oldValid) return Result.failure(IllegalArgumentException("Current password is incorrect"))

        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(newPassword, newSalt)
        docRef.set(
            mapOf(
                "adminUsername" to (snap.getString("adminUsername") ?: PasswordHasher.DEFAULT_ADMIN_USERNAME),
                "passwordHash" to newHash,
                "passwordSalt" to newSalt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "app_settings/admin_credentials")
        Result.failure(e)
    }

    /**
     * Resets the Admin Console password when the Admin forgets it.
     * Security is enforced both client-side and server-side by Firestore rules on
     * `app_settings/admin_credentials`, which strictly allow writes only for verified
     * authorized Admin Google accounts (`isAdmin()`).
     */
    suspend fun resetAdminPasswordWithGoogleAuth(
        newPassword: String,
        targetUsername: String? = null
    ): Result<String> = try {
        val uid = requireAdminGoogleUid()
        val trimmedPass = newPassword.trim()
        if (trimmedPass.length < 8) {
            return Result.failure(IllegalArgumentException("New Admin password must be at least 8 characters long"))
        }
        if (!trimmedPass.any { it.isLetter() } || !trimmedPass.any { it.isDigit() }) {
            return Result.failure(IllegalArgumentException("New Admin password must include at least one letter and one number"))
        }
        val docRef = db.collection("app_settings").document("admin_credentials")
        val snap = runCatching { docRef.get().await() }.getOrNull()
        val existingUser = snap?.getString("adminUsername")?.trim().orEmpty()
            .ifBlank { PasswordHasher.DEFAULT_ADMIN_USERNAME }
        val requestedUser = targetUsername?.trim().orEmpty()
        if (requestedUser.isNotBlank() && PasswordHasher.isDeveloperBypassUserId(requestedUser)) {
            return Result.failure(IllegalArgumentException("Demo username cannot be used for live Admin credentials"))
        }
        val resolvedUsername = when {
            requestedUser.length in 3..100 -> requestedUser
            else -> existingUser
        }

        val newSalt = PasswordHasher.generateSalt()
        val newHash = PasswordHasher.hashPassword(trimmedPass, newSalt)
        docRef.set(
            mapOf(
                "adminUsername" to resolvedUsername,
                "passwordHash" to newHash,
                "passwordSalt" to newSalt,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        // Ensure /admins/{uid} marker exists for fast rule checks
        val email = auth.currentUser?.email ?: "admin@emokart.in"
        runCatching {
            val markerRef = db.collection("admins").document(uid)
            if (!markerRef.get().await().exists()) {
                markerRef.set(
                    mapOf(
                        "userId" to uid,
                        "email" to email,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        Result.success(resolvedUsername)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "app_settings/admin_credentials")
        val email = auth.currentUser?.email ?: "not signed in"
        Result.failure(
            IllegalStateException(
                "Google account ($email) is not authorized to reset the Admin password. Please sign in with an authorized Admin Google email."
            )
        )
    }

    suspend fun saveLegalSettings(terms: String, privacy: String, refund: String): Result<Unit> = try {
        requireUserId()
        db.collection("app_settings").document("legal").set(
            mapOf(
                "termsAndConditions" to terms.trim(),
                "privacyPolicy" to privacy.trim(),
                "refundRules" to refund.trim(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/legal")
        Result.failure(e)
    }

    suspend fun saveReferEarnSettings(enabled: Boolean, referrerBonus: Double, refereeBonus: Double): Result<Unit> = try {
        requireUserId()
        db.collection("app_settings").document("refer_earn").set(
            mapOf(
                "referEnabled" to enabled,
                "referrerBonus" to referrerBonus.coerceAtLeast(0.0),
                "refereeBonus" to refereeBonus.coerceAtLeast(0.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/refer_earn")
        Result.failure(e)
    }

    suspend fun saveMapsConfigSettings(apiKey: String, defaultCommissionPercent: Double): Result<Unit> = try {
        requireUserId()
        db.collection("app_settings").document("maps_config").set(
            mapOf(
                "googleMapsApiKey" to apiKey.trim(),
                "defaultCommissionPercent" to defaultCommissionPercent.coerceIn(0.0, 60.0),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/maps_config")
        Result.failure(e)
    }

    suspend fun saveDeliverySettings(settings: DeliverySettings): Result<Unit> = try {
        requireUserId()
        val idempotencyKey = FirestoreSyncManager.generateIdempotencyKey(
            scope = "GLOBAL",
            entityType = "DELIVERY_SETTINGS",
            entityId = "delivery_settings",
            actionToken = "${settings.baseDeliveryCharge}_${settings.platformFee}_${settings.defaultPackagingCharge}_${settings.orderGstPercent}_${settings.codEnabled}"
        )
        FirestoreSyncManager.executeWithRetryBackoff(
            operationTag = "SAVE_DELIVERY_SETTINGS",
            direction = "ADMIN_TO_USERS",
            idempotencyKey = idempotencyKey
        ) {
            db.collection("app_settings").document("delivery_settings").set(
                mapOf(
                    "enableShopWiseMinOrder" to settings.enableShopWiseMinOrder,
                    "globalMinOrderAmount" to settings.globalMinOrderAmount.coerceIn(0.0, 100000.0),
                    "freeDeliveryAmount" to settings.freeDeliveryAmount.coerceIn(0.0, 100000.0),
                    "baseDeliveryCharge" to settings.baseDeliveryCharge.coerceIn(0.0, 10000.0),
                    "perKmCharge" to settings.perKmCharge.coerceIn(0.0, 1000.0),
                    "deliveryRadiusKm" to settings.deliveryRadiusKm.coerceIn(0.0, 500.0),
                    "platformFee" to settings.platformFee.coerceIn(0.0, 1000.0),
                    "defaultPackagingCharge" to settings.defaultPackagingCharge.coerceIn(0.0, 1000.0),
                    "orderGstPercent" to settings.orderGstPercent.coerceIn(0.0, 28.0),
                    "partnerDispatchRadiusKm" to settings.partnerDispatchRadiusKm.coerceIn(1.0, 100.0),
                    "offerTimeoutSeconds" to settings.offerTimeoutSeconds.coerceIn(10, 180),
                    "codEnabled" to settings.codEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        publishSyncBroadcastEvent(
            scope = "GLOBAL",
            eventType = "FEES_UPDATED",
            entityType = "DELIVERY_SETTINGS",
            entityId = "delivery_settings",
            actorRole = "ADMIN",
            actionToken = "${settings.baseDeliveryCharge}_${settings.defaultPackagingCharge}_${settings.orderGstPercent}_${System.currentTimeMillis() / 5_000L}",
            summary = "Delivery fees, packaging (${FormatUtils.inr(settings.defaultPackagingCharge)}), GST (${settings.orderGstPercent}%), & COD policy synced to all devices"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/delivery_settings")
        Result.failure(e)
    }

    suspend fun updateVendorPackagingFee(
        vendorId: String,
        packagingFee: Double
    ): Result<Unit> = try {
        requireUserId()
        val sanitized = kotlin.math.round(packagingFee.coerceIn(0.0, 10000.0) * 100.0) / 100.0
        db.collection("vendors").document(vendorId).update(
            mapOf(
                "packagingFee" to sanitized,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "vendors/$vendorId")
        Result.failure(e)
    }

    suspend fun saveCustomerFilterConfig(
        config: CustomerFilterConfig,
        actorName: String = "Platform Admin"
    ): Result<Unit> = try {
        val uid = requireUserId()
        val sanitizedOptions = config.customOptions
            .filter { it.id.isNotBlank() && it.label.isNotBlank() }
            .take(30)
            .mapIndexed { idx, opt -> opt.copy(sortOrder = idx).toMap() }
        val cleanCap = (kotlin.math.round(config.maxPriceSliderCap.coerceIn(100.0, 50000.0) * 100.0) / 100.0)

        db.collection("app_settings").document("customer_filters").set(
            mapOf(
                "filtersBarEnabled" to config.filtersBarEnabled,
                "showSortSection" to config.showSortSection,
                "showDietarySection" to config.showDietarySection,
                "showPriceRangeSection" to config.showPriceRangeSection,
                "showRatingSection" to config.showRatingSection,
                "showOffersOnlyToggle" to config.showOffersOnlyToggle,
                "showFastDeliveryToggle" to config.showFastDeliveryToggle,
                "maxPriceSliderCap" to cleanCap,
                "customOptions" to sanitizedOptions,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "CUSTOMER_FILTERS_UPDATE",
            targetVendorId = null,
            targetVendorName = null,
            targetEntityId = "customer_filters",
            summary = "Updated customer filters (${sanitizedOptions.size} custom chips, bar=${if (config.filtersBarEnabled) "ON" else "OFF"})",
            details = "Max price cap ₹${cleanCap.toInt()}, Sort=${config.showSortSection}, Dietary=${config.showDietarySection}, Rating=${config.showRatingSection}, Offers=${config.showOffersOnlyToggle}"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/customer_filters")
        Result.failure(e)
    }

    suspend fun saveUpiConfigSettings(settings: UpiConfigSettings): Result<Unit> = try {
        requireUserId()
        db.collection("app_settings").document("upi_config").set(
            mapOf(
                "upiEnabled" to settings.upiEnabled,
                "merchantUpiId" to settings.merchantUpiId.trim().take(120),
                "merchantPayeeName" to settings.merchantPayeeName.trim().ifBlank { "Aaharee Marketplace" }.take(120),
                "merchantCode" to settings.merchantCode.trim().take(20),
                "transactionNotePrefix" to settings.transactionNotePrefix.trim().ifBlank { "Aaharee Order" }.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/upi_config")
        Result.failure(e)
    }

    suspend fun saveGooglePayConfigSettings(settings: GooglePayConfigSettings): Result<Unit> = try {
        requireAdminGoogleUid()
        val env = if (settings.environment.uppercase() == "PRODUCTION") "PRODUCTION" else "TEST"
        db.collection("app_settings").document("google_pay_config").set(
            mapOf(
                "googlePayEnabled" to settings.googlePayEnabled,
                "environment" to env,
                "merchantId" to settings.merchantId.trim().take(120),
                "merchantName" to settings.merchantName.trim().ifBlank { "Aaharee Marketplace" }.take(120),
                "merchantVpa" to settings.merchantVpa.trim().take(120),
                "gatewayName" to settings.gatewayName.trim().take(80),
                "gatewayMerchantId" to settings.gatewayMerchantId.trim().take(120),
                "merchantCategoryCode" to settings.merchantCategoryCode.trim().take(20),
                "transactionNotePrefix" to settings.transactionNotePrefix.trim().ifBlank { "Aaharee Order" }.take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/google_pay_config")
        Result.failure(e)
    }

    suspend fun saveCommissionEngineSettings(settings: CommissionEngineSettings): Result<Unit> = try {
        requireUserId()
        val vendorCycle = if (settings.vendorSettlementCycle in listOf("WEEKLY", "BI_WEEKLY", "INSTANT")) settings.vendorSettlementCycle else "WEEKLY"
        val partnerCycle = if (settings.partnerSettlementCycle in listOf("DAILY", "INSTANT")) settings.partnerSettlementCycle else "DAILY"
        db.collection("app_settings").document("commission_engine").set(
            mapOf(
                "foodCommissionPercent" to settings.foodCommissionPercent.coerceIn(0.0, 60.0),
                "bakeryCommissionPercent" to settings.bakeryCommissionPercent.coerceIn(0.0, 60.0),
                "groceryCommissionPercent" to settings.groceryCommissionPercent.coerceIn(0.0, 60.0),
                "vegetablesCommissionPercent" to settings.vegetablesCommissionPercent.coerceIn(0.0, 60.0),
                "tieredVolumeDiscountPercent" to settings.tieredVolumeDiscountPercent.coerceIn(0.0, 30.0),
                "excludePackagingFromCommission" to settings.excludePackagingFromCommission,
                "promoPlatformSharePercent" to settings.promoPlatformSharePercent.coerceIn(0.0, 100.0),
                "riderBasePickupFee" to settings.riderBasePickupFee.coerceIn(0.0, 1000.0),
                "riderPerKmRate" to settings.riderPerKmRate.coerceIn(0.0, 500.0),
                "riderWaitingPayPerMin" to settings.riderWaitingPayPerMin.coerceIn(0.0, 200.0),
                "defaultSurgeMultiplier" to settings.defaultSurgeMultiplier.coerceIn(1.0, 5.0),
                "batchOrderBonus" to settings.batchOrderBonus.coerceIn(0.0, 1000.0),
                "streakTargetOrders" to settings.streakTargetOrders.coerceIn(1, 200),
                "streakBonusAmount" to settings.streakBonusAmount.coerceIn(0.0, 10000.0),
                "hourlyGuaranteeAmount" to settings.hourlyGuaranteeAmount.coerceIn(0.0, 5000.0),
                "tipPassThroughPercent" to settings.tipPassThroughPercent.coerceIn(0.0, 100.0),
                "codLimitAmount" to settings.codLimitAmount.coerceIn(0.0, 100000.0),
                "gstOnCommissionPercent" to settings.gstOnCommissionPercent.coerceIn(0.0, 40.0),
                "tcsPercent" to settings.tcsPercent.coerceIn(0.0, 20.0),
                "vendorTdsPercent" to settings.vendorTdsPercent.coerceIn(0.0, 20.0),
                "riderTdsPercent" to settings.riderTdsPercent.coerceIn(0.0, 20.0),
                "vendorSettlementCycle" to vendorCycle,
                "partnerSettlementCycle" to partnerCycle,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/commission_engine")
        Result.failure(e)
    }

    suspend fun savePartnerPayoutSettings(settings: PartnerPayoutSettings): Result<Unit> = try {
        requireUserId()
        val commType = if (settings.partnerCommissionType == "FLAT") "FLAT" else "PERCENTAGE"
        val commVal = if (commType == "PERCENTAGE") settings.partnerCommissionValue.coerceIn(0.0, 60.0)
        else settings.partnerCommissionValue.coerceIn(0.0, 1000.0)
        db.collection("app_settings").document("partner_payout_config").set(
            mapOf(
                "baseDeliveryAmount" to PartnerPayoutCalculator.round2(settings.baseDeliveryAmount.coerceIn(0.0, 2000.0)),
                "baseDistanceThresholdKm" to PartnerPayoutCalculator.round2(settings.baseDistanceThresholdKm.coerceIn(0.0, 50.0)),
                "perKmRate" to PartnerPayoutCalculator.round2(settings.perKmRate.coerceIn(0.0, 500.0)),
                "incentivesEnabled" to settings.incentivesEnabled,
                "dailyTargetOrders" to settings.dailyTargetOrders.coerceIn(1, 200),
                "dailyTargetBonus" to PartnerPayoutCalculator.round2(settings.dailyTargetBonus.coerceIn(0.0, 10000.0)),
                "peakHourBonusEnabled" to settings.peakHourBonusEnabled,
                "peakHourBonusAmount" to PartnerPayoutCalculator.round2(settings.peakHourBonusAmount.coerceIn(0.0, 1000.0)),
                "batchOrderBonus" to PartnerPayoutCalculator.round2(settings.batchOrderBonus.coerceIn(0.0, 1000.0)),
                "partnerCommissionEnabled" to settings.partnerCommissionEnabled,
                "partnerCommissionType" to commType,
                "partnerCommissionValue" to PartnerPayoutCalculator.round2(commVal),
                "surgeEnabled" to settings.surgeEnabled,
                "surgeMultiplier" to PartnerPayoutCalculator.round2(settings.surgeMultiplier.coerceIn(1.0, 5.0)),
                "rainSurgeFlatBonus" to PartnerPayoutCalculator.round2(settings.rainSurgeFlatBonus.coerceIn(0.0, 1000.0)),
                "waitingPayEnabled" to settings.waitingPayEnabled,
                "waitingGraceMinutes" to settings.waitingGraceMinutes.coerceIn(0, 120),
                "waitingChargePerMin" to PartnerPayoutCalculator.round2(settings.waitingChargePerMin.coerceIn(0.0, 200.0)),
                "tipsPassThroughEnabled" to settings.tipsPassThroughEnabled,
                "tipPassThroughPercent" to PartnerPayoutCalculator.round2(settings.tipPassThroughPercent.coerceIn(0.0, 100.0)),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/partner_payout_config")
        Result.failure(e)
    }

    // --- VENDOR COMMISSION & PAYOUT MODULE [0.6.2] ---
    fun observeVendorCommissionConfig(): Flow<VendorCommissionConfig> =
        db.collection("app_settings").document("vendor_commission_config")
            .snapshots()
            .map { snap ->
                if (!snap.exists()) VendorCommissionConfig()
                else VendorCommissionConfig(
                    commissionModel = snap.getString("commissionModel") ?: "PERCENTAGE",
                    defaultCommissionPercent = snap.getDouble("defaultCommissionPercent") ?: 15.0,
                    defaultFlatFeePerOrder = snap.getDouble("defaultFlatFeePerOrder") ?: 0.0,
                    calculationBase = snap.getString("calculationBase") ?: "SUBTOTAL",
                    payoutCycle = snap.getString("payoutCycle") ?: "WEEKLY",
                    minPayoutThreshold = snap.getDouble("minPayoutThreshold") ?: 200.0,
                    applyMode = snap.getString("applyMode") ?: "NEW_ONLY"
                )
            }
            .handleStreamErrors("app_settings/vendor_commission_config", operationType = OperationType.GET)

    suspend fun saveVendorCommissionConfig(
        config: VendorCommissionConfig,
        applyToAllExistingVendors: Boolean,
        previousConfig: VendorCommissionConfig,
        actorName: String = "Admin"
    ): Result<Int> = try {
        val uid = requireUserId()
        val cleanModel = config.commissionModel.uppercase().takeIf { it in listOf("PERCENTAGE", "FLAT", "HYBRID") } ?: "PERCENTAGE"
        val cleanPct = VendorCommissionCalculator.round2(config.defaultCommissionPercent.coerceIn(0.0, 60.0))
        val cleanFlat = VendorCommissionCalculator.round2(config.defaultFlatFeePerOrder.coerceIn(0.0, 5000.0))
        val cleanBase = if (config.calculationBase.equals("GROSS_ORDER_VALUE", ignoreCase = true)) "GROSS_ORDER_VALUE" else "SUBTOTAL"
        val cleanCycle = config.payoutCycle.uppercase().takeIf { it in listOf("DAILY", "WEEKLY", "BI_WEEKLY", "MANUAL") } ?: "WEEKLY"
        val cleanMin = VendorCommissionCalculator.round2(config.minPayoutThreshold.coerceIn(0.0, 100000.0))
        val applyMode = if (applyToAllExistingVendors) "ALL_EXISTING" else "NEW_ONLY"

        db.collection("app_settings").document("vendor_commission_config").set(
            mapOf(
                "commissionModel" to cleanModel,
                "defaultCommissionPercent" to cleanPct,
                "defaultFlatFeePerOrder" to cleanFlat,
                "calculationBase" to cleanBase,
                "payoutCycle" to cleanCycle,
                "minPayoutThreshold" to cleanMin,
                "applyMode" to applyMode,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        var updatedVendorsCount = 0
        if (applyToAllExistingVendors) {
            val allVendors = db.collection("vendors").get().await()
            for (doc in allVendors.documents) {
                doc.reference.update(
                    mapOf(
                        "useGlobalCommission" to true,
                        "commissionModel" to cleanModel,
                        "commissionRate" to cleanPct,
                        "flatCommissionFee" to cleanFlat,
                        "calculationBase" to cleanBase,
                        "payoutCycle" to cleanCycle,
                        "minPayoutThreshold" to cleanMin,
                        "commissionEffectiveFromMillis" to null,
                        "commissionEffectiveToMillis" to null,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                updatedVendorsCount++
            }
        }

        val prevRule = VendorCommissionCalculator.formatRuleSummary(
            VendorCommissionCalculator.resolveRule(Vendor(useGlobalCommission = true), previousConfig)
        )
        val newRule = VendorCommissionCalculator.formatRuleSummary(
            VendorCommissionCalculator.resolveRule(
                Vendor(useGlobalCommission = true),
                VendorCommissionConfig(cleanModel, cleanPct, cleanFlat, cleanBase, cleanCycle, cleanMin, applyMode)
            )
        )
        recordCommissionAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            scope = "GLOBAL",
            vendorId = null,
            vendorName = null,
            previousSummary = prevRule,
            newSummary = newRule,
            effectiveFromMillis = null,
            effectiveToMillis = null,
            note = if (applyToAllExistingVendors) "Applied to all $updatedVendorsCount existing vendors" else "Applied to global-default & new vendors only"
        )
        Result.success(updatedVendorsCount)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/vendor_commission_config")
        Result.failure(e)
    }

    suspend fun adminSaveVendorCommissionOverride(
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
        note: String?,
        globalConfig: VendorCommissionConfig,
        actorName: String = "Admin"
    ): Result<Unit> = try {
        val uid = requireUserId()
        val cleanModel = commissionModel.uppercase().takeIf { it in listOf("PERCENTAGE", "FLAT", "HYBRID") } ?: "PERCENTAGE"
        val cleanPct = VendorCommissionCalculator.round2(commissionRate.coerceIn(0.0, 60.0))
        val cleanFlat = VendorCommissionCalculator.round2(flatCommissionFee.coerceIn(0.0, 5000.0))
        val cleanBase = if (calculationBase.equals("GROSS_ORDER_VALUE", ignoreCase = true)) "GROSS_ORDER_VALUE" else "SUBTOTAL"
        val cleanCycle = payoutCycle.uppercase().takeIf { it in listOf("DAILY", "WEEKLY", "BI_WEEKLY", "MANUAL") } ?: globalConfig.payoutCycle
        val cleanMin = VendorCommissionCalculator.round2(minPayoutThreshold.coerceIn(0.0, 100000.0))

        val prevRule = VendorCommissionCalculator.formatRuleSummary(
            VendorCommissionCalculator.resolveRule(vendor, globalConfig)
        )
        val updates = mutableMapOf<String, Any?>(
            "useGlobalCommission" to useGlobal,
            "commissionModel" to if (useGlobal) globalConfig.commissionModel else cleanModel,
            "commissionRate" to if (useGlobal) globalConfig.defaultCommissionPercent else cleanPct,
            "flatCommissionFee" to if (useGlobal) globalConfig.defaultFlatFeePerOrder else cleanFlat,
            "calculationBase" to if (useGlobal) globalConfig.calculationBase else cleanBase,
            "payoutCycle" to if (useGlobal) globalConfig.payoutCycle else cleanCycle,
            "minPayoutThreshold" to if (useGlobal) globalConfig.minPayoutThreshold else cleanMin,
            "commissionEffectiveFromMillis" to if (useGlobal) null else effectiveFromMillis,
            "commissionEffectiveToMillis" to if (useGlobal) null else effectiveToMillis,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("vendors").document(vendor.id).update(updates).await()

        val updatedVendor = vendor.copy(
            useGlobalCommission = useGlobal,
            commissionModel = if (useGlobal) globalConfig.commissionModel else cleanModel,
            commissionRate = if (useGlobal) globalConfig.defaultCommissionPercent else cleanPct,
            flatCommissionFee = if (useGlobal) globalConfig.defaultFlatFeePerOrder else cleanFlat,
            calculationBase = if (useGlobal) globalConfig.calculationBase else cleanBase,
            payoutCycle = if (useGlobal) globalConfig.payoutCycle else cleanCycle,
            minPayoutThreshold = if (useGlobal) globalConfig.minPayoutThreshold else cleanMin,
            commissionEffectiveFromMillis = if (useGlobal) null else effectiveFromMillis,
            commissionEffectiveToMillis = if (useGlobal) null else effectiveToMillis
        )
        val nextSummary = if (useGlobal) {
            "Reset to Global Default (${VendorCommissionCalculator.formatRuleSummary(VendorCommissionCalculator.resolveRule(updatedVendor, globalConfig))})"
        } else {
            val customRule = EffectiveVendorCommissionRuleSummary(cleanModel, cleanPct, cleanFlat, cleanBase, cleanCycle, cleanMin)
            "Custom Override: $customRule"
        }
        recordCommissionAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            scope = if (useGlobal) "VENDOR_RESET" else "VENDOR_OVERRIDE",
            vendorId = vendor.id,
            vendorName = vendor.shopName,
            previousSummary = prevRule,
            newSummary = nextSummary,
            effectiveFromMillis = if (useGlobal) null else effectiveFromMillis,
            effectiveToMillis = if (useGlobal) null else effectiveToMillis,
            note = note?.trim()?.takeIf { it.isNotBlank() }
        )
        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "COMMISSION_UPDATED",
            targetVendorId = vendor.id,
            targetVendorName = vendor.shopName,
            targetEntityId = vendor.id,
            summary = nextSummary,
            details = note?.trim()?.takeIf { it.isNotBlank() }
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "vendors/${vendor.id}")
        Result.failure(e)
    }

    private fun EffectiveVendorCommissionRuleSummary(
        model: String,
        pct: Double,
        flat: Double,
        base: String,
        cycle: String,
        min: Double
    ): String {
        val m = when (model) {
            "FLAT" -> "Flat ₹$flat/order"
            "HYBRID" -> "$pct% + ₹$flat/order"
            else -> "$pct%"
        }
        return "$m on ${if (base == "GROSS_ORDER_VALUE") "Gross" else "Subtotal"} • $cycle • Min ₹$min"
    }

    fun observeCommissionAuditLogsForAdmin(): Flow<List<CommissionAuditLog>> =
        db.collection("commission_audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(CommissionAuditLog::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("commission_audit_logs")

    fun observeAdminAuditLogs(): Flow<List<AdminAuditLog>> =
        db.collection("admin_audit_logs")
            .snapshots()
            .map { snap ->
                snap.toObjects(AdminAuditLog::class.java, ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            }
            .handleStreamErrors("admin_audit_logs")

    suspend fun recordAdminAuditLog(
        actorAuthUid: String,
        actorName: String,
        actionType: String,
        targetVendorId: String?,
        targetVendorName: String?,
        targetEntityId: String?,
        summary: String,
        details: String? = null
    ) {
        try {
            val logId = newId("alog")
            val payload = mutableMapOf<String, Any>(
                "actorAuthUid" to actorAuthUid,
                "actorName" to actorName.take(120),
                "actionType" to actionType.trim().uppercase().take(60),
                "summary" to summary.trim().take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
            targetVendorId?.takeIf { it.isNotBlank() }?.let { payload["targetVendorId"] = it.take(128) }
            targetVendorName?.takeIf { it.isNotBlank() }?.let { payload["targetVendorName"] = it.take(120) }
            targetEntityId?.takeIf { it.isNotBlank() }?.let { payload["targetEntityId"] = it.take(128) }
            details?.takeIf { it.isNotBlank() }?.let { payload["details"] = it.take(500) }
            db.collection("admin_audit_logs").document(logId).set(payload).await()
        } catch (_: Exception) {
        }
    }

    private suspend fun recordCommissionAuditLog(
        actorAuthUid: String,
        actorName: String,
        scope: String,
        vendorId: String?,
        vendorName: String?,
        previousSummary: String,
        newSummary: String,
        effectiveFromMillis: Long?,
        effectiveToMillis: Long?,
        note: String?
    ) {
        try {
            val logId = newId("calog")
            val payload = mutableMapOf<String, Any>(
                "actorAuthUid" to actorAuthUid,
                "actorName" to actorName.take(120),
                "scope" to scope,
                "previousSummary" to previousSummary.take(300),
                "newSummary" to newSummary.take(300),
                "createdAt" to FieldValue.serverTimestamp()
            )
            vendorId?.takeIf { it.isNotBlank() }?.let { payload["vendorId"] = it }
            vendorName?.takeIf { it.isNotBlank() }?.let { payload["vendorName"] = it.take(120) }
            effectiveFromMillis?.let { payload["effectiveFromMillis"] = it }
            effectiveToMillis?.let { payload["effectiveToMillis"] = it }
            note?.takeIf { it.isNotBlank() }?.let { payload["note"] = it.take(300) }
            db.collection("commission_audit_logs").document(logId).set(payload).await()
        } catch (_: Exception) {
        }
    }

    suspend fun seedStarterIndianCatalog(): Result<Unit> = try {
        val uid = requireUserId()
        data class SeedVendor(
            val name: String,
            val cats: List<String>,
            val diet: String,
            val pin: String,
            val lat: Double,
            val lng: Double
        )
        data class SeedDish(
            val name: String,
            val category: String,
            val subCategory: String,
            val price: Double,
            val mrpPrice: Double,
            val unit: String,
            val foodType: String = "VEG"
        )

        val sampleVendors = listOf(
            SeedVendor("Udupi Sagar Pure Veg", listOf("FOOD", "BAKERY"), "PURE_VEG", "400001", 18.9310, 72.8315),
            SeedVendor("Spice Garden Kitchen", listOf("FOOD"), "BOTH", "400001", 18.9322, 72.8325),
            SeedVendor("Bombay Crust Bakery", listOf("BAKERY", "FOOD"), "BOTH", "400001", 18.9355, 72.8339),
            SeedVendor("Annapurna Kirana Mart", listOf("GROCERY"), "PURE_VEG", "400001", 18.9388, 72.8354),
            SeedVendor("Kisan Fresh Sabzi Mandi", listOf("VEGETABLES"), "PURE_VEG", "110001", 28.6328, 77.2197)
        )

        for (sv in sampleVendors) {
            val vId = newId("vnd")
            db.collection("vendors").document(vId).set(
                mapOf(
                    "ownerAuthUid" to uid,
                    "accountId" to "admin_seed",
                    "shopName" to sv.name,
                    "category" to sv.cats.first(),
                    "categories" to sv.cats,
                    "dietaryType" to sv.diet,
                    "pinCode" to sv.pin,
                    "servicePinCodes" to listOf(sv.pin, "400001", "560001"),
                    "locality" to if (sv.pin == "110001") "Connaught Place, Delhi" else "Fort, Mumbai",
                    "latitude" to sv.lat,
                    "longitude" to sv.lng,
                    "rating" to 4.6,
                    "ratingCount" to 18,
                    "approved" to true,
                    "active" to true,
                    "blocked" to false,
                    "commissionRate" to if (sv.cats.first() in listOf("FOOD", "BAKERY")) 15.0 else 10.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val items = when (sv.name) {
                "Udupi Sagar Pure Veg" -> listOf(
                    SeedDish("Butter Masala Dosa", "FOOD", "South Indian", 140.0, 170.0, "1 plate", "VEG"),
                    SeedDish("Pure Ghee Mysore Pak", "BAKERY", "Sweets & Mithai", 190.0, 220.0, "250 g", "VEG")
                )
                "Spice Garden Kitchen" -> listOf(
                    SeedDish("Paneer Tikka Biryani", "FOOD", "Biryani", 249.0, 299.0, "1 bowl", "VEG"),
                    SeedDish("Hyderabadi Chicken Dum Biryani", "FOOD", "Biryani", 299.0, 349.0, "1 bowl", "NON_VEG")
                )
                "Bombay Crust Bakery" -> listOf(
                    SeedDish("Eggless Chocolate Truffle Cake", "BAKERY", "Cakes", 499.0, 599.0, "500 g", "VEG"),
                    SeedDish("Butter Garlic Croissant", "BAKERY", "Breads", 110.0, 130.0, "2 pcs", "VEG"),
                    SeedDish("Spicy Chicken Puff", "BAKERY", "Puffs", 75.0, 90.0, "2 pcs", "NON_VEG")
                )
                "Annapurna Kirana Mart" -> listOf(
                    SeedDish("India Gate Basmati Rice", "GROCERY", "Rice & Grains", 420.0, 480.0, "5 kg", "VEG"),
                    SeedDish("Toor Dal Premium", "GROCERY", "Pulses", 165.0, 190.0, "1 kg", "VEG")
                )
                else -> listOf(
                    SeedDish("Farm Fresh Tomatoes", "VEGETABLES", "Daily Veggies", 38.0, 50.0, "1 kg", "VEG"),
                    SeedDish("Organic Bhindi (Okra)", "VEGETABLES", "Daily Veggies", 48.0, 60.0, "500 g", "VEG")
                )
            }
            for (item in items) {
                val pId = newId("prd")
                val discount = (((item.mrpPrice - item.price) / item.mrpPrice) * 100.0).toInt().coerceIn(0, 95)
                db.collection("products").document(pId).set(
                    mapOf(
                        "vendorId" to vId,
                        "vendorName" to sv.name,
                        "ownerAuthUid" to uid,
                        "name" to item.name,
                        "category" to item.category,
                        "subCategory" to item.subCategory,
                        "foodType" to item.foodType,
                        "description" to "Freshly prepared Indian ${item.subCategory} favorite",
                        "price" to item.price,
                        "mrpPrice" to item.mrpPrice,
                        "discountPercent" to discount,
                        "stockQty" to 40,
                        "unit" to item.unit,
                        "approved" to true,
                        "available" to true,
                        "rating" to 4.5,
                        "ratingCount" to 12,
                        "pinCodes" to listOf(sv.pin, "400001", "560001"),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "vendors")
        Result.failure(e)
    }

    // --- MULTI-GATEWAY PAYMENT SYSTEM (RAZORPAY & PAYTM) ---

    suspend fun savePaymentGatewayConfigAndVault(
        publicConfig: PaymentGatewayPublicConfig,
        secretVault: PaymentGatewaySecretVault,
        actorName: String = "Platform Admin"
    ): Result<Unit> = try {
        val uid = requireAdminGoogleUid()
        val cleanRzpMethods = publicConfig.razorpayMethods
            .map { it.trim().uppercase() }
            .filter { it in GatewayPaymentMethod.defaultCodes }
            .distinct()
            .ifEmpty { GatewayPaymentMethod.defaultCodes }
        val cleanPtmMethods = publicConfig.paytmMethods
            .map { it.trim().uppercase() }
            .filter { it in GatewayPaymentMethod.defaultCodes }
            .distinct()
            .ifEmpty { GatewayPaymentMethod.defaultCodes }

        db.collection("app_settings").document("payment_gateways_public").set(
            mapOf(
                "razorpayEnabled" to publicConfig.razorpayEnabled,
                "razorpayMode" to GatewayEnvironmentMode.fromCode(publicConfig.razorpayMode).code,
                "razorpayKeyId" to publicConfig.razorpayKeyId.trim().take(120),
                "razorpayMethods" to cleanRzpMethods,
                "paytmEnabled" to publicConfig.paytmEnabled,
                "paytmMode" to GatewayEnvironmentMode.fromCode(publicConfig.paytmMode).code,
                "paytmMerchantId" to publicConfig.paytmMerchantId.trim().take(120),
                "paytmWebsite" to publicConfig.paytmWebsite.trim().ifBlank { "WEBSTAGING" }.take(60),
                "paytmIndustryType" to publicConfig.paytmIndustryType.trim().ifBlank { "Retail" }.take(60),
                "paytmMethods" to cleanPtmMethods,
                "primaryGateway" to PaymentGatewayProvider.fromCode(publicConfig.primaryGateway).code,
                "allowCustomerChoice" to publicConfig.allowCustomerChoice,
                "paymentBackendBaseUrl" to publicConfig.paymentBackendBaseUrl.trim().trimEnd('/').take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        db.collection("admin_gateway_secrets").document("payment_gateways").set(
            mapOf(
                "razorpayKeySecretEnc" to secretVault.razorpayKeySecretEnc,
                "razorpayKeySecretMask" to secretVault.razorpayKeySecretMask,
                "razorpayWebhookSecretEnc" to secretVault.razorpayWebhookSecretEnc,
                "razorpayWebhookSecretMask" to secretVault.razorpayWebhookSecretMask,
                "paytmMerchantKeyEnc" to secretVault.paytmMerchantKeyEnc,
                "paytmMerchantKeyMask" to secretVault.paytmMerchantKeyMask,
                "paytmWebhookSecretEnc" to secretVault.paytmWebhookSecretEnc,
                "paytmWebhookSecretMask" to secretVault.paytmWebhookSecretMask,
                "encryptionVersion" to secretVault.encryptionVersion.ifBlank { "AES-256-GCM-v1" },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "PAYMENT_GATEWAYS_UPDATE",
            targetVendorId = null,
            targetVendorName = null,
            targetEntityId = "payment_gateways_public",
            summary = "Updated gateways: Razorpay=${if (publicConfig.razorpayEnabled) publicConfig.razorpayMode else "OFF"}, Paytm=${if (publicConfig.paytmEnabled) publicConfig.paytmMode else "OFF"}",
            details = "Primary=${publicConfig.primaryGateway}, CustomerChoice=${publicConfig.allowCustomerChoice}"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/payment_gateways_public")
        Result.failure(e)
    }

    suspend fun savePaymentGatewaySecretVaultOnly(
        secretVault: PaymentGatewaySecretVault,
        actorName: String = "Platform Admin"
    ): Result<Unit> = try {
        val uid = requireAdminGoogleUid()
        db.collection("admin_gateway_secrets").document("payment_gateways").set(
            mapOf(
                "razorpayKeySecretEnc" to secretVault.razorpayKeySecretEnc,
                "razorpayKeySecretMask" to secretVault.razorpayKeySecretMask,
                "razorpayWebhookSecretEnc" to secretVault.razorpayWebhookSecretEnc,
                "razorpayWebhookSecretMask" to secretVault.razorpayWebhookSecretMask,
                "paytmMerchantKeyEnc" to secretVault.paytmMerchantKeyEnc,
                "paytmMerchantKeyMask" to secretVault.paytmMerchantKeyMask,
                "paytmWebhookSecretEnc" to secretVault.paytmWebhookSecretEnc,
                "paytmWebhookSecretMask" to secretVault.paytmWebhookSecretMask,
                "encryptionVersion" to secretVault.encryptionVersion.ifBlank { "AES-256-GCM-v1" },
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "PAYMENT_VAULT_KEY_UPDATED",
            targetVendorId = null,
            targetVendorName = null,
            targetEntityId = "payment_gateways",
            summary = "Updated live PAYMENT_VAULT_SECRET & re-encrypted payment gateway vault",
            details = "ServerDecryptable=${secretVault.allSecretsServerDecryptable()}"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "admin_gateway_secrets/payment_gateways")
        Result.failure(e)
    }

    suspend fun createPendingGatewayOrder(
        customerAccount: Account,
        vendor: Vendor,
        deliveryAddress: String,
        pinCode: String,
        customerLat: Double,
        customerLng: Double,
        items: List<Map<String, Any>>,
        gateway: PaymentGatewayProvider,
        mode: GatewayEnvironmentMode,
        subMethod: GatewayPaymentMethod,
        surgeMultiplier: Double,
        breakdown: OrderFinancialBreakdown,
        appliedCouponCode: String? = null,
        appliedCouponId: String? = null,
        couponDiscountAmount: Double = 0.0,
        walletDiscountAmount: Double = 0.0
    ): Result<Pair<String, String>> = try {
        val uid = customerAccount.authUid.trim().ifBlank { requireUserId() }
        val orderId = newId("ord")
        val logId = newId("plog")
        val deliveryOtp = (1000..9999).random().toString()
        val safeVendorOwnerUid = vendor.ownerAuthUid.trim().ifBlank { vendor.accountId.ifBlank { vendor.id } }
        val pBreakdown = breakdown.partnerBreakdown
        val pSnap = breakdown.partnerPayoutSnapshot

        val payload = mapOf(
            "customerAuthUid" to uid,
            "customerAccountId" to customerAccount.id,
            "customerName" to customerAccount.fullName,
            "customerPhone" to customerAccount.phone,
            "deliveryAddress" to deliveryAddress.trim().take(400),
            "pinCode" to pinCode.trim(),
            "customerLat" to customerLat,
            "customerLng" to customerLng,
            "vendorId" to vendor.id,
            "vendorOwnerAuthUid" to safeVendorOwnerUid,
            "vendorName" to vendor.shopName,
            "vendorLat" to vendor.latitude,
            "vendorLng" to vendor.longitude,
            "partnerAuthUid" to "",
            "partnerAccountId" to "",
            "partnerName" to "",
            "partnerLat" to vendor.latitude,
            "partnerLng" to vendor.longitude,
            "items" to items,
            "subtotal" to breakdown.subtotal.coerceAtLeast(0.0),
            "deliveryFee" to breakdown.deliveryFee.coerceAtLeast(0.0),
            "tipAmount" to breakdown.tipAmount.coerceAtLeast(0.0),
            "discountAmount" to breakdown.discountAmount.coerceAtLeast(0.0),
            "appliedCouponCode" to appliedCouponCode?.trim()?.uppercase()?.takeIf { it.isNotBlank() },
            "appliedCouponId" to appliedCouponId?.trim()?.takeIf { it.isNotBlank() },
            "couponDiscountAmount" to couponDiscountAmount.coerceAtLeast(0.0),
            "walletDiscountAmount" to walletDiscountAmount.coerceAtLeast(0.0),
            "totalAmount" to breakdown.totalAmount.coerceAtLeast(0.0),
            "commissionPercent" to breakdown.commissionPercent.coerceIn(0.0, 60.0),
            "commissionAmount" to breakdown.commissionAmount,
            "vendorNetAmount" to breakdown.vendorNetAmount,
            "vendorCommissionModel" to breakdown.vendorCommissionModel,
            "vendorFlatCommissionFee" to breakdown.vendorFlatCommissionFee,
            "vendorCalculationBase" to breakdown.vendorCalculationBase,
            "vendorUsedCustomOverride" to breakdown.vendorUsedCustomOverride,
            "vendorRefundAmount" to 0.0,
            "partnerCommissionPercent" to if (pBreakdown.commissionType == "PERCENTAGE") pBreakdown.commissionValueApplied else 0.0,
            "partnerCommissionAmount" to pBreakdown.commissionDeduction,
            "partnerPayoutAmount" to pBreakdown.netPayout.coerceAtLeast(0.0),
            "paymentMethod" to gateway.code,
            "paymentGateway" to gateway.code,
            "paymentSubMethod" to subMethod.code,
            "gatewayMode" to mode.code,
            "gatewayOrderId" to "",
            "gatewayPaymentId" to "",
            "distanceKm" to breakdown.distanceKm,
            "platformFee" to breakdown.platformFee,
            "packagingFee" to breakdown.packagingFee,
            "orderGstPercent" to breakdown.orderGstPercent.coerceIn(0.0, 28.0),
            "orderGstAmount" to breakdown.orderGstAmount.coerceAtLeast(0.0),
            "cancellationFeeAmount" to 0.0,
            "previousCancellationFeeDue" to breakdown.pendingCancellationFeeDue.coerceAtLeast(0.0),
            "surgeMultiplier" to if (pSnap.surgeEnabled) pSnap.surgeMultiplier.coerceIn(1.0, 5.0) else surgeMultiplier.coerceIn(1.0, 5.0),
            "waitingPay" to pBreakdown.waitingPay,
            "gstAmount" to breakdown.gstAmount,
            "tcsAmount" to breakdown.tcsAmount,
            "vendorTdsAmount" to breakdown.vendorTdsAmount,
            "riderTdsAmount" to pBreakdown.tdsDeduction,
            "promoPlatformShare" to breakdown.promoPlatformShare,
            "promoVendorShare" to breakdown.promoVendorShare,
            "platformNetRevenue" to breakdown.platformNetRevenue,
            "partnerBasePay" to pBreakdown.basePay,
            "partnerDistancePay" to pBreakdown.distancePay,
            "partnerBillableKm" to pBreakdown.billableDistanceKm,
            "partnerIncentiveAmount" to pBreakdown.incentivePay,
            "partnerSurgeBonusAmount" to pBreakdown.surgePay,
            "partnerExtrasAmount" to pBreakdown.extrasTotal,
            "partnerCommissionType" to pBreakdown.commissionType,
            "partnerGrossPay" to pBreakdown.grossTotal,
            "partnerWaitingMinutes" to 0,
            "partnerPayoutSnapshot" to pSnap.toMap(),
            "codCollected" to false,
            "deliveryOtp" to deliveryOtp,
            "otpVerified" to false,
            "offeredPartnerAuthUid" to "",
            "offeredPartnerAccountId" to "",
            "offerExpiresAtMillis" to 0L,
            "declinedPartnerUids" to emptyList<String>(),
            "paymentStatus" to "PENDING_PAYMENT",
            "status" to "PAYMENT_PENDING",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }

        db.collection("orders").document(orderId).set(payload).await()

        db.collection("payment_logs").document(logId).set(
            mapOf(
                "orderId" to orderId,
                "customerAuthUid" to uid,
                "customerName" to customerAccount.fullName,
                "vendorId" to vendor.id,
                "vendorName" to vendor.shopName,
                "gateway" to gateway.code,
                "mode" to mode.code,
                "paymentMethod" to subMethod.code,
                "status" to "CREATED",
                "amount" to breakdown.totalAmount,
                "currency" to "INR",
                "gatewayOrderId" to "",
                "gatewayPaymentId" to "",
                "signatureVerified" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        Result.success(orderId to logId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.CREATE, "orders")
        Result.failure(e)
    }

    suspend fun attachGatewaySessionToPendingOrder(
        orderId: String,
        existingPaymentLogId: String?,
        customerAccount: Account,
        vendorId: String,
        vendorName: String,
        amountInr: Double,
        gateway: PaymentGatewayProvider,
        mode: GatewayEnvironmentMode,
        subMethod: GatewayPaymentMethod,
        gatewayOrderId: String,
        createNewLog: Boolean
    ): Result<String> = try {
        val uid = requireUserId()
        db.collection("orders").document(orderId).update(
            mapOf(
                "paymentMethod" to gateway.code,
                "paymentGateway" to gateway.code,
                "paymentSubMethod" to subMethod.code,
                "gatewayMode" to mode.code,
                "gatewayOrderId" to gatewayOrderId,
                "paymentStatus" to "PENDING_PAYMENT",
                "paymentFailureReason" to null,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        val logId = if (!createNewLog && !existingPaymentLogId.isNullOrBlank()) {
            existingPaymentLogId
        } else {
            newId("plog")
        }

        if (createNewLog || existingPaymentLogId.isNullOrBlank()) {
            db.collection("payment_logs").document(logId).set(
                mapOf(
                    "orderId" to orderId,
                    "customerAuthUid" to uid,
                    "customerName" to customerAccount.fullName,
                    "vendorId" to vendorId,
                    "vendorName" to vendorName,
                    "gateway" to gateway.code,
                    "mode" to mode.code,
                    "paymentMethod" to subMethod.code,
                    "status" to "PENDING",
                    "amount" to amountInr,
                    "currency" to "INR",
                    "gatewayOrderId" to gatewayOrderId,
                    "gatewayPaymentId" to "",
                    "signatureVerified" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            db.collection("payment_logs").document(logId).update(
                mapOf(
                    "gateway" to gateway.code,
                    "mode" to mode.code,
                    "paymentMethod" to subMethod.code,
                    "status" to "PENDING",
                    "gatewayOrderId" to gatewayOrderId,
                    "failureReason" to null,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(logId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
        Result.failure(e)
    }

    suspend fun confirmGatewayOrderPayment(
        orderId: String,
        paymentLogId: String,
        customerAccount: Account,
        vendorId: String,
        vendorOwnerAuthUid: String,
        vendorName: String,
        pinCode: String,
        itemCount: Int,
        gateway: PaymentGatewayProvider,
        mode: GatewayEnvironmentMode,
        subMethod: GatewayPaymentMethod,
        gatewayOrderId: String,
        gatewayPaymentId: String,
        totalAmount: Double,
        tipAmount: Double,
        walletDiscountAmount: Double,
        appliedCouponId: String?,
        previousCancellationFeeDue: Double = 0.0
    ): Result<Unit> = try {
        val uid = requireUserId()
        db.collection("orders").document(orderId).update(
            mapOf(
                "status" to "PLACED",
                "paymentStatus" to "PAID",
                "paymentMethod" to gateway.code,
                "paymentGateway" to gateway.code,
                "paymentSubMethod" to subMethod.code,
                "gatewayMode" to mode.code,
                "gatewayOrderId" to gatewayOrderId,
                "gatewayPaymentId" to gatewayPaymentId,
                "upiTransactionRef" to gatewayPaymentId,
                "paymentFailureReason" to null,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (paymentLogId.isNotBlank()) {
            db.collection("payment_logs").document(paymentLogId).update(
                mapOf(
                    "status" to "CAPTURED",
                    "gatewayOrderId" to gatewayOrderId,
                    "gatewayPaymentId" to gatewayPaymentId,
                    "signatureVerified" to true,
                    "failureReason" to null,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        if (walletDiscountAmount > 0.0 && customerAccount.id.isNotBlank()) {
            val nextWallet = (customerAccount.walletBalance - walletDiscountAmount).coerceAtLeast(0.0)
            runCatching {
                db.collection("accounts").document(customerAccount.id).update(
                    mapOf(
                        "walletBalance" to nextWallet,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }

        if (previousCancellationFeeDue > 0.0 && customerAccount.id.isNotBlank()) {
            runCatching {
                db.collection("accounts").document(customerAccount.id).update(
                    mapOf(
                        "pendingCancellationFee" to 0.0,
                        "lastFeeSettledOrderId" to orderId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            recordTransaction(
                userAuthUid = uid,
                accountId = customerAccount.id,
                vendorId = vendorId,
                orderId = orderId,
                type = "CANCELLATION_FEE",
                amount = previousCancellationFeeDue,
                direction = "DEBIT",
                description = "Settled previous stage-based cancellation fee via ${gateway.displayName} (#${orderId.takeLast(6)})"
            )
        }

        recordTransaction(
            userAuthUid = uid,
            accountId = customerAccount.id,
            vendorId = vendorId,
            orderId = orderId,
            type = "ORDER_PAYMENT",
            amount = totalAmount,
            direction = "DEBIT",
            description = "${gateway.displayName} (${subMethod.label}) Order from $vendorName [PayID: $gatewayPaymentId]"
        )
        if (tipAmount > 0.0) {
            recordTransaction(
                userAuthUid = uid,
                accountId = customerAccount.id,
                vendorId = vendorId,
                orderId = orderId,
                type = "TIP",
                amount = tipAmount,
                direction = "DEBIT",
                description = "100% pass-through Rider Tip for order #${orderId.takeLast(6)}"
            )
        }
        sendNotification(
            recipientAuthUid = uid,
            orderId = orderId,
            title = "Payment Confirmed — $vendorName",
            body = "Order #${orderId.takeLast(6)} paid via ${gateway.displayName} (${subMethod.label}).",
            type = "PLACED",
            targetRole = "CUSTOMER",
            orderStatus = "PLACED"
        )
        if (vendorOwnerAuthUid.isNotBlank() && vendorOwnerAuthUid != uid) {
            sendNotification(
                recipientAuthUid = vendorOwnerAuthUid,
                orderId = orderId,
                title = "New Paid Order #${orderId.takeLast(6)} (${FormatUtils.inr(totalAmount)})",
                body = "${customerAccount.fullName} ordered $itemCount item(s) • ${gateway.displayName} PAID • PIN $pinCode.",
                type = "NEW_ORDER",
                targetRole = "VENDOR",
                orderStatus = "PLACED"
            )
        }
        if (!appliedCouponId.isNullOrBlank()) {
            incrementCouponUsage(appliedCouponId)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
        Result.failure(e)
    }

    suspend fun markGatewayPaymentFailedOrCancelled(
        orderId: String,
        paymentLogId: String,
        gateway: PaymentGatewayProvider,
        mode: GatewayEnvironmentMode,
        subMethod: GatewayPaymentMethod,
        reason: String,
        cancelled: Boolean
    ): Result<Unit> = try {
        requireUserId()
        val cleanReason = reason.trim().ifBlank { if (cancelled) "Payment cancelled by customer" else "Payment failed" }.take(280)
        db.collection("orders").document(orderId).update(
            mapOf(
                "paymentGateway" to gateway.code,
                "paymentMethod" to gateway.code,
                "paymentSubMethod" to subMethod.code,
                "gatewayMode" to mode.code,
                "paymentStatus" to "FAILED",
                "paymentFailureReason" to cleanReason,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (paymentLogId.isNotBlank()) {
            db.collection("payment_logs").document(paymentLogId).update(
                mapOf(
                    "status" to if (cancelled) "CANCELLED" else "FAILED",
                    "failureReason" to cleanReason,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
        Result.failure(e)
    }

    suspend fun recordAdminGatewayRefund(
        log: PaymentTransactionLog,
        refundId: String,
        refundAmount: Double,
        reason: String,
        actorName: String = "Platform Admin"
    ): Result<Unit> = try {
        val uid = requireAdminGoogleUid()
        val isFullRefund = refundAmount >= (log.amount - 0.01)
        val nextLogStatus = if (isFullRefund) "REFUNDED" else "PARTIAL_REFUND"
        val cleanReason = reason.trim().ifBlank { "Admin initiated refund" }.take(240)

        db.collection("payment_logs").document(log.id).update(
            mapOf(
                "status" to nextLogStatus,
                "refundId" to refundId.trim().take(120),
                "refundAmount" to refundAmount,
                "refundReason" to cleanReason,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        if (log.orderId.isNotBlank()) {
            val orderUpdates = mutableMapOf<String, Any>(
                "paymentStatus" to nextLogStatus,
                "refundId" to refundId.trim().take(120),
                "refundAmount" to refundAmount,
                "refundStatus" to nextLogStatus,
                "refundReason" to cleanReason,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (isFullRefund) {
                orderUpdates["status"] = "REFUNDED"
            }
            runCatching {
                db.collection("orders").document(log.orderId).update(orderUpdates).await()
            }
        }

        recordTransaction(
            userAuthUid = log.customerAuthUid.ifBlank { uid },
            accountId = log.customerAuthUid.ifBlank { "customer" },
            vendorId = log.vendorId,
            orderId = log.orderId,
            type = "REFUND",
            amount = refundAmount,
            direction = "CREDIT",
            description = "${log.gateway} Refund (${FormatUtils.inr(refundAmount)}) for #${log.orderId.takeLast(6)} [Ref: $refundId]"
        )

        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "GATEWAY_REFUND",
            targetVendorId = log.vendorId.takeIf { it.isNotBlank() },
            targetVendorName = log.vendorName.takeIf { it.isNotBlank() },
            targetEntityId = log.id,
            summary = "Refunded ${FormatUtils.inr(refundAmount)} via ${log.gateway} for Order #${log.orderId.takeLast(6)}",
            details = "Refund ID: $refundId • Reason: $cleanReason"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "payment_logs/${log.id}")
        Result.failure(e)
    }

    // -------------------------------------------------------------------------
    // ORDER-AND-CANCEL ABUSE PROTECTION (Server-Timestamp Tracking & Admin Controls)
    // -------------------------------------------------------------------------

    fun observeCancellationLogsForAccount(accountId: String): Flow<List<CancellationLog>> {
        if (accountId.isBlank()) return flow { emit(emptyList()) }
        return db.collection("accounts")
            .document(accountId)
            .collection("cancellationLogs")
            .orderBy("timestamp", Query.Direction.DESCENDING)
            .limit(25)
            .snapshots()
            .map { snap ->
                snap.documents.mapNotNull { doc ->
                    doc.toObject(CancellationLog::class.java, ServerTimestampBehavior.ESTIMATE)
                }
            }
            .handleStreamErrors("accounts/$accountId/cancellationLogs")
    }

    suspend fun saveCancellationFeePolicy(
        policy: CancellationFeePolicy,
        actorName: String = "Platform Admin"
    ): Result<Unit> = try {
        val uid = requireAdminGoogleUid()
        val payload = mapOf(
            "enabled" to policy.enabled,
            "freeBeforeVendorAccept" to policy.freeBeforeVendorAccept,
            "afterAcceptPercent" to policy.afterAcceptPercent.coerceIn(0.0, 100.0),
            "afterPreparingPercent" to policy.afterPreparingPercent.coerceIn(0.0, 100.0),
            "afterReadyOrPickedUpPercent" to policy.afterReadyOrPickedUpPercent.coerceIn(0.0, 100.0),
            "flatMinimumFee" to policy.flatMinimumFee.coerceIn(0.0, 500.0),
            "maxPenaltyCap" to policy.maxPenaltyCap.coerceIn(0.0, 5000.0),
            "notifyVendorOnSuspiciousCancel" to policy.notifyVendorOnSuspiciousCancel,
            "notifyRiderOnSuspiciousCancel" to policy.notifyRiderOnSuspiciousCancel,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection("app_settings").document("cancellation_policy").set(payload).await()
        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "CANCELLATION_POLICY_UPDATED",
            targetVendorId = "",
            targetVendorName = "",
            targetEntityId = "cancellation_policy",
            summary = "Updated stage-based cancellation fee & partner alert policy",
            details = "enabled=${policy.enabled}, freeBeforeAccept=${policy.freeBeforeVendorAccept}, accept=${policy.afterAcceptPercent}%, prep=${policy.afterPreparingPercent}%, ready=${policy.afterReadyOrPickedUpPercent}%, cap=₹${policy.maxPenaltyCap}"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/cancellation_policy")
        Result.failure(e)
    }

    /**
     * Cancels a customer order, calculates stage-based cancellation penalty, logs an immutable
     * server-timestamped cancellation event in accounts/{accountId}/cancellationLogs, evaluates
     * the 24h (>=3) and 15m rapid (>=2) abuse rules against authoritative Firestore server time,
     * atomically escalates blockedUntil / codDisabled / isFlagged / pendingCancellationFee, and
     * dispatches automatic Vendor & Rider alerts for suspicious or post-acceptance cancellations.
     */
    suspend fun cancelOrderWithAbuseProtection(
        order: Order,
        customerAccount: Account,
        reason: String,
        policy: CancellationFeePolicy = CancellationFeePolicy()
    ): Result<OrderCancellationOutcome> = try {
        val uid = requireUserId()
        val cleanReason = reason.trim().ifBlank { "Cancelled by customer" }.take(300)
        val feeEstimate = CancellationAbuseEngine.calculateCancellationFee(
            rawStatus = order.status,
            orderSubtotal = order.subtotal,
            orderTotal = order.totalAmount,
            policy = policy
        )
        val statusAtCancel = feeEstimate.stageCode
        val predictedSuspicious = customerAccount.isFlagged ||
            (customerAccount.cancellationCount24h + 1) >= 2 ||
            statusAtCancel in listOf("accepted", "preparing", "ready_for_pickup", "out_for_delivery")

        // 1. Mark order CANCELLED with stage cancellation fee & server timestamp
        db.collection("orders").document(order.id).update(
            mapOf(
                "status" to "CANCELLED",
                "cancellationFeeAmount" to feeEstimate.feeAmount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()

        // 2. Append immutable cancellation log using FieldValue.serverTimestamp()
        val logId = newId("clg")
        val logRef = db.collection("accounts")
            .document(customerAccount.id)
            .collection("cancellationLogs")
            .document(logId)

        val logPayload = mutableMapOf<String, Any>(
            "accountId" to customerAccount.id,
            "userAuthUid" to customerAccount.authUid.ifBlank { uid },
            "orderId" to order.id,
            "vendorName" to order.vendorName.take(120),
            "orderTotal" to order.totalAmount.coerceIn(0.0, 1000000.0),
            "orderStatusAtCancel" to statusAtCancel,
            "reason" to cleanReason,
            "cancellationFeeAmount" to feeEstimate.feeAmount,
            "suspiciousAlertSent" to predictedSuspicious,
            "timestamp" to FieldValue.serverTimestamp()
        )
        order.createdAt?.let { logPayload["orderCreatedAt"] = it }
        logRef.set(logPayload).await()

        // 3. Read authoritative server timestamp back from the newly created log
        val resolvedLogSnap = runCatching { logRef.get(Source.SERVER).await() }
            .getOrElse { logRef.get().await() }
        val serverNowTs = resolvedLogSnap.getTimestamp("timestamp", ServerTimestampBehavior.ESTIMATE)
            ?: Timestamp.now()
        val serverNowMs = serverNowTs.toDate().time

        // 4. Read latest account doc + recent cancellationLogs from server
        val accountRef = db.collection("accounts").document(customerAccount.id)
        val latestAccountSnap = runCatching { accountRef.get(Source.SERVER).await() }
            .getOrElse { accountRef.get().await() }
        val latestAccount = latestAccountSnap.toObject(Account::class.java, ServerTimestampBehavior.ESTIMATE)
            ?: customerAccount

        val logsSnap = runCatching {
            accountRef.collection("cancellationLogs")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(25)
                .get(Source.SERVER)
                .await()
        }.getOrElse {
            accountRef.collection("cancellationLogs")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(25)
                .get()
                .await()
        }
        val logs = logsSnap.documents.mapNotNull { doc ->
            doc.toObject(CancellationLog::class.java, ServerTimestampBehavior.ESTIMATE)
        }

        // 5. Evaluate 24h (>=3) and 15m rapid place-and-cancel (>=2) rules
        val decision = CancellationAbuseEngine.evaluate(
            logs = logs,
            serverNowMillis = serverNowMs,
            existingBlockedUntilMillis = latestAccount.blockedUntil?.toDate()?.time,
            existingCodDisabled = latestAccount.codDisabled,
            existingIsFlagged = latestAccount.isFlagged
        )

        // Ensure monotonic count within active 24h window and monotonic pendingCancellationFee
        val lastCancelMs = latestAccount.lastCancellationAt?.toDate()?.time
        val withinPrev24h = lastCancelMs != null && (serverNowMs - lastCancelMs) < CancellationAbuseEngine.WINDOW_24H_MS
        val effectiveCount24h = if (withinPrev24h) {
            maxOf(latestAccount.cancellationCount24h, decision.cancellationCount24h).coerceAtLeast(1)
        } else {
            decision.cancellationCount24h.coerceAtLeast(1)
        }
        val nextPendingFee = kotlin.math.round(
            (latestAccount.pendingCancellationFee.coerceAtLeast(0.0) + feeEstimate.feeAmount) * 100.0
        ) / 100.0

        val accountUpdates = mutableMapOf<String, Any>(
            "cancellationCount24h" to effectiveCount24h,
            "lastCancellationAt" to FieldValue.serverTimestamp(),
            "codDisabled" to decision.newCodDisabled,
            "isFlagged" to decision.newIsFlagged,
            "pendingCancellationFee" to nextPendingFee,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (decision.abuseTriggered && decision.newBlockedUntilMillis != null) {
            accountUpdates["blockedUntil"] = Timestamp(Date(decision.newBlockedUntilMillis))
        }
        accountRef.update(accountUpdates).await()

        val finalDecision = decision.copy(cancellationCount24h = effectiveCount24h)
        val isSuspicious = CancellationAbuseEngine.isSuspiciousCancellation(finalDecision, statusAtCancel)

        if (feeEstimate.feeAmount > 0.0) {
            recordTransaction(
                userAuthUid = uid,
                accountId = customerAccount.id,
                vendorId = order.vendorId,
                orderId = order.id,
                type = "CANCELLATION_FEE",
                amount = feeEstimate.feeAmount,
                direction = "DEBIT",
                description = "Stage-based cancellation fee (${feeEstimate.stageLabel}) for order #${order.id.takeLast(6)} — added to next order"
            )
        }

        // 6. Notify customer (with clear stage fee + cooldown + COD warning if flagged)
        val feeClause = if (feeEstimate.feeAmount > 0.0) {
            " Stage fee ${FormatUtils.inr(feeEstimate.feeAmount)} (${feeEstimate.stageLabel}) added to your next order."
        } else {
            " Free cancellation (₹0 fee)."
        }
        val notifTitle = if (finalDecision.abuseTriggered) {
            "Ordering Paused for 24 Hours"
        } else {
            "Order Cancelled"
        }
        val notifBody = if (finalDecision.abuseTriggered && finalDecision.newBlockedUntilMillis != null) {
            "Order #${order.id.takeLast(6)} cancelled.$feeClause Repeated cancellations detected — new orders paused until ${CancellationAbuseEngine.formatUnlockTime(finalDecision.newBlockedUntilMillis)} & COD disabled."
        } else {
            "Order #${order.id.takeLast(6)} cancelled.$feeClause (${effectiveCount24h}/${CancellationAbuseEngine.MAX_CANCELS_24H} cancellations in 24h)"
        }
        sendNotification(
            recipientAuthUid = order.customerAuthUid,
            orderId = order.id,
            title = notifTitle,
            body = notifBody,
            type = "CANCELLED",
            targetRole = "CUSTOMER",
            orderStatus = "CANCELLED"
        )

        // 7. Automatic Vendor & Rider Alerts on suspicious or post-acceptance cancellations
        var vendorAlerted = false
        var riderAlerted = false
        val shortOrderId = order.id.takeLast(6)
        val blockNote = if (finalDecision.abuseTriggered) " Customer auto-blocked for 24h & COD disabled." else ""
        val feeNote = if (feeEstimate.feeAmount > 0.0) " Penalty ${FormatUtils.inr(feeEstimate.feeAmount)} applied." else ""

        if (order.vendorOwnerAuthUid.isNotBlank() && order.vendorOwnerAuthUid != uid) {
            if (isSuspicious && policy.notifyVendorOnSuspiciousCancel) {
                sendNotification(
                    recipientAuthUid = order.vendorOwnerAuthUid,
                    orderId = order.id,
                    title = "Suspicious Cancel Alert • Stop Prep (#$shortOrderId)",
                    body = "${order.customerName} cancelled at stage '${feeEstimate.stageLabel}' ($effectiveCount24h cancels in 24h). Stop preparation immediately.$feeNote$blockNote",
                    type = "SUSPICIOUS_CANCEL_ALERT",
                    targetRole = "VENDOR",
                    orderStatus = "CANCELLED"
                )
                vendorAlerted = true
            } else {
                sendNotification(
                    recipientAuthUid = order.vendorOwnerAuthUid,
                    orderId = order.id,
                    title = "Order #$shortOrderId Cancelled",
                    body = "${order.customerName} cancelled at stage '${feeEstimate.stageLabel}'. Reason: $cleanReason.$feeNote",
                    type = "ORDER_CANCELLED",
                    targetRole = "VENDOR",
                    orderStatus = "CANCELLED"
                )
            }
        }

        val riderUid = order.partnerAuthUid.ifBlank { order.offeredPartnerAuthUid }
        if (riderUid.isNotBlank() && riderUid != uid) {
            if (isSuspicious && policy.notifyRiderOnSuspiciousCancel) {
                sendNotification(
                    recipientAuthUid = riderUid,
                    orderId = order.id,
                    title = "Suspicious Cancel Alert • Trip Stopped (#$shortOrderId)",
                    body = "Order #$shortOrderId from ${order.vendorName} was flagged & cancelled by ${order.customerName} ($effectiveCount24h cancels in 24h). Do not proceed to pickup/drop.$blockNote",
                    type = "SUSPICIOUS_CANCEL_ALERT",
                    targetRole = "PARTNER",
                    orderStatus = "CANCELLED"
                )
                riderAlerted = true
            } else {
                sendNotification(
                    recipientAuthUid = riderUid,
                    orderId = order.id,
                    title = "Delivery Cancelled (#$shortOrderId)",
                    body = "Order #$shortOrderId from ${order.vendorName} was cancelled by customer. Trip ended.",
                    type = "ORDER_CANCELLED",
                    targetRole = "PARTNER",
                    orderStatus = "CANCELLED"
                )
            }
        }

        Result.success(
            OrderCancellationOutcome(
                orderId = order.id,
                decision = finalDecision,
                feeEstimate = feeEstimate,
                vendorAlerted = vendorAlerted,
                riderAlerted = riderAlerted
            )
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/${order.id}")
        Result.failure(e)
    }

    suspend fun adminResetUserCancellationWarnings(
        account: Account,
        actorName: String = "Platform Admin"
    ): Result<Unit> = try {
        val uid = requireAdminGoogleUid()
        db.collection("accounts").document(account.id).update(
            mapOf(
                "cancellationCount24h" to 0,
                "blockedUntil" to null,
                "isFlagged" to false,
                "blocked" to false,
                "pendingCancellationFee" to 0.0,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "ABUSE_RESET_UNBLOCK",
            targetVendorId = "",
            targetVendorName = "",
            targetEntityId = account.id,
            summary = "Reset cancellation warnings, waived pending fees & unblocked ${account.fullName} (@${account.username})",
            details = "Cleared blockedUntil, isFlagged=false, cancellationCount24h=0, pendingCancellationFee=0"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/${account.id}")
        Result.failure(e)
    }

    suspend fun adminWaiveUserCancellationFee(
        account: Account,
        actorName: String = "Platform Admin"
    ): Result<Unit> = try {
        val uid = requireAdminGoogleUid()
        val prevFee = account.pendingCancellationFee
        db.collection("accounts").document(account.id).update(
            mapOf(
                "pendingCancellationFee" to 0.0,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "ABUSE_WAIVE_CANCELLATION_FEE",
            targetVendorId = "",
            targetVendorName = "",
            targetEntityId = account.id,
            summary = "Waived pending cancellation fee (${FormatUtils.inr(prevFee)}) for ${account.fullName} (@${account.username})",
            details = "Set pendingCancellationFee=0.0"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/${account.id}")
        Result.failure(e)
    }

    suspend fun adminReEnableUserCod(
        account: Account,
        actorName: String = "Platform Admin"
    ): Result<Unit> = try {
        val uid = requireAdminGoogleUid()
        db.collection("accounts").document(account.id).update(
            mapOf(
                "codDisabled" to false,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "ABUSE_REENABLE_COD",
            targetVendorId = "",
            targetVendorName = "",
            targetEntityId = account.id,
            summary = "Re-enabled Cash on Delivery (COD) for ${account.fullName} (@${account.username})",
            details = "Set codDisabled=false"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/${account.id}")
        Result.failure(e)
    }

    suspend fun adminPermanentlySuspendUser(
        account: Account,
        actorName: String = "Platform Admin"
    ): Result<Unit> = try {
        val uid = requireAdminGoogleUid()
        db.collection("accounts").document(account.id).update(
            mapOf(
                "blocked" to true,
                "isFlagged" to true,
                "codDisabled" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "ABUSE_PERMANENT_SUSPEND",
            targetVendorId = "",
            targetVendorName = "",
            targetEntityId = account.id,
            summary = "Permanently suspended ${account.fullName} (@${account.username}) for order-cancel abuse",
            details = "Set blocked=true, isFlagged=true, codDisabled=true"
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "accounts/${account.id}")
        Result.failure(e)
    }

    // =========================================================================
    // TWO-WAY REAL-TIME SYNC & PLAY-COMPLIANT APP RELEASE CONFIGURATION
    // =========================================================================

    fun observeAppReleaseConfig(): Flow<AppReleaseConfig> = callbackFlow {
        FirestoreSyncManager.onListenerAttached("app_settings/app_release")
        val registration = db.collection("app_settings").document("app_release")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.GET, "app_settings/app_release")
                    trySend(AppReleaseConfig())
                    return@addSnapshotListener
                }
                if (snap == null || !snap.exists()) {
                    trySend(AppReleaseConfig())
                } else {
                    val parsed = runCatching {
                        snap.toObject(AppReleaseConfig::class.java)
                    }.getOrNull() ?: AppReleaseConfig()
                    trySend(parsed)
                }
            }
        awaitClose {
            registration.remove()
            FirestoreSyncManager.onListenerDetached("app_settings/app_release")
        }
    }

    suspend fun saveAppReleaseConfig(
        config: AppReleaseConfig,
        actorName: String = "Platform Admin"
    ): Result<Unit> = try {
        val uid = requireAdminGoogleUid()
        val safeMin = config.minSupportedVersionCode.coerceIn(1, 999_999_999)
        val safeLatest = config.latestVersionCode.coerceIn(safeMin, 999_999_999)
        val safeMode = when (config.recommendedUpdateMode.trim().uppercase()) {
            "NONE", "FLEXIBLE", "IMMEDIATE" -> config.recommendedUpdateMode.trim().uppercase()
            else -> "FLEXIBLE"
        }
        val safePkg = config.playStorePackageName.trim()
            .ifBlank { "com.aistudio.emokart.xkqtzm" }
            .take(120)

        val idempotencyKey = FirestoreSyncManager.generateIdempotencyKey(
            scope = "GLOBAL",
            entityType = "APP_RELEASE",
            entityId = "app_release",
            actionToken = "${safeMin}_${safeLatest}_${safeMode}_${config.maintenanceMode}"
        )

        val newRevision = FirestoreSyncManager.executeWithRetryBackoff(
            operationTag = "SAVE_APP_RELEASE",
            direction = "ADMIN_TO_USERS",
            idempotencyKey = idempotencyKey
        ) {
            val docRef = db.collection("app_settings").document("app_release")
            db.runTransaction { tx ->
                val current = tx.get(docRef)
                val nextRev = (current.getLong("catalogRevision") ?: 0L) + 1L
                tx.set(
                    docRef,
                    mapOf(
                        "minSupportedVersionCode" to safeMin,
                        "latestVersionCode" to safeLatest,
                        "recommendedUpdateMode" to safeMode,
                        "maintenanceMode" to config.maintenanceMode,
                        "maintenanceTitle" to config.maintenanceTitle.trim().ifBlank { "Scheduled Maintenance" }.take(100),
                        "maintenanceMessage" to config.maintenanceMessage.trim().ifBlank {
                            "Aaharee is undergoing a brief update to serve you better."
                        }.take(400),
                        "updateTitle" to config.updateTitle.trim().ifBlank { "Update Available on Google Play" }.take(100),
                        "updateMessage" to config.updateMessage.trim().ifBlank {
                            "A newer version of Aaharee is available on Google Play."
                        }.take(400),
                        "playStorePackageName" to safePkg,
                        "playRecoveryPromptEnabled" to config.playRecoveryPromptEnabled,
                        "releaseNotes" to config.releaseNotes.trim().take(500),
                        "catalogRevision" to nextRev,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                nextRev
            }.await()
        }

        publishSyncBroadcastEvent(
            scope = "GLOBAL",
            eventType = "RELEASE_UPDATED",
            entityType = "APP_RELEASE",
            entityId = "app_release",
            actorRole = "ADMIN",
            actionToken = "rev_$newRevision",
            summary = "Release config v$safeLatest (min v$safeMin, mode=$safeMode, maintenance=${config.maintenanceMode}) broadcast to all devices"
        )
        recordAdminAuditLog(
            actorAuthUid = uid,
            actorName = actorName,
            actionType = "APP_RELEASE_CONFIG_UPDATE",
            targetVendorId = null,
            targetVendorName = null,
            targetEntityId = "app_release",
            summary = "Updated Play release policy: min v$safeMin, latest v$safeLatest, mode $safeMode, maintenance=${config.maintenanceMode}",
            details = config.releaseNotes.trim().take(240)
        )
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "app_settings/app_release")
        Result.failure(e)
    }

    /**
     * Subscribes to live GLOBAL Admin -> All Users broadcast events.
     * Absorbs the initial snapshot so historical events NEVER replay on app launch,
     * and emits only post-cutoff newly added events with strict deduplication.
     */
    fun observeGlobalSyncEvents(sinceMillis: Long): Flow<SyncBroadcastEvent> = callbackFlow {
        FirestoreSyncManager.onListenerAttached("sync_events(GLOBAL)")
        var initialHandled = false
        val emittedKeys = mutableSetOf<String>()
        val registration = db.collection("sync_events")
            .whereEqualTo("scope", "GLOBAL")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    FirestoreSyncManager.logSync(
                        tag = "SYNC_EVENTS_ERR",
                        direction = "ADMIN_TO_USERS",
                        status = "ERROR",
                        message = "Global sync listener error (${error.code})"
                    )
                    return@addSnapshotListener
                }
                if (snap == null) return@addSnapshotListener
                if (!initialHandled) {
                    initialHandled = true
                    snap.documents.forEach { d ->
                        val key = d.getString("idempotencyKey").orEmpty().ifBlank { d.id }
                        emittedKeys.add(key)
                    }
                    return@addSnapshotListener
                }
                snap.documentChanges
                    .filter { it.type == DocumentChange.Type.ADDED }
                    .forEach { change ->
                        val evt = runCatching {
                            change.document.toObject(SyncBroadcastEvent::class.java, ServerTimestampBehavior.ESTIMATE)
                        }.getOrNull() ?: return@forEach
                        val dedupKey = evt.idempotencyKey.ifBlank { evt.id }
                        val createdMs = evt.createdAt?.toDate()?.time ?: 0L
                        if (createdMs > sinceMillis && emittedKeys.add(dedupKey)) {
                            FirestoreSyncManager.recordBroadcastReceived(evt.summary, dedupKey)
                            trySend(evt)
                        }
                    }
            }
        awaitClose {
            registration.remove()
            FirestoreSyncManager.onListenerDetached("sync_events(GLOBAL)")
        }
    }

    /**
     * Publicly readable stream of recent GLOBAL sync broadcasts for Play Review Live Read Sync.
     */
    fun observeGlobalSyncEventHistory(): Flow<List<SyncBroadcastEvent>> = callbackFlow {
        val registration = db.collection("sync_events")
            .whereEqualTo("scope", "GLOBAL")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.toObjects(SyncBroadcastEvent::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    ?.take(30)
                    ?: emptyList()
                trySend(list)
            }
        awaitClose { registration.remove() }
    }

    /**
     * Real-time Admin stream of recent two-way sync events (Admin -> Users and Users -> Admin).
     */
    fun observeAdminSyncEvents(): Flow<List<SyncBroadcastEvent>> = callbackFlow {
        FirestoreSyncManager.onListenerAttached("sync_events(ADMIN)")
        val registration = db.collection("sync_events")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, "sync_events")
                    return@addSnapshotListener
                }
                val list = snap?.toObjects(SyncBroadcastEvent::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                    ?.take(40)
                    ?: emptyList()
                trySend(list)
            }
        awaitClose {
            registration.remove()
            FirestoreSyncManager.onListenerDetached("sync_events(ADMIN)")
        }
    }

    /**
     * Writes an idempotent, PII-free sync event with a server timestamp.
     * Deterministic document ID prevents duplicate broadcasts on retry or offline queue flush.
     */
    suspend fun publishSyncBroadcastEvent(
        scope: String,
        eventType: String,
        entityType: String,
        entityId: String,
        actorRole: String,
        actionToken: String,
        summary: String
    ) {
        val actorUid = activeSessionUid.ifBlank { auth.currentUser?.uid.orEmpty() }
        if (actorUid.isBlank()) return
        val safeScope = if (scope.equals("GLOBAL", ignoreCase = true)) "GLOBAL" else "USER_TO_ADMIN"
        val idempotencyKey = FirestoreSyncManager.generateIdempotencyKey(
            scope = safeScope,
            entityType = entityType,
            entityId = entityId,
            actionToken = actionToken
        )
        runCatching {
            db.collection("sync_events").document(idempotencyKey).set(
                mapOf(
                    "scope" to safeScope,
                    "eventType" to eventType.trim().uppercase().take(48),
                    "entityType" to entityType.trim().uppercase().take(48),
                    "entityId" to entityId.trim().take(128),
                    "actorAuthUid" to actorUid.take(128),
                    "actorRole" to actorRole.trim().uppercase().take(24),
                    "idempotencyKey" to idempotencyKey,
                    "summary" to summary.trim().take(200),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }.onFailure { err ->
            FirestoreSyncManager.logSync(
                tag = "SYNC_EVENT_SKIP",
                direction = if (safeScope == "GLOBAL") "ADMIN_TO_USERS" else "USERS_TO_ADMIN",
                status = "QUEUED_OFFLINE",
                message = "Sync event deferred (${err.javaClass.simpleName})",
                idempotencyKey = idempotencyKey
            )
        }
    }

    // --- GOOGLE PLAY CONSOLE REVIEWER LIVE CLOUD ADMIN ACCESS ---

    fun observeAuthorizedReviewAdmins(): Flow<List<AuthorizedReviewAdmin>> = callbackFlow {
        FirestoreSyncManager.onListenerAttached("authorized_review_admins")
        val registration = db.collection("authorized_review_admins")
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    // Non-primary admins cannot list this collection; emit empty cleanly
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snap?.toObjects(AuthorizedReviewAdmin::class.java, ServerTimestampBehavior.ESTIMATE)
                    ?.sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
                    ?: emptyList()
                trySend(list)
            }
        awaitClose {
            registration.remove()
            FirestoreSyncManager.onListenerDetached("authorized_review_admins")
        }
    }

    suspend fun addAuthorizedReviewAdmin(email: String, label: String): Result<Unit> = try {
        requireAdminGoogleUid()
        val cleanEmail = email.trim().lowercase()
        if (!Regex("^[a-z0-9._%+-]+@[a-z0-9.-]+\\.[a-z]{2,}$").matches(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Enter a valid Google reviewer email address."))
        }
        val cleanLabel = label.trim().ifBlank { "Google Play Console Reviewer" }.take(120)
        val addedBy = auth.currentUser?.email?.trim()?.lowercase()?.ifBlank { "admin@emokart.in" } ?: "admin@emokart.in"
        val idemKey = FirestoreSyncManager.generateIdempotencyKey("ADMIN", "REVIEW_ADMIN", cleanEmail, "ADD")
        FirestoreSyncManager.executeWithRetryBackoff(
            operationTag = "ADD_PLAY_REVIEW_ADMIN",
            direction = "ADMIN_TO_USERS",
            idempotencyKey = idemKey
        ) {
            db.collection("authorized_review_admins").document(cleanEmail).set(
                mapOf(
                    "email" to cleanEmail,
                    "label" to cleanLabel,
                    "addedByEmail" to addedBy,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "authorized_review_admins")
        Result.failure(IllegalStateException("Only Primary Admins can authorize Play Review Google accounts."))
    }

    suspend fun removeAuthorizedReviewAdmin(emailKey: String): Result<Unit> = try {
        requireAdminGoogleUid()
        val cleanEmail = emailKey.trim().lowercase()
        val idemKey = FirestoreSyncManager.generateIdempotencyKey("ADMIN", "REVIEW_ADMIN", cleanEmail, "REMOVE")
        FirestoreSyncManager.executeWithRetryBackoff(
            operationTag = "REMOVE_PLAY_REVIEW_ADMIN",
            direction = "ADMIN_TO_USERS",
            idempotencyKey = idemKey
        ) {
            db.collection("authorized_review_admins").document(cleanEmail).delete().await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "authorized_review_admins/$emailKey")
        Result.failure(IllegalStateException("Failed to revoke Play Review Admin access."))
    }
}
