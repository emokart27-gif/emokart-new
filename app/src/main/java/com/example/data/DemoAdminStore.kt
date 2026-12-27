package com.example.data

import com.example.model.Account
import com.example.model.AdminAuditLog
import com.example.model.AppBanner
import com.example.model.AppNotification
import com.example.model.AppReleaseConfig
import com.example.model.BannerDisplaySettings
import com.example.model.BannerScrollMode
import com.example.model.Fast2SmsAuthMode
import com.example.model.WhatsAppAuthConfig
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
import com.example.model.DeliverySettings
import com.example.model.LedgerTransaction
import com.example.model.LegalSettings
import com.example.model.MapsConfigSettings
import com.example.model.Order
import com.example.model.OrderChatChannel
import com.example.model.PartnerPayoutSettings
import com.example.model.PartnerPayoutSnapshot
import com.example.model.Product
import com.example.model.ReferEarnSettings
import com.example.model.ReferralRecord
import com.example.model.SupportTicket
import com.example.model.SyncBroadcastEvent
import com.example.model.GooglePayConfigSettings
import com.example.model.UpiConfigSettings
import com.example.model.Vendor
import com.example.model.VendorCommissionConfig
import com.example.model.WithdrawalRequest
import com.example.payment.GatewayEnvironmentMode
import com.example.payment.GatewayPaymentMethod
import com.example.payment.PaymentGatewayProvider
import com.example.payment.PaymentGatewayPublicConfig
import com.example.payment.PaymentGatewaySecretVault
import com.example.payment.PaymentTransactionLog
import com.google.firebase.Timestamp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import java.util.Date
import java.util.UUID

/**
 * Sandboxed in-memory review dataset and mutation engine for the
 * Developer & Google Play Review Admin session.
 *
 * Keeps production Firestore security rules strictly locked to verified Google Admin accounts
 * while allowing full interactive exploration of every Admin Console tab without Google Sign-In.
 */
class DemoAdminStore {
    companion object {
        val shared: DemoAdminStore = DemoAdminStore()

        const val SCOPE_VENDORS = "vendors"
        const val SCOPE_PRODUCTS = "products"
        const val SCOPE_CATEGORIES = "categories"
        const val SCOPE_SUBCATEGORIES = "subcategories"
        const val SCOPE_BANNERS = "banners"
        const val SCOPE_COUPONS = "coupons"
        const val SCOPE_ORDERS = "orders"
        const val SCOPE_DELIVERY_SETTINGS = "delivery_settings"
        const val SCOPE_LEGAL = "legal"
        const val SCOPE_REFER_EARN = "refer_earn"
        const val SCOPE_MAPS_CONFIG = "maps_config"
        const val SCOPE_WHATSAPP_AUTH = "whatsapp_auth_config"
        const val SCOPE_CANCELLATION_POLICY = "cancellation_policy"
        const val SCOPE_APP_RELEASE = "app_release"
        const val SCOPE_GOOGLE_PAY = "google_pay_config"
        const val SCOPE_PAYMENT_GATEWAYS = "payment_gateways_public"
        const val SCOPE_COMMISSION_ENGINE = "commission_engine"
        const val SCOPE_PARTNER_PAYOUT = "partner_payout_config"
        const val SCOPE_VENDOR_COMMISSION = "vendor_commission_config"
        const val SCOPE_CUSTOMER_FILTERS = "customer_filters"
        const val SCOPE_ACCOUNTS = "accounts"
        const val SCOPE_WITHDRAWALS = "withdrawals"
        const val SCOPE_TRANSACTIONS = "transactions"
        const val SCOPE_SUPPORT_TICKETS = "support_tickets"
        const val SCOPE_NOTIFICATIONS = "notifications"
        const val SCOPE_CHAT = "chat"
    }

    private val nowMs = System.currentTimeMillis()
    private fun tsAgo(minutesAgo: Long): Timestamp = Timestamp(Date(nowMs - minutesAgo * 60_000L))
    private fun nextId(prefix: String): String = "${prefix}_demo_${UUID.randomUUID().toString().take(8)}"

    /**
     * Tracks which scopes have been modified during a Play Console Review Admin session
     * so those updates immediately reflect live across Customer, Vendor, Partner, and Admin screens
     * on the device (even after logging out of Admin to test the app).
     */
    val editedScopes = MutableStateFlow<Set<String>>(emptySet())

    fun markScopeEdited(scope: String) {
        editedScopes.update { it + scope }
    }

    fun isScopeEdited(scope: String): Boolean = scope in editedScopes.value

    fun clearEditedScopes() {
        editedScopes.value = emptySet()
    }

    val accounts = MutableStateFlow(seedAccounts())
    val vendors = MutableStateFlow(seedVendors())
    val products = MutableStateFlow(seedProducts())
    val orders = MutableStateFlow(seedOrders())
    val withdrawals = MutableStateFlow(seedWithdrawals())
    val transactions = MutableStateFlow(seedTransactions())
    val supportTickets = MutableStateFlow(seedSupportTickets())
    val referrals = MutableStateFlow(seedReferrals())
    val categories = MutableStateFlow(seedCategories())
    val subCategories = MutableStateFlow(seedSubCategories())
    val banners = MutableStateFlow(seedBanners())
    val bannerDisplaySettings = MutableStateFlow(BannerDisplaySettings())
    val coupons = MutableStateFlow(seedCoupons())
    val commissionAuditLogs = MutableStateFlow(seedCommissionAuditLogs())
    val adminAuditLogs = MutableStateFlow(seedAdminAuditLogs())
    val notifications = MutableStateFlow(seedNotifications())
    val chatMessagesByOrder = MutableStateFlow(seedChatMessages())

    val legalSettings = MutableStateFlow(LegalSettings())
    val referEarnSettings = MutableStateFlow(ReferEarnSettings())
    val mapsConfigSettings = MutableStateFlow(MapsConfigSettings(googleMapsApiKey = "", defaultCommissionPercent = 12.0))
    val whatsAppAuthConfig = MutableStateFlow(WhatsAppAuthConfig())
    val deliverySettings = MutableStateFlow(DeliverySettings())
    val googlePayConfigSettings = MutableStateFlow(GooglePayConfigSettings())
    val commissionEngineSettings = MutableStateFlow(CommissionEngineSettings())
    val partnerPayoutSettings = MutableStateFlow(PartnerPayoutSettings())
    val vendorCommissionConfig = MutableStateFlow(VendorCommissionConfig())
    val customerFilterConfig = MutableStateFlow(CustomerFilterConfig())
    val paymentGatewayPublicConfig = MutableStateFlow(seedPaymentGatewayPublicConfig())
    val paymentGatewaySecretVault = MutableStateFlow(seedPaymentGatewaySecretVault())
    val paymentVaultSecretMask = MutableStateFlow("")
    val paymentLogs = MutableStateFlow(seedPaymentLogs())
    val cancellationLogsByAccount = MutableStateFlow(seedCancellationLogs())
    val cancellationFeePolicy = MutableStateFlow(CancellationFeePolicy())
    val appReleaseConfig = MutableStateFlow(AppReleaseConfig())
    val syncEvents = MutableStateFlow<List<SyncBroadcastEvent>>(emptyList())

    fun saveDeliverySettings(settings: DeliverySettings) {
        deliverySettings.value = settings
        markScopeEdited(SCOPE_DELIVERY_SETTINGS)
    }

    fun saveLegalSettings(settings: LegalSettings) {
        legalSettings.value = settings
        markScopeEdited(SCOPE_LEGAL)
    }

    fun saveReferEarnSettings(settings: ReferEarnSettings) {
        referEarnSettings.value = settings
        markScopeEdited(SCOPE_REFER_EARN)
    }

    fun saveMapsConfigSettings(settings: MapsConfigSettings) {
        mapsConfigSettings.value = settings
        markScopeEdited(SCOPE_MAPS_CONFIG)
    }

    fun saveCustomerFilterConfig(config: CustomerFilterConfig) {
        customerFilterConfig.value = config
        markScopeEdited(SCOPE_CUSTOMER_FILTERS)
    }

    fun saveGooglePayConfigSettings(settings: GooglePayConfigSettings) {
        googlePayConfigSettings.value = settings
        markScopeEdited(SCOPE_GOOGLE_PAY)
    }

    fun saveCommissionEngineSettings(settings: CommissionEngineSettings) {
        commissionEngineSettings.value = settings
        markScopeEdited(SCOPE_COMMISSION_ENGINE)
    }

    fun savePartnerPayoutSettings(settings: PartnerPayoutSettings) {
        partnerPayoutSettings.value = settings
        markScopeEdited(SCOPE_PARTNER_PAYOUT)
    }

    fun updateOrderStatus(orderId: String, newStatus: String) {
        orders.update { list ->
            list.map { if (it.id == orderId) it.copy(status = newStatus, updatedAt = Timestamp.now()) else it }
        }
        markScopeEdited(SCOPE_ORDERS)
    }

    fun saveAppReleaseConfig(config: AppReleaseConfig) {
        val bumped = config.copy(
            catalogRevision = (appReleaseConfig.value.catalogRevision + 1L).coerceAtLeast(1L),
            updatedAt = Timestamp.now()
        )
        appReleaseConfig.value = bumped
        markScopeEdited(SCOPE_APP_RELEASE)
        syncEvents.update { existing ->
            (listOf(
                SyncBroadcastEvent(
                    id = nextId("sync"),
                    scope = "GLOBAL",
                    eventType = "RELEASE_UPDATED",
                    entityType = "APP_RELEASE",
                    entityId = "app_release",
                    actorAuthUid = "demo_admin",
                    actorRole = "ADMIN",
                    idempotencyKey = "demo_release_${bumped.catalogRevision}",
                    summary = "App release config updated (min v${bumped.minSupportedVersionCode}, latest v${bumped.latestVersionCode}, maintenance=${bumped.maintenanceMode})",
                    createdAt = Timestamp.now()
                )
            ) + existing).take(40)
        }
    }

    fun resetToSampleData() {
        clearEditedScopes()
        accounts.value = seedAccounts()
        vendors.value = seedVendors()
        products.value = seedProducts()
        orders.value = seedOrders()
        withdrawals.value = seedWithdrawals()
        transactions.value = seedTransactions()
        supportTickets.value = seedSupportTickets()
        referrals.value = seedReferrals()
        categories.value = seedCategories()
        subCategories.value = seedSubCategories()
        banners.value = seedBanners()
        bannerDisplaySettings.value = BannerDisplaySettings()
        whatsAppAuthConfig.value = WhatsAppAuthConfig()
        coupons.value = seedCoupons()
        commissionAuditLogs.value = seedCommissionAuditLogs()
        adminAuditLogs.value = seedAdminAuditLogs()
        notifications.value = seedNotifications()
        chatMessagesByOrder.value = seedChatMessages()
        paymentGatewayPublicConfig.value = seedPaymentGatewayPublicConfig()
        paymentGatewaySecretVault.value = seedPaymentGatewaySecretVault()
        paymentVaultSecretMask.value = ""
        paymentLogs.value = seedPaymentLogs()
        cancellationLogsByAccount.value = seedCancellationLogs()
        cancellationFeePolicy.value = CancellationFeePolicy()
    }

    private fun logAdminAction(
        actionType: String,
        summary: String,
        vendor: Vendor? = null,
        entityId: String? = null,
        details: String? = null
    ) {
        val entry = AdminAuditLog(
            id = nextId("alog"),
            actorAuthUid = "demo_admin_play_review",
            actorName = "Aaharee Admin",
            actionType = actionType,
            targetVendorId = vendor?.id,
            targetVendorName = vendor?.shopName,
            targetEntityId = entityId,
            summary = summary,
            details = details,
            createdAt = Timestamp.now()
        )
        adminAuditLogs.update { listOf(entry) + it }
    }

    fun updateAccount(accountId: String, approved: Boolean, blocked: Boolean, walletDelta: Double) {
        accounts.update { list ->
            list.map { acc ->
                if (acc.id == accountId) {
                    acc.copy(
                        approved = approved,
                        blocked = blocked,
                        walletBalance = (acc.walletBalance + walletDelta).coerceAtLeast(0.0),
                        updatedAt = Timestamp.now()
                    )
                } else acc
            }
        }
        markScopeEdited(SCOPE_ACCOUNTS)
        logAdminAction("ACCOUNT_UPDATED", "Updated user account $accountId (approved=$approved, blocked=$blocked)", entityId = accountId)
    }

    fun addUserVendorPartner(
        role: String,
        username: String,
        fullName: String,
        phone: String,
        pinCode: String,
        shopName: String?,
        shopCategories: List<String>,
        vendorDietaryType: String,
        vehicleType: String?,
        vehicleNumber: String?
    ) {
        val accId = nextId("acc")
        val uid = "demo_uid_${UUID.randomUUID().toString().take(8)}"
        val normRole = role.trim().uppercase()
        val acc = Account(
            id = accId,
            authUid = uid,
            username = username.trim(),
            fullName = fullName.trim(),
            phone = phone.trim(),
            whatsappNumber = phone.trim(),
            role = normRole,
            pinCode = pinCode.trim().ifBlank { "400001" },
            address = "PIN ${pinCode.trim().ifBlank { "400001" }}",
            approved = true,
            blocked = false,
            acceptedLegal = true,
            walletBalance = 0.0,
            referralCode = "EMO${accId.takeLast(4).uppercase()}",
            vehicleType = vehicleType?.takeIf { normRole == "PARTNER" },
            vehicleNumber = vehicleNumber?.takeIf { normRole == "PARTNER" },
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        accounts.update { listOf(acc) + it }
        if (normRole == "VENDOR") {
            val cats = shopCategories.ifEmpty { listOf("FOOD") }
            val v = Vendor(
                id = nextId("ven"),
                ownerAuthUid = uid,
                accountId = accId,
                shopName = shopName?.trim().orEmpty().ifBlank { "${fullName.trim()} Store" },
                category = cats.first(),
                categories = cats,
                dietaryType = vendorDietaryType.ifBlank { "BOTH" },
                pinCode = acc.pinCode,
                servicePinCodes = listOf(acc.pinCode),
                locality = acc.address ?: "Mumbai",
                approved = true,
                active = true,
                blocked = false,
                vendorStatus = "ACTIVE",
                commissionRate = vendorCommissionConfig.value.defaultCommissionPercent,
                createdAt = Timestamp.now(),
                updatedAt = Timestamp.now()
            )
            vendors.update { listOf(v) + it }
        }
        markScopeEdited(SCOPE_ACCOUNTS)
        if (normRole == "VENDOR") {
            markScopeEdited(SCOPE_VENDORS)
        }
        logAdminAction("ACCOUNT_CREATED", "Created $normRole account: ${acc.fullName}", entityId = accId)
    }

    fun updateVendor(vendorId: String, transform: (Vendor) -> Vendor, logType: String, logSummary: String) {
        var target: Vendor? = null
        vendors.update { list ->
            list.map { v ->
                if (v.id == vendorId) {
                    val updated = transform(v).copy(updatedAt = Timestamp.now())
                    target = updated
                    updated
                } else v
            }
        }
        val syncedPins = target?.effectiveServicePinCodes().orEmpty()
        if (syncedPins.isNotEmpty()) {
            var changedAnyProduct = false
            products.update { prodList ->
                prodList.map { p ->
                    if (p.vendorId == vendorId && p.pinCodes != syncedPins) {
                        changedAnyProduct = true
                        p.copy(pinCodes = syncedPins, updatedAt = Timestamp.now())
                    } else p
                }
            }
            if (changedAnyProduct) {
                markScopeEdited(SCOPE_PRODUCTS)
            }
        }
        markScopeEdited(SCOPE_VENDORS)
        logAdminAction(logType, logSummary, vendor = target, entityId = vendorId)
    }

    fun saveCoupon(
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
    ) {
        val cleanCode = code.trim().uppercase().replace(" ", "")
        val id = existingId?.takeIf { it.isNotBlank() } ?: nextId("cpn")
        val existing = coupons.value.firstOrNull { it.id == id }
        val updated = CouponOffer(
            id = id,
            code = cleanCode,
            title = title.trim(),
            description = description?.trim()?.takeIf { it.isNotBlank() },
            badgeText = badgeText?.trim()?.takeIf { it.isNotBlank() },
            discountType = discountType.trim().uppercase(),
            discountValue = discountValue,
            maxDiscountAmount = maxDiscountAmount,
            minOrderAmount = minOrderAmount,
            targetLocationType = locationScope.trim().uppercase(),
            targetPinCodes = targetPinCodes,
            targetLocationNames = targetCityAreas,
            categoryCode = applicableCategoryCode?.takeIf { it.isNotBlank() && it != "ALL" },
            usageLimit = usageLimit.coerceAtLeast(0),
            usedCount = existing?.usedCount ?: 0,
            validUntilMillis = expiresAtMillis.takeIf { it > 0L },
            active = active,
            createdAt = existing?.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        coupons.update { list ->
            if (existing != null) list.map { if (it.id == id) updated else it }
            else listOf(updated) + list
        }
        markScopeEdited(SCOPE_COUPONS)
        logAdminAction("COUPON_SAVED", "Saved coupon $cleanCode (${updated.shortBenefitLabel()})", entityId = id)
    }

    fun toggleCoupon(couponId: String, active: Boolean) {
        coupons.update { list -> list.map { if (it.id == couponId) it.copy(active = active, updatedAt = Timestamp.now()) else it } }
        markScopeEdited(SCOPE_COUPONS)
    }

    fun deleteCoupon(couponId: String) {
        coupons.update { list -> list.filterNot { it.id == couponId } }
        markScopeEdited(SCOPE_COUPONS)
    }

    fun addProduct(
        vendor: Vendor,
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
        val prod = Product(
            id = nextId("prd"),
            vendorId = vendor.id,
            vendorName = vendor.shopName,
            ownerAuthUid = vendor.ownerAuthUid,
            name = name.trim(),
            category = category.trim().uppercase(),
            subCategory = subCategory?.trim()?.takeIf { it.isNotBlank() },
            foodType = foodType,
            description = description?.trim()?.takeIf { it.isNotBlank() },
            price = price,
            mrpPrice = mrpPrice,
            discountPercent = discountPercent,
            stockQty = stockQty,
            unit = unit.ifBlank { "1 pack" },
            imageData = imageData,
            approved = approved,
            available = available,
            pinCodes = vendor.servicePinCodes.ifEmpty { listOf(vendor.pinCode) },
            createdAt = Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        products.update { listOf(prod) + it }
        markScopeEdited(SCOPE_PRODUCTS)
    }

    fun updateProduct(productId: String, transform: (Product) -> Product) {
        products.update { list -> list.map { if (it.id == productId) transform(it).copy(updatedAt = Timestamp.now()) else it } }
        markScopeEdited(SCOPE_PRODUCTS)
    }

    fun deleteProduct(productId: String) {
        products.update { list -> list.filterNot { it.id == productId } }
        markScopeEdited(SCOPE_PRODUCTS)
    }

    fun saveCategory(
        existingId: String?,
        name: String,
        description: String?,
        iconName: String,
        imageUrl: String?,
        imageData: String?,
        active: Boolean,
        sortOrder: Int
    ) {
        val id = existingId?.takeIf { it.isNotBlank() } ?: nextId("cat")
        val existing = categories.value.firstOrNull { it.id == id }
        val code = existing?.code ?: CatalogValidationUtils.toCategoryCode(name)
        val item = CatalogCategory(
            id = id,
            code = code,
            name = name.trim(),
            slug = CatalogValidationUtils.toSlug(name),
            description = description?.trim()?.takeIf { it.isNotBlank() },
            iconName = iconName,
            imageUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() },
            imageData = imageData,
            active = active,
            sortOrder = sortOrder,
            createdAt = existing?.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        categories.update { list ->
            val next = if (existing != null) list.map { if (it.id == id) item else it } else list + item
            next.sortedBy { it.sortOrder }
        }
        markScopeEdited(SCOPE_CATEGORIES)
    }

    fun toggleCategoryActive(category: CatalogCategory, active: Boolean, cascadeToChildren: Boolean) {
        categories.update { list -> list.map { if (it.id == category.id) it.copy(active = active) else it } }
        markScopeEdited(SCOPE_CATEGORIES)
        if (cascadeToChildren) {
            subCategories.update { list ->
                list.map { if (it.categoryCode.equals(category.code, ignoreCase = true)) it.copy(active = active) else it }
            }
            markScopeEdited(SCOPE_SUBCATEGORIES)
        }
    }

    fun deleteCategory(categoryId: String, categoryCode: String?, deleteChildren: Boolean) {
        categories.update { list -> list.filterNot { it.id == categoryId } }
        markScopeEdited(SCOPE_CATEGORIES)
        if (deleteChildren && !categoryCode.isNullOrBlank()) {
            subCategories.update { list -> list.filterNot { it.categoryCode.equals(categoryCode, ignoreCase = true) } }
            markScopeEdited(SCOPE_SUBCATEGORIES)
        }
    }

    fun saveSubCategory(
        existingId: String?,
        categoryId: String,
        categoryCode: String,
        categoryName: String,
        name: String,
        description: String?,
        iconName: String,
        imageUrl: String?,
        imageData: String?,
        active: Boolean,
        sortOrder: Int
    ) {
        val id = existingId?.takeIf { it.isNotBlank() } ?: nextId("sub")
        val existing = subCategories.value.firstOrNull { it.id == id }
        val item = CatalogSubCategory(
            id = id,
            categoryId = categoryId,
            categoryCode = categoryCode,
            categoryName = categoryName,
            name = name.trim(),
            slug = CatalogValidationUtils.toSlug(name),
            description = description?.trim()?.takeIf { it.isNotBlank() },
            iconName = iconName,
            imageUrl = imageUrl?.trim()?.takeIf { it.isNotBlank() },
            imageData = imageData,
            active = active,
            sortOrder = sortOrder,
            createdAt = existing?.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        subCategories.update { list ->
            val next = if (existing != null) list.map { if (it.id == id) item else it } else list + item
            next.sortedBy { it.sortOrder }
        }
        markScopeEdited(SCOPE_SUBCATEGORIES)
    }

    fun deleteSubCategory(subId: String) {
        subCategories.update { list -> list.filterNot { it.id == subId } }
        markScopeEdited(SCOPE_SUBCATEGORIES)
    }

    fun saveBanner(
        existingId: String?,
        title: String,
        subtitle: String?,
        badgeText: String?,
        targetCategoryCode: String?,
        imageData: String?,
        active: Boolean,
        sortOrder: Int
    ) {
        val id = existingId?.takeIf { it.isNotBlank() } ?: nextId("ban")
        val existing = banners.value.firstOrNull { it.id == id }
        val item = AppBanner(
            id = id,
            title = title.trim(),
            subtitle = subtitle?.trim()?.takeIf { it.isNotBlank() },
            badgeText = badgeText?.trim()?.takeIf { it.isNotBlank() },
            targetCategoryCode = targetCategoryCode?.takeIf { it.isNotBlank() },
            imageData = imageData,
            active = active,
            sortOrder = sortOrder.coerceIn(1, 10),
            createdAt = existing?.createdAt ?: Timestamp.now(),
            updatedAt = Timestamp.now()
        )
        banners.update { list ->
            val next = if (existing != null) list.map { if (it.id == id) item else it } else list + item
            next.sortedBy { it.sortOrder }
        }
        markScopeEdited(SCOPE_BANNERS)
    }

    fun deleteBanner(bannerId: String) {
        banners.update { list -> list.filterNot { it.id == bannerId } }
        markScopeEdited(SCOPE_BANNERS)
    }

    fun saveBannerDisplaySettings(settings: BannerDisplaySettings) {
        bannerDisplaySettings.value = settings.copy(
            scrollMode = BannerScrollMode.fromCode(settings.scrollMode).code,
            intervalSeconds = settings.intervalSeconds.coerceIn(2, 15),
            updatedAt = Timestamp.now()
        )
        markScopeEdited(SCOPE_BANNERS)
    }

    fun saveWhatsAppAuthConfig(config: WhatsAppAuthConfig) {
        whatsAppAuthConfig.value = config.copy(
            apiMode = Fast2SmsAuthMode.fromCode(config.apiMode).code,
            otpTemplateId = config.otpTemplateId.trim().take(120),
            smartOtpVariablesValues = config.smartOtpVariablesValues.trim().take(200),
            whatsappMessageId = config.whatsappMessageId.trim().take(120),
            whatsappPhoneNumberId = config.whatsappPhoneNumberId.trim().take(120),
            metaTemplateName = config.metaTemplateName.trim().take(120),
            metaLanguageCode = config.metaLanguageCode.trim().ifBlank { "en_US" }.take(20),
            metaApiVersion = config.metaApiVersion.trim().ifBlank { "v24.0" }.take(12),
            otpLength = config.otpLength.coerceIn(4, 8),
            otpExpiryMinutes = config.otpExpiryMinutes.coerceIn(1, 15),
            resendCooldownSeconds = config.resendCooldownSeconds.coerceIn(15, 120),
            backendProxyBaseUrl = config.backendProxyBaseUrl.trim().take(300),
            updatedAt = Timestamp.now()
        )
        markScopeEdited(SCOPE_WHATSAPP_AUTH)
    }

    fun updateWithdrawal(withdrawalId: String, status: String, note: String, payoutReference: String?, batchId: String?) {
        withdrawals.update { list ->
            list.map { w ->
                if (w.id == withdrawalId) {
                    w.copy(
                        status = status,
                        adminNote = note.takeIf { it.isNotBlank() } ?: w.adminNote,
                        payoutReference = payoutReference?.takeIf { it.isNotBlank() } ?: w.payoutReference,
                        batchId = batchId?.takeIf { it.isNotBlank() } ?: w.batchId,
                        updatedAt = Timestamp.now()
                    )
                } else w
            }
        }
        markScopeEdited(SCOPE_WITHDRAWALS)
    }

    fun saveVendorCommissionConfig(config: VendorCommissionConfig, note: String) {
        val prev = vendorCommissionConfig.value
        vendorCommissionConfig.value = config
        markScopeEdited(SCOPE_VENDOR_COMMISSION)
        if (config.applyMode == "ALL_EXISTING") {
            markScopeEdited(SCOPE_VENDORS)
            vendors.update { list ->
                list.map { v ->
                    if (v.useGlobalCommission) {
                        v.copy(
                            commissionRate = config.defaultCommissionPercent,
                            commissionModel = config.commissionModel,
                            flatCommissionFee = config.defaultFlatFeePerOrder,
                            calculationBase = config.calculationBase,
                            payoutCycle = config.payoutCycle,
                            minPayoutThreshold = config.minPayoutThreshold
                        )
                    } else v
                }
            }
        }
        commissionAuditLogs.update {
            listOf(
                CommissionAuditLog(
                    id = nextId("cal"),
                    actorAuthUid = "demo_admin_play_review",
                    actorName = "Demo Admin",
                    scope = "GLOBAL",
                    previousSummary = "${prev.commissionModel} ${prev.defaultCommissionPercent}%",
                    newSummary = "${config.commissionModel} ${config.defaultCommissionPercent}% / ₹${config.defaultFlatFeePerOrder}",
                    note = note.ifBlank { "Updated global commission rules in Demo Mode" },
                    createdAt = Timestamp.now()
                )
            ) + it
        }
    }

    fun saveVendorCommissionOverride(
        vendor: Vendor,
        model: String,
        commissionPercent: Double,
        flatFeePerOrder: Double,
        calculationBase: String,
        payoutCycle: String,
        minPayoutThreshold: Double,
        effectiveFromMillis: Long?,
        effectiveToMillis: Long?,
        note: String
    ) {
        updateVendor(
            vendorId = vendor.id,
            transform = {
                it.copy(
                    useGlobalCommission = false,
                    commissionModel = model,
                    commissionRate = commissionPercent,
                    flatCommissionFee = flatFeePerOrder,
                    calculationBase = calculationBase,
                    payoutCycle = payoutCycle,
                    minPayoutThreshold = minPayoutThreshold,
                    commissionEffectiveFromMillis = effectiveFromMillis,
                    commissionEffectiveToMillis = effectiveToMillis
                )
            },
            logType = "VENDOR_COMMISSION_OVERRIDE",
            logSummary = "Set custom commission for ${vendor.shopName}: $model $commissionPercent%"
        )
        commissionAuditLogs.update {
            listOf(
                CommissionAuditLog(
                    id = nextId("cal"),
                    actorAuthUid = "demo_admin_play_review",
                    actorName = "Demo Admin",
                    scope = "VENDOR",
                    vendorId = vendor.id,
                    vendorName = vendor.shopName,
                    previousSummary = "${vendor.commissionModel} ${vendor.commissionRate}%",
                    newSummary = "$model $commissionPercent% + ₹$flatFeePerOrder",
                    effectiveFromMillis = effectiveFromMillis,
                    effectiveToMillis = effectiveToMillis,
                    note = note.ifBlank { "Custom vendor override (Demo)" },
                    createdAt = Timestamp.now()
                )
            ) + it
        }
    }

    fun resetVendorCommissionToGlobal(vendor: Vendor) {
        val cfg = vendorCommissionConfig.value
        updateVendor(
            vendorId = vendor.id,
            transform = {
                it.copy(
                    useGlobalCommission = true,
                    commissionModel = cfg.commissionModel,
                    commissionRate = cfg.defaultCommissionPercent,
                    flatCommissionFee = cfg.defaultFlatFeePerOrder,
                    calculationBase = cfg.calculationBase,
                    payoutCycle = cfg.payoutCycle,
                    minPayoutThreshold = cfg.minPayoutThreshold,
                    commissionEffectiveFromMillis = null,
                    commissionEffectiveToMillis = null
                )
            },
            logType = "VENDOR_COMMISSION_RESET",
            logSummary = "Reset ${vendor.shopName} to Global Commission Default"
        )
    }

    fun replySupportTicket(ticketId: String, reply: String, resolved: Boolean) {
        supportTickets.update { list ->
            list.map { t ->
                if (t.id == ticketId) {
                    t.copy(
                        adminReply = reply.trim(),
                        status = if (resolved) "RESOLVED" else "IN_PROGRESS",
                        updatedAt = Timestamp.now()
                    )
                } else t
            }
        }
        markScopeEdited(SCOPE_SUPPORT_TICKETS)
    }

    fun updatePartnerFull(
        accountId: String,
        approved: Boolean,
        blocked: Boolean,
        commissionPercent: Double,
        kycIdVerified: Boolean,
        kycLicenseVerified: Boolean,
        kycBankVerified: Boolean,
        vehicleType: String,
        vehicleNumber: String,
        preferredZonePin: String,
        shiftPreference: String
    ) {
        accounts.update { list ->
            list.map { a ->
                if (a.id == accountId) {
                    a.copy(
                        approved = approved,
                        blocked = blocked,
                        partnerCommissionRate = commissionPercent,
                        kycIdVerified = kycIdVerified,
                        kycLicenseVerified = kycLicenseVerified,
                        kycBankVerified = kycBankVerified,
                        vehicleType = vehicleType,
                        vehicleNumber = vehicleNumber,
                        preferredZonePin = preferredZonePin,
                        shiftPreference = shiftPreference,
                        updatedAt = Timestamp.now()
                    )
                } else a
            }
        }
        markScopeEdited(SCOPE_ACCOUNTS)
    }

    fun assignPartnerToOrder(order: Order, partner: Account) {
        orders.update { list ->
            list.map { o ->
                if (o.id == order.id) {
                    o.copy(
                        partnerAuthUid = partner.authUid,
                        partnerAccountId = partner.id,
                        partnerName = partner.fullName,
                        status = if (o.status in listOf("PLACED", "ACCEPTED", "PREPARING", "READY_FOR_PICKUP")) "DRIVER_ASSIGNED" else o.status,
                        updatedAt = Timestamp.now()
                    )
                } else o
            }
        }
        markScopeEdited(SCOPE_ORDERS)
    }

    fun settlePartnerCod(partner: Account, amountSettled: Double, note: String) {
        accounts.update { list ->
            list.map { a ->
                if (a.id == partner.id) {
                    a.copy(codFloatBalance = (a.codFloatBalance - amountSettled).coerceAtLeast(0.0))
                } else a
            }
        }
        transactions.update {
            listOf(
                LedgerTransaction(
                    id = nextId("tx"),
                    userAuthUid = partner.authUid,
                    accountId = partner.id,
                    type = "COD_SETTLEMENT",
                    amount = amountSettled,
                    direction = "CREDIT",
                    description = note.ifBlank { "COD float settled for ${partner.fullName}" },
                    status = "COMPLETED",
                    createdAt = Timestamp.now()
                )
            ) + it
        }
        markScopeEdited(SCOPE_ACCOUNTS)
        markScopeEdited(SCOPE_TRANSACTIONS)
    }

    fun recordAdjustment(account: Account, type: String, amount: Double, direction: String, description: String) {
        val delta = if (direction == "CREDIT") amount else -amount
        accounts.update { list ->
            list.map { a ->
                if (a.id == account.id) a.copy(walletBalance = (a.walletBalance + delta).coerceAtLeast(0.0)) else a
            }
        }
        transactions.update {
            listOf(
                LedgerTransaction(
                    id = nextId("tx"),
                    userAuthUid = account.authUid,
                    accountId = account.id,
                    type = type,
                    amount = amount,
                    direction = direction,
                    description = description.ifBlank { "Admin adjustment for ${account.fullName}" },
                    status = "COMPLETED",
                    createdAt = Timestamp.now()
                )
            ) + it
        }
        markScopeEdited(SCOPE_ACCOUNTS)
        markScopeEdited(SCOPE_TRANSACTIONS)
    }

    fun refundOrder(order: Order, reason: String) {
        orders.update { list ->
            list.map { o ->
                if (o.id == order.id) {
                    o.copy(
                        status = "REFUNDED",
                        paymentStatus = "REFUNDED",
                        refundReason = reason.trim(),
                        vendorRefundAmount = o.subtotal,
                        updatedAt = Timestamp.now()
                    )
                } else o
            }
        }
        markScopeEdited(SCOPE_ORDERS)
        logAdminAction("ORDER_REFUND", "Refunded order ${order.id}: $reason", entityId = order.id)
    }

    fun savePaymentGateways(
        publicConfig: PaymentGatewayPublicConfig,
        secretVault: PaymentGatewaySecretVault
    ) {
        paymentGatewayPublicConfig.value = publicConfig.copy(updatedAt = Timestamp.now())
        paymentGatewaySecretVault.value = secretVault.copy(updatedAt = Timestamp.now())
        markScopeEdited(SCOPE_PAYMENT_GATEWAYS)
        logAdminAction(
            actionType = "PAYMENT_GATEWAYS_UPDATE",
            summary = "Updated gateways (Razorpay=${if (publicConfig.razorpayEnabled) publicConfig.razorpayMode else "OFF"}, Paytm=${if (publicConfig.paytmEnabled) publicConfig.paytmMode else "OFF"})",
            entityId = "payment_gateways_public"
        )
    }

    fun processDemoGatewayRefund(
        log: PaymentTransactionLog,
        refundAmount: Double,
        reason: String
    ) {
        val refundId = nextId("rfnd")
        val isFull = refundAmount >= (log.amount - 0.01)
        val nextStatus = if (isFull) "REFUNDED" else "PARTIAL_REFUND"
        paymentLogs.update { list ->
            list.map { item ->
                if (item.id == log.id) {
                    item.copy(
                        status = nextStatus,
                        refundId = refundId,
                        refundAmount = refundAmount,
                        refundReason = reason.trim().ifBlank { "Admin initiated refund" },
                        webhookEvent = if (item.gateway == "RAZORPAY") "refund.processed" else "REFUND_SUCCESS",
                        updatedAt = Timestamp.now()
                    )
                } else item
            }
        }
        orders.update { list ->
            list.map { o ->
                if (o.id == log.orderId) {
                    o.copy(
                        status = if (isFull) "REFUNDED" else o.status,
                        paymentStatus = nextStatus,
                        refundId = refundId,
                        refundAmount = refundAmount,
                        refundStatus = nextStatus,
                        refundReason = reason.trim(),
                        updatedAt = Timestamp.now()
                    )
                } else o
            }
        }
        markScopeEdited(SCOPE_ORDERS)
        logAdminAction(
            actionType = "GATEWAY_REFUND",
            summary = "Demo refund ₹${"%.2f".format(refundAmount)} via ${log.gateway} ($refundId)",
            entityId = log.id
        )
    }

    fun addDemoChatMessage(order: Order, text: String, channel: OrderChatChannel) {
        if (!OrderChatChannel.isOrderEligibleForFreeChat(order)) return
        val msg = ChatMessage(
            id = nextId("msg"),
            orderId = order.id,
            channel = channel.code,
            participantAuthUids = listOf(order.customerAuthUid, order.vendorOwnerAuthUid, order.partnerAuthUid, "demo_admin_play_review").filter { it.isNotBlank() },
            senderAuthUid = "demo_admin_play_review",
            senderName = "Aaharee Admin",
            senderRole = "ADMIN",
            text = text.trim(),
            createdAt = Timestamp.now()
        )
        chatMessagesByOrder.update { map ->
            val existing = map[order.id].orEmpty()
            map + (order.id to (existing + msg))
        }
        markScopeEdited(SCOPE_CHAT)
    }

    private fun seedAccounts(): List<Account> = listOf(
        Account(
            id = "demo_acc_cust_1",
            authUid = "demo_uid_cust_1",
            username = "aarav_sharma",
            fullName = "Aarav Sharma",
            phone = "9820112233",
            whatsappNumber = "9820112233",
            email = "aarav.sharma@example.com",
            role = "CUSTOMER",
            pinCode = "400001",
            address = "14 Horniman Circle, Fort, Mumbai",
            latitude = 18.9322,
            longitude = 72.8347,
            approved = true,
            walletBalance = 185.0,
            referralCode = "EMOAARAV1",
            preferredLanguage = "en",
            createdAt = tsAgo(4320),
            updatedAt = tsAgo(60)
        ),
        Account(
            id = "demo_acc_cust_2",
            authUid = "demo_uid_cust_2",
            username = "priya_nair",
            fullName = "Priya Nair",
            phone = "9845098765",
            whatsappNumber = "9845098765",
            email = "priya.nair@example.com",
            role = "CUSTOMER",
            pinCode = "751001",
            address = "Saheed Nagar, Bhubaneswar",
            latitude = 20.2961,
            longitude = 85.8245,
            approved = true,
            walletBalance = 320.0,
            referralCode = "EMOPRIYA2",
            preferredLanguage = "hi",
            cancellationCount24h = 3,
            lastCancellationAt = tsAgo(12),
            blockedUntil = Timestamp(Date(nowMs + 22L * 60L * 60L * 1000L)),
            codDisabled = true,
            isFlagged = true,
            pendingCancellationFee = 85.0,
            createdAt = tsAgo(2880),
            updatedAt = tsAgo(12)
        ),
        Account(
            id = "demo_acc_ven_1",
            authUid = "demo_uid_ven_1",
            username = "spice_garden",
            fullName = "Ramesh Iyer",
            phone = "9819223344",
            whatsappNumber = "9819223344",
            role = "VENDOR",
            pinCode = "400001",
            address = "Kala Ghoda, Fort, Mumbai",
            approved = true,
            walletBalance = 12450.0,
            referralCode = "EMOSPICE1",
            payoutUpiOrBank = "spicegarden@okhdfcbank",
            createdAt = tsAgo(7200),
            updatedAt = tsAgo(30)
        ),
        Account(
            id = "demo_acc_ven_2",
            authUid = "demo_uid_ven_2",
            username = "royal_mithai",
            fullName = "Sunita Patel",
            phone = "9876112233",
            whatsappNumber = "9876112233",
            role = "VENDOR",
            pinCode = "400001",
            address = "Colaba Causeway, Mumbai",
            approved = false,
            walletBalance = 0.0,
            referralCode = "EMOMITHAI",
            payoutUpiOrBank = "royalmithai@ybl",
            createdAt = tsAgo(180),
            updatedAt = tsAgo(180)
        ),
        Account(
            id = "demo_acc_part_1",
            authUid = "demo_uid_part_1",
            username = "vikram_rider",
            fullName = "Vikram Singh",
            phone = "9833445566",
            whatsappNumber = "9833445566",
            role = "PARTNER",
            pinCode = "400001",
            address = "CST Road, Mumbai",
            latitude = 18.9365,
            longitude = 72.8351,
            approved = true,
            online = true,
            walletBalance = 2480.0,
            referralCode = "EMOVIKRAM",
            vehicleType = "EV Scooter",
            vehicleNumber = "MH01EV4821",
            partnerCommissionRate = 8.0,
            codFloatBalance = 640.0,
            kycIdVerified = true,
            kycLicenseVerified = true,
            kycBankVerified = true,
            payoutUpiOrBank = "vikram.rider@ybl",
            preferredZonePin = "400001",
            shiftPreference = "Dinner Peak",
            rating = 4.9,
            ratingCount = 86,
            totalDeliveries = 142,
            acceptanceRate = 97.5,
            onTimeRate = 95.8,
            createdAt = tsAgo(8640),
            updatedAt = tsAgo(5)
        ),
        Account(
            id = "demo_acc_part_2",
            authUid = "demo_uid_part_2",
            username = "arjun_rider",
            fullName = "Arjun Verma",
            phone = "9867001122",
            whatsappNumber = "9867001122",
            role = "PARTNER",
            pinCode = "751001",
            address = "Janpath, Bhubaneswar",
            latitude = 20.2950,
            longitude = 85.8250,
            approved = false,
            online = false,
            walletBalance = 0.0,
            referralCode = "EMOARJUN",
            vehicleType = "Bike",
            vehicleNumber = "OD02AB9045",
            partnerCommissionRate = 10.0,
            kycIdVerified = true,
            kycLicenseVerified = false,
            kycBankVerified = false,
            preferredZonePin = "751001",
            shiftPreference = "Flexible",
            rating = 4.8,
            totalDeliveries = 0,
            createdAt = tsAgo(240),
            updatedAt = tsAgo(240)
        )
    )

    private fun seedVendors(): List<Vendor> = listOf(
        Vendor(
            id = "demo_ven_1",
            ownerAuthUid = "demo_uid_ven_1",
            accountId = "demo_acc_ven_1",
            shopName = "Spice Garden Kitchen",
            category = "FOOD",
            categories = listOf("FOOD", "BAKERY"),
            dietaryType = "BOTH",
            pinCode = "400001",
            servicePinCodes = listOf("400001", "400002", "400005"),
            locality = "Kala Ghoda, Fort, Mumbai",
            latitude = 18.9322,
            longitude = 72.8325,
            rating = 4.7,
            ratingCount = 214,
            cuisineTags = listOf("North Indian", "Biryani", "Tandoor"),
            fssaiLicenseNumber = "11524001000842",
            fssaiVerified = true,
            complianceNotes = "FSSAI certificate verified",
            operatingHours = "09:00 AM - 11:00 PM",
            deliveryRadiusKm = 10.0,
            defaultPrepTimeMinutes = 20,
            approved = true,
            active = true,
            blocked = false,
            vendorStatus = "ACTIVE",
            commissionRate = 15.0,
            useGlobalCommission = true,
            minOrderAmount = 149.0,
            packagingFee = 15.0,
            merchantTier = "GOLD",
            payoutUpiOrBank = "spicegarden@okhdfcbank",
            createdAt = tsAgo(7200),
            updatedAt = tsAgo(25)
        ),
        Vendor(
            id = "demo_ven_2",
            ownerAuthUid = "demo_uid_ven_1",
            accountId = "demo_acc_ven_1",
            shopName = "Udupi Sagar Pure Veg",
            category = "FOOD",
            categories = listOf("FOOD"),
            dietaryType = "PURE_VEG",
            pinCode = "400001",
            servicePinCodes = listOf("400001", "400002"),
            locality = "Flora Fountain, Mumbai",
            latitude = 18.9334,
            longitude = 72.8315,
            rating = 4.8,
            ratingCount = 310,
            cuisineTags = listOf("South Indian", "Pure Veg", "Tiffin"),
            fssaiLicenseNumber = "11524001001129",
            fssaiVerified = true,
            operatingHours = "07:00 AM - 10:30 PM",
            deliveryRadiusKm = 8.0,
            defaultPrepTimeMinutes = 15,
            approved = true,
            active = true,
            blocked = false,
            vendorStatus = "ACTIVE",
            commissionRate = 12.0,
            useGlobalCommission = false,
            commissionModel = "HYBRID",
            flatCommissionFee = 10.0,
            payoutCycle = "WEEKLY",
            minOrderAmount = 99.0,
            packagingFee = 10.0,
            merchantTier = "PLATINUM",
            payoutUpiOrBank = "udupisagar@icici",
            createdAt = tsAgo(6500),
            updatedAt = tsAgo(45)
        ),
        Vendor(
            id = "demo_ven_3",
            ownerAuthUid = "demo_uid_ven_1",
            accountId = "demo_acc_ven_1",
            shopName = "FreshMart Express Grocery",
            category = "GROCERY",
            categories = listOf("GROCERY", "VEGETABLES"),
            dietaryType = "PURE_VEG",
            pinCode = "751001",
            servicePinCodes = listOf("751001", "751002", "400001"),
            locality = "Saheed Nagar, Bhubaneswar",
            latitude = 20.2961,
            longitude = 85.8245,
            rating = 4.6,
            ratingCount = 128,
            cuisineTags = listOf("Daily Staples", "Farm Fresh Sabzi", "Dairy"),
            fssaiLicenseNumber = "12024005000319",
            fssaiVerified = true,
            operatingHours = "06:30 AM - 10:00 PM",
            deliveryRadiusKm = 12.0,
            defaultPrepTimeMinutes = 10,
            approved = true,
            active = true,
            blocked = false,
            vendorStatus = "ACTIVE",
            commissionRate = 10.0,
            useGlobalCommission = false,
            commissionModel = "PERCENTAGE",
            payoutCycle = "DAILY",
            minOrderAmount = 199.0,
            packagingFee = 5.0,
            merchantTier = "GOLD",
            payoutUpiOrBank = "freshmart@sbi",
            createdAt = tsAgo(5000),
            updatedAt = tsAgo(90)
        ),
        Vendor(
            id = "demo_ven_4",
            ownerAuthUid = "demo_uid_ven_2",
            accountId = "demo_acc_ven_2",
            shopName = "Royal Mithai & Bakery",
            category = "BAKERY",
            categories = listOf("BAKERY"),
            dietaryType = "PURE_VEG",
            pinCode = "400001",
            servicePinCodes = listOf("400001"),
            locality = "Colaba Causeway, Mumbai",
            latitude = 18.9219,
            longitude = 72.8318,
            rating = 4.5,
            ratingCount = 12,
            cuisineTags = listOf("Cakes", "Indian Sweets", "Pastries"),
            fssaiLicenseNumber = "11525008002291",
            fssaiVerified = false,
            complianceNotes = "Awaiting FSSAI verification",
            operatingHours = "09:30 AM - 10:00 PM",
            deliveryRadiusKm = 6.0,
            defaultPrepTimeMinutes = 18,
            approved = false,
            active = true,
            blocked = false,
            vendorStatus = "PENDING_APPROVAL",
            commissionRate = 15.0,
            useGlobalCommission = true,
            minOrderAmount = 150.0,
            packagingFee = 15.0,
            payoutUpiOrBank = "royalmithai@ybl",
            createdAt = tsAgo(180),
            updatedAt = tsAgo(180)
        )
    )

    private fun seedProducts(): List<Product> = listOf(
        Product(
            id = "demo_prd_1",
            vendorId = "demo_ven_1",
            vendorName = "Spice Garden Kitchen",
            ownerAuthUid = "demo_uid_ven_1",
            name = "Paneer Tikka Dum Biryani",
            category = "FOOD",
            subCategory = "Biryani",
            foodType = "VEG",
            description = "Slow-cooked aromatic basmati biryani with smoky tandoori paneer & raita",
            price = 249.0,
            mrpPrice = 299.0,
            discountPercent = 17,
            offerTag = "Chef's Special",
            stockQty = 35,
            unit = "1 handi",
            approved = true,
            available = true,
            rating = 4.8,
            ratingCount = 92,
            pinCodes = listOf("400001", "400002"),
            createdAt = tsAgo(3600),
            updatedAt = tsAgo(45)
        ),
        Product(
            id = "demo_prd_2",
            vendorId = "demo_ven_1",
            vendorName = "Spice Garden Kitchen",
            ownerAuthUid = "demo_uid_ven_1",
            name = "Hyderabadi Chicken Dum Biryani",
            category = "FOOD",
            subCategory = "Biryani",
            foodType = "NON_VEG",
            description = "Authentic Hyderabadi chicken biryani served with mirchi ka salan",
            price = 289.0,
            mrpPrice = 349.0,
            discountPercent = 17,
            offerTag = "Flat 17% OFF",
            stockQty = 28,
            unit = "1 handi",
            pendingMenuReview = true,
            pendingPrice = 309.0,
            pendingName = "Royal Hyderabadi Chicken Biryani",
            pendingChangeSummary = "Price ₹289 -> ₹309",
            approved = true,
            available = true,
            rating = 4.9,
            ratingCount = 138,
            pinCodes = listOf("400001", "400002"),
            createdAt = tsAgo(3500),
            updatedAt = tsAgo(20)
        ),
        Product(
            id = "demo_prd_3",
            vendorId = "demo_ven_2",
            vendorName = "Udupi Sagar Pure Veg",
            ownerAuthUid = "demo_uid_ven_1",
            name = "Ghee Roast Masala Dosa",
            category = "FOOD",
            subCategory = "South Indian",
            foodType = "VEG",
            description = "Crisp golden dosa roasted in pure cow ghee with sambar & coconut chutney",
            price = 140.0,
            mrpPrice = 170.0,
            discountPercent = 18,
            offerTag = "Combo Deal",
            stockQty = 60,
            unit = "1 plate",
            approved = true,
            available = true,
            rating = 4.8,
            ratingCount = 174,
            pinCodes = listOf("400001"),
            createdAt = tsAgo(4000),
            updatedAt = tsAgo(60)
        ),
        Product(
            id = "demo_prd_4",
            vendorId = "demo_ven_3",
            vendorName = "FreshMart Express Grocery",
            ownerAuthUid = "demo_uid_ven_1",
            name = "Aashirvaad Shudh Chakki Atta",
            category = "GROCERY",
            subCategory = "Staples",
            foodType = "VEG",
            description = "100% whole wheat chakki fresh atta, 5 kg family pack",
            price = 255.0,
            mrpPrice = 285.0,
            discountPercent = 11,
            offerTag = "Today's Offer",
            stockQty = 42,
            unit = "5 kg",
            approved = true,
            available = true,
            rating = 4.7,
            ratingCount = 65,
            pinCodes = listOf("751001", "400001"),
            createdAt = tsAgo(2200),
            updatedAt = tsAgo(90)
        ),
        Product(
            id = "demo_prd_5",
            vendorId = "demo_ven_3",
            vendorName = "FreshMart Express Grocery",
            ownerAuthUid = "demo_uid_ven_1",
            name = "Farm Fresh Organic Tomatoes",
            category = "VEGETABLES",
            subCategory = "Fresh Sabzi",
            foodType = "VEG",
            description = "Handpicked vine-ripened desi tomatoes delivered farm-fresh",
            price = 48.0,
            mrpPrice = 60.0,
            discountPercent = 20,
            offerTag = "20% OFF",
            stockQty = 90,
            unit = "1 kg",
            approved = true,
            available = true,
            rating = 4.6,
            ratingCount = 41,
            pinCodes = listOf("751001", "400001"),
            createdAt = tsAgo(1440),
            updatedAt = tsAgo(30)
        ),
        Product(
            id = "demo_prd_6",
            vendorId = "demo_ven_4",
            vendorName = "Royal Mithai & Bakery",
            ownerAuthUid = "demo_uid_ven_2",
            name = "Belgian Dark Chocolate Truffle Cake",
            category = "BAKERY",
            subCategory = "Cakes",
            foodType = "VEG",
            description = "100% eggless rich Belgian dark chocolate ganache cake (500g)",
            price = 499.0,
            mrpPrice = 599.0,
            discountPercent = 17,
            offerTag = "Buy 1 Get 1",
            stockQty = 12,
            unit = "500 g",
            approved = false,
            available = true,
            rating = 4.9,
            ratingCount = 19,
            pinCodes = listOf("400001"),
            createdAt = tsAgo(120),
            updatedAt = tsAgo(120)
        )
    )

    private fun seedOrders(): List<Order> = listOf(
        Order(
            id = "demo_ord_1001",
            customerAuthUid = "demo_uid_cust_1",
            customerAccountId = "demo_acc_cust_1",
            customerName = "Aarav Sharma",
            customerPhone = "9820112233",
            deliveryAddress = "14 Horniman Circle, Fort, Mumbai",
            pinCode = "400001",
            customerLat = 18.9322,
            customerLng = 72.8347,
            vendorId = "demo_ven_1",
            vendorOwnerAuthUid = "demo_uid_ven_1",
            vendorName = "Spice Garden Kitchen",
            vendorLat = 18.9322,
            vendorLng = 72.8325,
            partnerAuthUid = "demo_uid_part_1",
            partnerAccountId = "demo_acc_part_1",
            partnerName = "Vikram Singh",
            partnerLat = 18.9330,
            partnerLng = 72.8340,
            items = listOf(
                mapOf("productId" to "demo_prd_1", "name" to "Paneer Tikka Dum Biryani", "qty" to 2, "price" to 249.0)
            ),
            subtotal = 498.0,
            deliveryFee = 25.0,
            platformFee = 5.0,
            packagingFee = 15.0,
            tipAmount = 30.0,
            discountAmount = 99.6,
            appliedCouponCode = "WELCOME20",
            appliedCouponId = "demo_cpn_1",
            couponDiscountAmount = 99.6,
            totalAmount = 473.4,
            distanceKm = 3.4,
            commissionPercent = 15.0,
            commissionAmount = 74.7,
            gstAmount = 13.45,
            tcsAmount = 4.98,
            vendorTdsAmount = 4.98,
            vendorNetAmount = 414.89,
            partnerBasePay = 20.0,
            partnerDistancePay = 11.2,
            partnerBillableKm = 1.4,
            partnerGrossPay = 61.2,
            partnerPayoutAmount = 58.08,
            partnerPayoutSnapshot = PartnerPayoutSnapshot(),
            paymentMethod = "UPI",
            paymentStatus = "PAID",
            deliveryOtp = "4821",
            otpVerified = true,
            status = "DELIVERED",
            prepTimeMinutes = 18,
            createdAt = tsAgo(195),
            updatedAt = tsAgo(150)
        ),
        Order(
            id = "demo_ord_1002",
            customerAuthUid = "demo_uid_cust_2",
            customerAccountId = "demo_acc_cust_2",
            customerName = "Priya Nair",
            customerPhone = "9845098765",
            deliveryAddress = "Saheed Nagar, Bhubaneswar",
            pinCode = "751001",
            customerLat = 20.2961,
            customerLng = 85.8245,
            vendorId = "demo_ven_3",
            vendorOwnerAuthUid = "demo_uid_ven_1",
            vendorName = "FreshMart Express Grocery",
            vendorLat = 20.2952,
            vendorLng = 85.8235,
            partnerAuthUid = "demo_uid_part_1",
            partnerAccountId = "demo_acc_part_1",
            partnerName = "Vikram Singh",
            partnerLat = 20.2958,
            partnerLng = 85.8241,
            items = listOf(
                mapOf("productId" to "demo_prd_4", "name" to "Aashirvaad Shudh Chakki Atta", "qty" to 1, "price" to 255.0),
                mapOf("productId" to "demo_prd_5", "name" to "Farm Fresh Organic Tomatoes", "qty" to 2, "price" to 48.0)
            ),
            subtotal = 351.0,
            deliveryFee = 25.0,
            platformFee = 5.0,
            packagingFee = 5.0,
            tipAmount = 20.0,
            discountAmount = 25.0,
            appliedCouponCode = "FREEDEL",
            appliedCouponId = "demo_cpn_3",
            couponDiscountAmount = 25.0,
            totalAmount = 381.0,
            distanceKm = 2.5,
            commissionPercent = 10.0,
            commissionAmount = 35.1,
            gstAmount = 6.32,
            vendorNetAmount = 307.56,
            partnerBasePay = 20.0,
            partnerDistancePay = 4.0,
            partnerPayoutAmount = 41.6,
            paymentMethod = "UPI",
            paymentStatus = "PAID",
            deliveryOtp = "7392",
            status = "OUT_FOR_DELIVERY",
            createdAt = tsAgo(28),
            updatedAt = tsAgo(6)
        ),
        Order(
            id = "demo_ord_1003",
            customerAuthUid = "demo_uid_cust_1",
            customerAccountId = "demo_acc_cust_1",
            customerName = "Aarav Sharma",
            customerPhone = "9820112233",
            deliveryAddress = "14 Horniman Circle, Fort, Mumbai",
            pinCode = "400001",
            vendorId = "demo_ven_2",
            vendorOwnerAuthUid = "demo_uid_ven_1",
            vendorName = "Udupi Sagar Pure Veg",
            items = listOf(
                mapOf("productId" to "demo_prd_3", "name" to "Ghee Roast Masala Dosa", "qty" to 2, "price" to 140.0)
            ),
            subtotal = 280.0,
            deliveryFee = 25.0,
            platformFee = 5.0,
            packagingFee = 10.0,
            tipAmount = 10.0,
            discountAmount = 50.0,
            appliedCouponCode = "MUMBAI50",
            appliedCouponId = "demo_cpn_2",
            couponDiscountAmount = 50.0,
            totalAmount = 280.0,
            distanceKm = 1.8,
            commissionPercent = 12.0,
            commissionAmount = 43.6,
            vendorNetAmount = 225.4,
            partnerPayoutAmount = 30.0,
            paymentMethod = "COD",
            paymentStatus = "PENDING",
            deliveryOtp = "6150",
            status = "PREPARING",
            createdAt = tsAgo(12),
            updatedAt = tsAgo(5)
        ),
        Order(
            id = "demo_ord_1004",
            customerAuthUid = "demo_uid_cust_2",
            customerAccountId = "demo_acc_cust_2",
            customerName = "Priya Nair",
            customerPhone = "9845098765",
            deliveryAddress = "Saheed Nagar, Bhubaneswar",
            pinCode = "751001",
            vendorId = "demo_ven_1",
            vendorOwnerAuthUid = "demo_uid_ven_1",
            vendorName = "Spice Garden Kitchen",
            items = listOf(
                mapOf("productId" to "demo_prd_2", "name" to "Hyderabadi Chicken Dum Biryani", "qty" to 1, "price" to 289.0)
            ),
            subtotal = 289.0,
            deliveryFee = 25.0,
            platformFee = 5.0,
            packagingFee = 15.0,
            totalAmount = 334.0,
            distanceKm = 2.2,
            commissionPercent = 15.0,
            commissionAmount = 43.35,
            vendorNetAmount = 247.06,
            partnerPayoutAmount = 21.6,
            paymentMethod = "UPI",
            paymentStatus = "PAID",
            deliveryOtp = "9044",
            status = "PLACED",
            createdAt = tsAgo(4),
            updatedAt = tsAgo(4)
        )
    )

    private fun seedWithdrawals(): List<WithdrawalRequest> = listOf(
        WithdrawalRequest(
            id = "demo_wd_1",
            requesterAuthUid = "demo_uid_ven_1",
            accountId = "demo_acc_ven_1",
            requesterName = "Spice Garden Kitchen",
            role = "VENDOR",
            amount = 4500.0,
            upiOrBank = "spicegarden@okhdfcbank",
            status = "PENDING",
            settlementCycle = "WEEKLY",
            createdAt = tsAgo(95),
            updatedAt = tsAgo(95)
        ),
        WithdrawalRequest(
            id = "demo_wd_2",
            requesterAuthUid = "demo_uid_part_1",
            accountId = "demo_acc_part_1",
            requesterName = "Vikram Singh",
            role = "PARTNER",
            amount = 1250.0,
            upiOrBank = "vikram.rider@ybl",
            status = "PROCESSING",
            settlementCycle = "DAILY",
            batchId = "BATCH_2026_1203",
            createdAt = tsAgo(320),
            updatedAt = tsAgo(60)
        ),
        WithdrawalRequest(
            id = "demo_wd_3",
            requesterAuthUid = "demo_uid_ven_1",
            accountId = "demo_acc_ven_1",
            requesterName = "Udupi Sagar Pure Veg",
            role = "VENDOR",
            amount = 6200.0,
            upiOrBank = "udupisagar@icici",
            status = "PAID",
            settlementCycle = "WEEKLY",
            payoutReference = "UTR41982736451",
            adminNote = "Settled via IMPS",
            createdAt = tsAgo(2100),
            updatedAt = tsAgo(1900)
        )
    )

    private fun seedTransactions(): List<LedgerTransaction> = listOf(
        LedgerTransaction(
            id = "demo_tx_1",
            userAuthUid = "demo_uid_ven_1",
            accountId = "demo_acc_ven_1",
            vendorId = "demo_ven_1",
            orderId = "demo_ord_1001",
            type = "VENDOR_EARNING",
            amount = 414.89,
            direction = "CREDIT",
            description = "Net vendor settlement for Order #demo_ord_1001",
            status = "COMPLETED",
            createdAt = tsAgo(150)
        ),
        LedgerTransaction(
            id = "demo_tx_2",
            userAuthUid = "demo_uid_part_1",
            accountId = "demo_acc_part_1",
            orderId = "demo_ord_1001",
            type = "PARTNER_PAYOUT",
            amount = 58.08,
            direction = "CREDIT",
            description = "Delivery payout (Base + Distance + Tip) for #demo_ord_1001",
            status = "COMPLETED",
            createdAt = tsAgo(150)
        ),
        LedgerTransaction(
            id = "demo_tx_3",
            userAuthUid = "demo_uid_ven_1",
            accountId = "demo_acc_ven_1",
            vendorId = "demo_ven_1",
            orderId = "demo_ord_1001",
            type = "PLATFORM_COMMISSION",
            amount = 74.70,
            direction = "DEBIT",
            description = "15% Platform commission on Order #demo_ord_1001",
            status = "COMPLETED",
            createdAt = tsAgo(150)
        ),
        LedgerTransaction(
            id = "demo_tx_4",
            userAuthUid = "demo_uid_ven_1",
            accountId = "demo_acc_ven_1",
            vendorId = "demo_ven_2",
            type = "WITHDRAWAL_PAYOUT",
            amount = 6200.0,
            direction = "DEBIT",
            description = "Weekly bank payout UTR41982736451",
            status = "COMPLETED",
            createdAt = tsAgo(1900)
        )
    )

    private fun seedSupportTickets(): List<SupportTicket> = listOf(
        SupportTicket(
            id = "demo_tkt_1",
            userAuthUid = "demo_uid_part_1",
            userName = "Vikram Singh",
            userRole = "PARTNER",
            subject = "Peak-hour bonus query for Order #demo_ord_1001",
            message = "Completed dinner delivery during 8 PM slot — please confirm peak incentive.",
            status = "OPEN",
            orderId = "demo_ord_1001",
            disputeType = "INCENTIVE_QUERY",
            createdAt = tsAgo(45),
            updatedAt = tsAgo(45)
        ),
        SupportTicket(
            id = "demo_tkt_2",
            userAuthUid = "demo_uid_cust_1",
            userName = "Aarav Sharma",
            userRole = "CUSTOMER",
            subject = "Invoice copy for Order #demo_ord_1001",
            message = "Requesting GST receipt copy for my biryani order.",
            adminReply = "Your GST invoice has been emailed and attached to your order history.",
            status = "RESOLVED",
            orderId = "demo_ord_1001",
            createdAt = tsAgo(130),
            updatedAt = tsAgo(110)
        )
    )

    private fun seedReferrals(): List<ReferralRecord> = listOf(
        ReferralRecord(
            id = "demo_ref_1",
            referrerAccountId = "demo_acc_cust_1",
            referrerAuthUid = "demo_uid_cust_1",
            refereeAccountId = "demo_acc_cust_2",
            refereeAuthUid = "demo_uid_cust_2",
            refereeName = "Priya Nair",
            codeUsed = "EMOAARAV1",
            rewardAmount = 50.0,
            createdAt = tsAgo(2800)
        )
    )

    private fun seedCategories(): List<CatalogCategory> = listOf(
        CatalogCategory(id = "demo_cat_food", code = "FOOD", name = "Food", slug = "food", description = "Restaurant meals, biryani, thalis & snacks", iconName = "Restaurant", active = true, sortOrder = 1, createdAt = tsAgo(9000)),
        CatalogCategory(id = "demo_cat_grocery", code = "GROCERY", name = "Grocery", slug = "grocery", description = "Atta, rice, oil, dairy & daily staples", iconName = "LocalGroceryStore", active = true, sortOrder = 2, createdAt = tsAgo(9000)),
        CatalogCategory(id = "demo_cat_bakery", code = "BAKERY", name = "Bakery", slug = "bakery", description = "Fresh cakes, pastries, puffs & sweets", iconName = "Cake", active = true, sortOrder = 3, createdAt = tsAgo(9000)),
        CatalogCategory(id = "demo_cat_veg", code = "VEGETABLES", name = "Vegetables", slug = "vegetables", description = "Farm-fresh sabzi & seasonal fruits", iconName = "Eco", active = true, sortOrder = 4, createdAt = tsAgo(9000))
    )

    private fun seedSubCategories(): List<CatalogSubCategory> = listOf(
        CatalogSubCategory(id = "demo_sub_1", categoryId = "demo_cat_food", categoryCode = "FOOD", categoryName = "Food", name = "Biryani", slug = "biryani", active = true, sortOrder = 1, createdAt = tsAgo(8500)),
        CatalogSubCategory(id = "demo_sub_2", categoryId = "demo_cat_food", categoryCode = "FOOD", categoryName = "Food", name = "South Indian", slug = "south-indian", active = true, sortOrder = 2, createdAt = tsAgo(8500)),
        CatalogSubCategory(id = "demo_sub_3", categoryId = "demo_cat_grocery", categoryCode = "GROCERY", categoryName = "Grocery", name = "Staples", slug = "staples", active = true, sortOrder = 1, createdAt = tsAgo(8500)),
        CatalogSubCategory(id = "demo_sub_4", categoryId = "demo_cat_bakery", categoryCode = "BAKERY", categoryName = "Bakery", name = "Cakes", slug = "cakes", active = true, sortOrder = 1, createdAt = tsAgo(8500)),
        CatalogSubCategory(id = "demo_sub_5", categoryId = "demo_cat_veg", categoryCode = "VEGETABLES", categoryName = "Vegetables", name = "Fresh Sabzi", slug = "fresh-sabzi", active = true, sortOrder = 1, createdAt = tsAgo(8500))
    )

    private fun seedBanners(): List<AppBanner> = listOf(
        AppBanner(
            id = "demo_ban_1",
            title = "Festive Super Saver — Up to 25% OFF",
            subtitle = "Use WELCOME20 on your favourite local stores",
            badgeText = "LIMITED OFFER",
            targetCategoryCode = "FOOD",
            active = true,
            sortOrder = 1,
            createdAt = tsAgo(1440),
            updatedAt = tsAgo(1440)
        ),
        AppBanner(
            id = "demo_ban_2",
            title = "Farm-Fresh Grocery in 20 Mins",
            subtitle = "Zero delivery fee on baskets above ₹499",
            badgeText = "EXPRESS",
            targetCategoryCode = "GROCERY",
            active = true,
            sortOrder = 2,
            createdAt = tsAgo(1200),
            updatedAt = tsAgo(1200)
        )
    )

    private fun seedCoupons(): List<CouponOffer> = listOf(
        CouponOffer(
            id = "demo_cpn_1",
            code = "WELCOME20",
            title = "Welcome 20% Off Everything",
            description = "20% off up to ₹100 on orders above ₹199",
            badgeText = "POPULAR",
            discountType = "PERCENTAGE",
            discountValue = 20.0,
            maxDiscountAmount = 100.0,
            minOrderAmount = 199.0,
            targetLocationType = "ALL",
            usageLimit = 500,
            usedCount = 64,
            active = true,
            createdAt = tsAgo(4000),
            updatedAt = tsAgo(100)
        ),
        CouponOffer(
            id = "demo_cpn_2",
            code = "MUMBAI50",
            title = "South Mumbai Flat ₹50 OFF",
            description = "Exclusive PIN-code offer for Fort & Colaba",
            badgeText = "AREA DEAL",
            discountType = "FLAT",
            discountValue = 50.0,
            maxDiscountAmount = 50.0,
            minOrderAmount = 249.0,
            targetLocationType = "PIN_CODES",
            targetPinCodes = listOf("400001", "400002", "400005"),
            usageLimit = 200,
            usedCount = 29,
            active = true,
            createdAt = tsAgo(2400),
            updatedAt = tsAgo(80)
        ),
        CouponOffer(
            id = "demo_cpn_3",
            code = "FREEDEL",
            title = "Zero Delivery Fee Special",
            description = "Free delivery in Mumbai & Bhubaneswar",
            badgeText = "FREE DELIVERY",
            discountType = "FREE_DELIVERY",
            discountValue = 0.0,
            maxDiscountAmount = 60.0,
            minOrderAmount = 149.0,
            targetLocationType = "CITY_AREA",
            targetLocationNames = listOf("Mumbai", "Bhubaneswar"),
            usageLimit = 0,
            usedCount = 41,
            active = true,
            createdAt = tsAgo(1800),
            updatedAt = tsAgo(60)
        )
    )

    private fun seedCommissionAuditLogs(): List<CommissionAuditLog> = listOf(
        CommissionAuditLog(
            id = "demo_cal_1",
            actorAuthUid = "demo_admin_play_review",
            actorName = "Demo Admin",
            scope = "VENDOR",
            vendorId = "demo_ven_2",
            vendorName = "Udupi Sagar Pure Veg",
            previousSummary = "PERCENTAGE 15.0%",
            newSummary = "HYBRID 12.0% + ₹10/order",
            note = "Platinum partner volume tier applied",
            createdAt = tsAgo(1200)
        ),
        CommissionAuditLog(
            id = "demo_cal_2",
            actorAuthUid = "demo_admin_play_review",
            actorName = "Demo Admin",
            scope = "GLOBAL",
            previousSummary = "PERCENTAGE 18.0%",
            newSummary = "PERCENTAGE 15.0% • WEEKLY • Min ₹200",
            note = "Festive merchant relief rate",
            createdAt = tsAgo(4500)
        )
    )

    private fun seedAdminAuditLogs(): List<AdminAuditLog> = listOf(
        AdminAuditLog(
            id = "demo_alog_1",
            actorAuthUid = "demo_admin_play_review",
            actorName = "Demo Admin",
            actionType = "VENDOR_VERIFIED",
            targetVendorId = "demo_ven_1",
            targetVendorName = "Spice Garden Kitchen",
            summary = "Verified FSSAI license 11524001000842 and activated store",
            createdAt = tsAgo(600)
        ),
        AdminAuditLog(
            id = "demo_alog_2",
            actorAuthUid = "demo_admin_play_review",
            actorName = "Demo Admin",
            actionType = "COUPON_CREATED",
            targetEntityId = "demo_cpn_2",
            summary = "Published location coupon MUMBAI50 for PINs 400001, 400002, 400005",
            createdAt = tsAgo(2400)
        )
    )

    private fun seedNotifications(): List<AppNotification> = listOf(
        AppNotification(
            id = "demo_ntf_1",
            recipientAuthUid = "demo_admin_play_review",
            orderId = "demo_ord_1004",
            title = "New Vendor Application",
            body = "Royal Mithai & Bakery submitted FSSAI docs for approval.",
            type = "APPROVAL",
            read = false,
            createdAt = tsAgo(180)
        ),
        AppNotification(
            id = "demo_ntf_2",
            recipientAuthUid = "demo_admin_play_review",
            orderId = "demo_ord_1001",
            title = "Pending Payout Request",
            body = "Spice Garden Kitchen requested ₹4,500 weekly settlement.",
            type = "PAYOUT",
            read = false,
            createdAt = tsAgo(95)
        )
    )

    private fun seedChatMessages(): Map<String, List<ChatMessage>> = mapOf(
        "demo_ord_1002" to listOf(
            ChatMessage(
                id = "demo_msg_1",
                orderId = "demo_ord_1002",
                channel = OrderChatChannel.CUSTOMER_ADMIN.code,
                participantAuthUids = listOf("demo_uid_cust_2", "demo_admin_play_review"),
                senderAuthUid = "demo_uid_cust_2",
                senderName = "Priya Nair",
                senderRole = "CUSTOMER",
                text = "Hi Admin, please make sure the tomatoes are fresh and firm!",
                createdAt = tsAgo(18)
            ),
            ChatMessage(
                id = "demo_msg_2",
                orderId = "demo_ord_1002",
                channel = OrderChatChannel.PARTNER_ADMIN.code,
                participantAuthUids = listOf("demo_uid_part_1", "demo_admin_play_review"),
                senderAuthUid = "demo_uid_part_1",
                senderName = "Vikram Singh",
                senderRole = "PARTNER",
                text = "Picked up from FreshMart, reaching customer in 6 minutes.",
                createdAt = tsAgo(8)
            )
        )
    )

    private fun seedPaymentGatewayPublicConfig(): PaymentGatewayPublicConfig =
        PaymentGatewayPublicConfig(
            razorpayEnabled = true,
            razorpayMode = GatewayEnvironmentMode.SANDBOX.code,
            razorpayKeyId = "rzp_test_emokartDemo01",
            razorpayMethods = GatewayPaymentMethod.defaultCodes,
            paytmEnabled = true,
            paytmMode = GatewayEnvironmentMode.SANDBOX.code,
            paytmMerchantId = "EMOKART_DEMO_MID",
            paytmWebsite = "WEBSTAGING",
            paytmIndustryType = "Retail",
            paytmMethods = GatewayPaymentMethod.defaultCodes,
            primaryGateway = PaymentGatewayProvider.RAZORPAY.code,
            allowCustomerChoice = true,
            paymentBackendBaseUrl = "https://payments.emokart.example.com",
            updatedAt = tsAgo(15)
        )

    private fun seedPaymentGatewaySecretVault(): PaymentGatewaySecretVault =
        PaymentGatewaySecretVault(
            razorpayKeySecretEnc = "demo_encrypted_rzp_secret",
            razorpayKeySecretMask = "••••••••98A1",
            razorpayWebhookSecretEnc = "demo_encrypted_rzp_wh",
            razorpayWebhookSecretMask = "••••••••44F2",
            paytmMerchantKeyEnc = "demo_encrypted_ptm_key",
            paytmMerchantKeyMask = "••••••••71C9",
            paytmWebhookSecretEnc = "demo_encrypted_ptm_wh",
            paytmWebhookSecretMask = "••••••••20B8",
            encryptionVersion = "AES-256-GCM-v1",
            updatedAt = tsAgo(15)
        )

    private fun seedPaymentLogs(): List<PaymentTransactionLog> = listOf(
        PaymentTransactionLog(
            id = "demo_plog_1",
            orderId = "demo_ord_1001",
            customerAuthUid = "demo_uid_cust_1",
            customerName = "Aarav Sharma",
            vendorId = "demo_ven_1",
            vendorName = "Spice Garden Kitchen",
            gateway = PaymentGatewayProvider.RAZORPAY.code,
            mode = GatewayEnvironmentMode.SANDBOX.code,
            paymentMethod = GatewayPaymentMethod.UPI.code,
            status = "CAPTURED",
            amount = 473.4,
            currency = "INR",
            gatewayOrderId = "order_RzpDemo1001",
            gatewayPaymentId = "pay_RzpDemo9981",
            signatureVerified = true,
            webhookEvent = "payment.captured",
            createdAt = tsAgo(52),
            updatedAt = tsAgo(51)
        ),
        PaymentTransactionLog(
            id = "demo_plog_2",
            orderId = "demo_ord_1002",
            customerAuthUid = "demo_uid_cust_2",
            customerName = "Priya Nair",
            vendorId = "demo_ven_3",
            vendorName = "FreshMart Express Grocery",
            gateway = PaymentGatewayProvider.PAYTM.code,
            mode = GatewayEnvironmentMode.SANDBOX.code,
            paymentMethod = GatewayPaymentMethod.CARD.code,
            status = "CAPTURED",
            amount = 338.0,
            currency = "INR",
            gatewayOrderId = "EMK_DEMO_1002",
            gatewayPaymentId = "2026120511121280011016891",
            signatureVerified = true,
            webhookEvent = "TXN_SUCCESS",
            createdAt = tsAgo(24),
            updatedAt = tsAgo(23)
        ),
        PaymentTransactionLog(
            id = "demo_plog_3",
            orderId = "demo_ord_1003",
            customerAuthUid = "demo_uid_cust_1",
            customerName = "Aarav Sharma",
            vendorId = "demo_ven_2",
            vendorName = "Udupi Sagar Pure Veg",
            gateway = PaymentGatewayProvider.RAZORPAY.code,
            mode = GatewayEnvironmentMode.SANDBOX.code,
            paymentMethod = GatewayPaymentMethod.NETBANKING.code,
            status = "FAILED",
            amount = 310.0,
            currency = "INR",
            gatewayOrderId = "order_RzpDemo1003",
            gatewayPaymentId = "",
            signatureVerified = false,
            failureReason = "Bank 3DS authentication timed out — customer retried via Paytm",
            webhookEvent = "payment.failed",
            createdAt = tsAgo(95),
            updatedAt = tsAgo(94)
        ),
        PaymentTransactionLog(
            id = "demo_plog_4",
            orderId = "demo_ord_1004",
            customerAuthUid = "demo_uid_cust_2",
            customerName = "Priya Nair",
            vendorId = "demo_ven_1",
            vendorName = "Spice Garden Kitchen",
            gateway = PaymentGatewayProvider.PAYTM.code,
            mode = GatewayEnvironmentMode.SANDBOX.code,
            paymentMethod = GatewayPaymentMethod.WALLET.code,
            status = "REFUNDED",
            amount = 299.0,
            currency = "INR",
            gatewayOrderId = "EMK_DEMO_1004",
            gatewayPaymentId = "2026120411121280011014402",
            signatureVerified = true,
            webhookEvent = "REFUND_SUCCESS",
            refundId = "rfnd_ptm_demo_402",
            refundAmount = 299.0,
            refundReason = "Item out of stock — full instant refund",
            createdAt = tsAgo(320),
            updatedAt = tsAgo(305)
        )
    )

    private fun seedCancellationLogs(): Map<String, List<CancellationLog>> = mapOf(
        "demo_acc_cust_2" to listOf(
            CancellationLog(
                id = "demo_clg_1",
                accountId = "demo_acc_cust_2",
                userAuthUid = "demo_uid_cust_2",
                orderId = "demo_ord_901",
                vendorName = "Spice Garden Kitchen",
                orderTotal = 345.0,
                orderStatusAtCancel = "preparing",
                reason = "Changed my mind",
                cancellationFeeAmount = 65.0,
                suspiciousAlertSent = true,
                orderCreatedAt = tsAgo(18),
                timestamp = tsAgo(12)
            ),
            CancellationLog(
                id = "demo_clg_2",
                accountId = "demo_acc_cust_2",
                userAuthUid = "demo_uid_cust_2",
                orderId = "demo_ord_902",
                vendorName = "Udupi Sagar Pure Veg",
                orderTotal = 260.0,
                orderStatusAtCancel = "pending",
                reason = "Ordered by mistake",
                cancellationFeeAmount = 0.0,
                suspiciousAlertSent = false,
                orderCreatedAt = tsAgo(25),
                timestamp = tsAgo(20)
            ),
            CancellationLog(
                id = "demo_clg_3",
                accountId = "demo_acc_cust_2",
                userAuthUid = "demo_uid_cust_2",
                orderId = "demo_ord_903",
                vendorName = "Fresh Sabzi Mandi",
                orderTotal = 190.0,
                orderStatusAtCancel = "accepted",
                reason = "Delivery taking too long",
                cancellationFeeAmount = 20.0,
                suspiciousAlertSent = true,
                orderCreatedAt = tsAgo(260),
                timestamp = tsAgo(245)
            )
        )
    )

    fun saveCancellationFeePolicy(policy: CancellationFeePolicy) {
        cancellationFeePolicy.value = policy
        markScopeEdited(SCOPE_CANCELLATION_POLICY)
        logAdminAction(
            actionType = "CANCELLATION_POLICY_UPDATED",
            entityId = "cancellation_policy",
            summary = "Updated cancellation fee policy (enabled=${policy.enabled}, prep=${policy.afterPreparingPercent}%, cap=₹${policy.maxPenaltyCap})"
        )
    }

    fun resetUserCancellationWarnings(account: Account) {
        accounts.update { list ->
            list.map {
                if (it.id == account.id) {
                    it.copy(
                        cancellationCount24h = 0,
                        blockedUntil = null,
                        isFlagged = false,
                        blocked = false,
                        pendingCancellationFee = 0.0,
                        updatedAt = Timestamp.now()
                    )
                } else it
            }
        }
        markScopeEdited(SCOPE_ACCOUNTS)
        logAdminAction(
            actionType = "ABUSE_RESET_UNBLOCK",
            entityId = account.id,
            summary = "Reset warnings, waived pending fees & unblocked ${account.fullName} (@${account.username})"
        )
    }

    fun waiveUserCancellationFee(account: Account) {
        accounts.update { list ->
            list.map {
                if (it.id == account.id) {
                    it.copy(pendingCancellationFee = 0.0, updatedAt = Timestamp.now())
                } else it
            }
        }
        markScopeEdited(SCOPE_ACCOUNTS)
        logAdminAction(
            actionType = "ABUSE_WAIVE_CANCELLATION_FEE",
            entityId = account.id,
            summary = "Waived pending cancellation fee for ${account.fullName} (@${account.username})"
        )
    }

    fun reEnableUserCod(account: Account) {
        accounts.update { list ->
            list.map {
                if (it.id == account.id) {
                    it.copy(codDisabled = false, updatedAt = Timestamp.now())
                } else it
            }
        }
        markScopeEdited(SCOPE_ACCOUNTS)
        logAdminAction(
            actionType = "ABUSE_REENABLE_COD",
            entityId = account.id,
            summary = "Re-enabled COD for ${account.fullName} (@${account.username})"
        )
    }

    fun permanentlySuspendUser(account: Account) {
        accounts.update { list ->
            list.map {
                if (it.id == account.id) {
                    it.copy(blocked = true, isFlagged = true, codDisabled = true, updatedAt = Timestamp.now())
                } else it
            }
        }
        markScopeEdited(SCOPE_ACCOUNTS)
        logAdminAction(
            actionType = "ABUSE_PERMANENT_SUSPEND",
            entityId = account.id,
            summary = "Permanently suspended ${account.fullName} (@${account.username})"
        )
    }
}
