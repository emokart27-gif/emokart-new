package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.Exclude
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole(val label: String) {
    CUSTOMER("Customer"),
    VENDOR("Vendor Partner"),
    PARTNER("Delivery Partner"),
    ADMIN("Admin");

    companion object {
        fun fromRaw(raw: String): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOMER
    }
}

enum class StoreCategory(val label: String) {
    FOOD("Food"),
    BAKERY("Bakery"),
    GROCERY("Grocery"),
    VEGETABLES("Vegetables");

    companion object {
        fun fromRaw(raw: String): StoreCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: FOOD
    }
}

enum class VendorDietaryType(val label: String) {
    PURE_VEG("Pure Veg"),
    VEG("Veg"),
    NON_VEG("Non-Veg"),
    BOTH("Both");

    fun isVegetarianStore(): Boolean = this == PURE_VEG || this == VEG

    fun isNonVegetarianStore(): Boolean = this == NON_VEG

    companion object {
        fun fromRaw(raw: String?): VendorDietaryType {
            val norm = raw?.trim()?.uppercase()?.replace('-', '_')?.replace(' ', '_') ?: return BOTH
            return when (norm) {
                "PURE_VEG", "PUREVEG" -> PURE_VEG
                "VEG", "VEGETARIAN" -> VEG
                "NON_VEG", "NONVEG", "NON_VEGETARIAN" -> NON_VEG
                "BOTH", "VEG_AND_NON_VEG", "ALL" -> BOTH
                else -> entries.firstOrNull { it.name.equals(norm, ignoreCase = true) } ?: BOTH
            }
        }
    }
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PLACED("Placed", 0),
    ACCEPTED("Accepted", 1),
    PREPARING("Preparing", 2),
    READY_FOR_PICKUP("Ready for Pickup", 3),
    DRIVER_ASSIGNED("Rider Assigned", 4),
    REACHED_SHOP("At Shop", 5),
    PICKED_UP("Picked Up", 6),
    OUT_FOR_DELIVERY("Out for Delivery", 7),
    DELIVERED("Delivered", 8),
    PAYMENT_PENDING("Payment Pending", -3),
    CANCELLED("Cancelled", -1),
    REFUNDED("Refunded", -2);

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PLACED
    }
}

enum class ProductSortOption(val label: String) {
    RECOMMENDED("Recommended"),
    RATING_HIGH_TO_LOW("Top Rated"),
    PRICE_LOW_TO_HIGH("Price: Low-High"),
    PRICE_HIGH_TO_LOW("Price: High-Low"),
    DISCOUNT_HIGH_TO_LOW("Best Discounts"),
    FASTEST_PREP("Fastest Prep");

    companion object {
        fun fromRaw(raw: String?): ProductSortOption =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: RECOMMENDED
    }
}

@Keep
@IgnoreExtraProperties
data class Account(
    @DocumentId val id: String = "",
    val authUid: String = "",
    val username: String = "",
    val fullName: String = "",
    val phone: String = "",
    val whatsappNumber: String? = null,
    val whatsappVerified: Boolean = false,
    val email: String? = null,
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val role: String = "CUSTOMER",
    val pinCode: String = "",
    val address: String? = null,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val approved: Boolean = false,
    val blocked: Boolean = false,
    val online: Boolean? = null,
    val deletionRequested: Boolean? = null,
    val acceptedLegal: Boolean = true,
    val walletBalance: Double = 0.0,
    val referralCode: String = "",
    val referredBy: String? = null,
    val vehicleType: String? = null,
    val vehicleNumber: String? = null,
    val partnerCommissionRate: Double = 0.0,
    val codFloatBalance: Double = 0.0,
    val photoData: String? = null,
    val kycIdVerified: Boolean = false,
    val kycLicenseVerified: Boolean = false,
    val kycBankVerified: Boolean = false,
    val payoutUpiOrBank: String? = null,
    val preferredZonePin: String? = null,
    val shiftPreference: String? = null,
    val preferredNavApp: String? = null,
    val notificationsEnabled: Boolean = true,
    val emergencyContact: String? = null,
    val rating: Double = 4.8,
    val ratingCount: Int = 0,
    val totalDeliveries: Int = 0,
    val acceptanceRate: Double = 98.0,
    val onTimeRate: Double = 96.0,
    val preferredLanguage: String = "en",
    val cancellationCount24h: Int = 0,
    val lastCancellationAt: Timestamp? = null,
    val blockedUntil: Timestamp? = null,
    val codDisabled: Boolean = false,
    @get:PropertyName("isFlagged")
    @PropertyName("isFlagged")
    val isFlagged: Boolean = false,
    val pendingCancellationFee: Double = 0.0,
    val lastFeeSettledOrderId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun isTemporarilyBlocked(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val untilMs = blockedUntil?.toDate()?.time ?: return false
        return untilMs > nowMillis
    }

    fun isFlaggedOrBlocked(nowMillis: Long = System.currentTimeMillis()): Boolean =
        isFlagged || codDisabled || isTemporarilyBlocked(nowMillis) || pendingCancellationFee > 0.0
}

@Keep
@IgnoreExtraProperties
data class Vendor(
    @DocumentId val id: String = "",
    val ownerAuthUid: String = "",
    val accountId: String = "",
    val shopName: String = "",
    val category: String = "FOOD",
    val categories: List<String> = emptyList(),
    val dietaryType: String = "BOTH",
    val pinCode: String = "400001",
    val servicePinCodes: List<String> = emptyList(),
    val locality: String = "",
    val latitude: Double = 19.0760,
    val longitude: Double = 72.8777,
    val rating: Double = 0.0,
    val ratingCount: Int = 0,
    val imageData: String? = null,
    val logoData: String? = null,
    val cuisineTags: List<String> = emptyList(),
    val fssaiLicenseNumber: String? = null,
    val fssaiVerified: Boolean = false,
    val complianceNotes: String? = null,
    val operatingHours: String = "09:00 AM - 11:00 PM",
    val autoScheduleEnabled: Boolean = false,
    val openingTimeMinutes: Int = VendorScheduleUtils.DEFAULT_OPENING_MINUTES,
    val closingTimeMinutes: Int = VendorScheduleUtils.DEFAULT_CLOSING_MINUTES,
    val openDaysOfWeek: List<String> = VendorScheduleUtils.ALL_DAYS,
    val deliveryRadiusKm: Double = 8.0,
    val defaultPrepTimeMinutes: Int = 20,
    val ordersPaused: Boolean = false,
    val pauseReason: String? = null,
    val vendorStatus: String = "",
    val rejectionReason: String? = null,
    val adminStatusOverride: String = "NONE",
    val requireMenuApproval: Boolean = true,
    val approved: Boolean = false,
    val active: Boolean = true,
    val blocked: Boolean = false,
    val commissionRate: Double = 12.0,
    val useGlobalCommission: Boolean = true,
    val commissionModel: String = "PERCENTAGE",
    val flatCommissionFee: Double = 0.0,
    val calculationBase: String = "SUBTOTAL",
    val payoutCycle: String = "WEEKLY",
    val minPayoutThreshold: Double = 200.0,
    val commissionEffectiveFromMillis: Long? = null,
    val commissionEffectiveToMillis: Long? = null,
    val payoutUpiOrBank: String? = null,
    val minOrderAmount: Double = 0.0,
    val packagingFee: Double = 0.0,
    val merchantTier: String = "STANDARD",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Exclude
    fun effectiveCategories(): List<String> =
        (if (categories.isNotEmpty()) categories else listOf(category))
            .map { it.trim().uppercase() }
            .filter { it.isNotBlank() }
            .distinct()

    @Exclude
    fun effectiveServicePinCodes(): List<String> =
        VendorDeliveryPinUtils.mergeDeliveryPins(pinCode, servicePinCodes)

    @Exclude
    fun deliversToPin(customerPin: String): Boolean {
        val clean = customerPin.trim()
        if (clean.length != 6 || !clean.all(Char::isDigit)) return false
        return clean in effectiveServicePinCodes()
    }

    @Exclude
    fun isVegetarianStore(): Boolean =
        VendorDietaryType.fromRaw(dietaryType).isVegetarianStore()

    @Exclude
    fun isNonVegetarianStore(): Boolean =
        VendorDietaryType.fromRaw(dietaryType).isNonVegetarianStore()

    @Exclude
    fun servesNonVeg(hasNonVegProducts: Boolean = false): Boolean = when (VendorDietaryType.fromRaw(dietaryType)) {
        VendorDietaryType.NON_VEG -> true
        VendorDietaryType.PURE_VEG, VendorDietaryType.VEG -> false
        VendorDietaryType.BOTH -> hasNonVegProducts
    }

    @Exclude
    fun matchesDietaryMode(
        vegEnabled: Boolean,
        nonVegEnabled: Boolean,
        hasNonVegProducts: Boolean = false
    ): Boolean = when {
        vegEnabled && nonVegEnabled -> true
        vegEnabled && !nonVegEnabled -> isVegetarianStore()
        !vegEnabled && nonVegEnabled -> servesNonVeg(hasNonVegProducts)
        else -> false
    }

    @Exclude
    fun effectiveLifecycleStatus(): String = when (vendorStatus.trim().uppercase()) {
        "PENDING_APPROVAL", "ACTIVE", "SUSPENDED", "REJECTED" -> vendorStatus.trim().uppercase()
        else -> when {
            blocked -> "SUSPENDED"
            approved -> "ACTIVE"
            else -> "PENDING_APPROVAL"
        }
    }

    @Exclude
    fun isAdminOverrideLocked(): Boolean = false

    @Exclude
    fun effectiveOpenDays(): List<String> =
        if (autoScheduleEnabled) {
            VendorScheduleUtils.normalizeOpenDays(openDaysOfWeek, allowEmpty = true)
        } else {
            VendorScheduleUtils.normalizeOpenDays(openDaysOfWeek, allowEmpty = false)
        }

    @Exclude
    fun effectiveOperatingHoursLabel(): String =
        if (autoScheduleEnabled) {
            VendorScheduleUtils.formatOperatingHoursSummary(
                openingMinutes = openingTimeMinutes,
                closingMinutes = closingTimeMinutes,
                openDays = effectiveOpenDays()
            )
        } else {
            operatingHours.ifBlank {
                VendorScheduleUtils.formatDailyHoursRange(openingTimeMinutes, closingTimeMinutes)
            }
        }

    @Exclude
    fun isOpenByAutoSchedule(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!autoScheduleEnabled) return true
        return VendorScheduleUtils.isWithinSchedule(
            openingMinutes = openingTimeMinutes,
            closingMinutes = closingTimeMinutes,
            openDays = effectiveOpenDays(),
            nowMillis = nowMillis
        )
    }

    @Exclude
    fun isEffectivelyOpen(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (effectiveLifecycleStatus() != "ACTIVE" || blocked || !approved) return false
        return active && !ordersPaused && isOpenByAutoSchedule(nowMillis)
    }

    @Exclude
    fun storeAvailabilityLabel(nowMillis: Long = System.currentTimeMillis()): String = when {
        effectiveLifecycleStatus() == "SUSPENDED" || blocked -> "Suspended by Admin"
        effectiveLifecycleStatus() == "REJECTED" -> "Application Rejected"
        effectiveLifecycleStatus() == "PENDING_APPROVAL" || !approved -> "Pending Approval"
        !active -> "Closed"
        ordersPaused -> "Orders Paused (Rush Hour)"
        autoScheduleEnabled && !isOpenByAutoSchedule(nowMillis) -> {
            val next = VendorScheduleUtils.nextTransitionLabel(
                openingMinutes = openingTimeMinutes,
                closingMinutes = closingTimeMinutes,
                openDays = effectiveOpenDays(),
                nowMillis = nowMillis
            )
            if (VendorScheduleUtils.isWeeklyOffToday(effectiveOpenDays(), nowMillis)) {
                "Weekly Off • $next"
            } else {
                "Closed • $next"
            }
        }
        autoScheduleEnabled -> "Open (Auto Schedule)"
        else -> "Open & Accepting Orders"
    }
}

@Keep
@IgnoreExtraProperties
data class ProductAddon(
    val name: String = "",
    val price: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "name" to name.trim(),
        "price" to (kotlin.math.round(price.coerceAtLeast(0.0) * 100.0) / 100.0)
    )
}

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val ownerAuthUid: String = "",
    val name: String = "",
    val category: String = "FOOD",
    val subCategory: String? = null,
    val foodType: String = "VEG",
    val description: String? = null,
    val price: Double = 0.0,
    val mrpPrice: Double? = null,
    val discountPercent: Int? = null,
    val offerTag: String? = null,
    val stockQty: Int? = null,
    val unit: String = "1 pack",
    val imageData: String? = null,
    val addons: List<Map<String, Any>> = emptyList(),
    val pendingMenuReview: Boolean = false,
    val pendingPrice: Double? = null,
    val pendingName: String? = null,
    val pendingChangeSummary: String? = null,
    val approved: Boolean = false,
    val available: Boolean = true,
    val rating: Double = 0.0,
    val ratingCount: Int = 0,
    val pinCodes: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @Exclude
    fun parsedAddons(): List<ProductAddon> = addons.mapNotNull { m ->
        val n = (m["name"] as? String)?.trim().orEmpty()
        if (n.isBlank()) null
        else ProductAddon(
            name = n,
            price = ((m["price"] as? Number)?.toDouble() ?: 0.0).coerceAtLeast(0.0)
        )
    }

    @Exclude
    fun isNonVegItem(): Boolean {
        val norm = foodType.trim().uppercase().replace('-', '_').replace(' ', '_')
        return norm == "NON_VEG" || norm == "NONVEG"
    }

    @Exclude
    fun effectiveDiscountPercent(): Int {
        val explicit = discountPercent?.takeIf { it in 1..95 }
        if (explicit != null) return explicit
        val mrp = mrpPrice ?: return 0
        if (mrp <= price || mrp <= 0.0) return 0
        return kotlin.math.round(((mrp - price) / mrp) * 100.0).toInt().coerceIn(0, 95)
    }
}

@Keep
@IgnoreExtraProperties
data class CatalogCategory(
    @DocumentId val id: String = "",
    val code: String = "",
    val name: String = "",
    val slug: String = "",
    val description: String? = null,
    val iconName: String = "Storefront",
    val imageUrl: String? = null,
    val imageData: String? = null,
    val active: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CatalogSubCategory(
    @DocumentId val id: String = "",
    val categoryId: String = "",
    val categoryCode: String = "",
    val categoryName: String = "",
    val name: String = "",
    val slug: String = "",
    val description: String? = null,
    val iconName: String = "Category",
    val imageUrl: String? = null,
    val imageData: String? = null,
    val active: Boolean = true,
    val sortOrder: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppBanner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String? = null,
    val badgeText: String? = null,
    val targetCategoryCode: String? = null,
    val imageData: String? = null,
    val active: Boolean = true,
    val sortOrder: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class BannerScrollMode(val code: String, val label: String, val description: String) {
    AUTO_SLIDE(
        code = "AUTO_SLIDE",
        label = "Auto Slide (Horizontal)",
        description = "Slides banners horizontally one by one automatically"
    ),
    CONTINUOUS_MARQUEE(
        code = "CONTINUOUS_MARQUEE",
        label = "Continuous Running Ticker",
        description = "Continuously glides banners in a smooth endless ticker"
    ),
    FADE_TRANSITION(
        code = "FADE_TRANSITION",
        label = "Smooth Crossfade",
        description = "Fades smoothly from one banner to the next automatically"
    ),
    VERTICAL_SLIDE(
        code = "VERTICAL_SLIDE",
        label = "Vertical Auto-Scroll",
        description = "Scrolls banners vertically up one by one automatically"
    ),
    MANUAL_ONLY(
        code = "MANUAL_ONLY",
        label = "Manual Swipe Only",
        description = "No automatic movement — customers swipe manually"
    );

    companion object {
        val allowedCodes: Set<String> = entries.map { it.code }.toSet()

        fun fromCode(raw: String?): BannerScrollMode =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: AUTO_SLIDE
    }
}

@Keep
@IgnoreExtraProperties
data class BannerDisplaySettings(
    val scrollMode: String = BannerScrollMode.AUTO_SLIDE.code,
    val autoPlayEnabled: Boolean = true,
    val intervalSeconds: Int = 4,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedScrollMode(): BannerScrollMode = BannerScrollMode.fromCode(scrollMode)

    fun effectiveIntervalSeconds(): Int = intervalSeconds.coerceIn(2, 15)

    fun effectiveIntervalMillis(): Long = effectiveIntervalSeconds() * 1000L

    fun isAutoRunning(): Boolean =
        autoPlayEnabled && resolvedScrollMode() != BannerScrollMode.MANUAL_ONLY
}

enum class Fast2SmsAuthMode(
    val code: String,
    val label: String,
    val description: String
) {
    SMART_OTP(
        code = "SMART_OTP",
        label = "Fast2SMS Smart OTP",
        description = "Recommended — Fast2SMS generates & verifies WhatsApp OTP via /dev/otp/send & /dev/otp/verify"
    ),
    WHATSAPP_TEMPLATE(
        code = "WHATSAPP_TEMPLATE",
        label = "WhatsApp Template API",
        description = "Sends 6-digit OTP via Fast2SMS /dev/whatsapp using your approved Message ID & Phone Number ID"
    ),
    META_CLOUD(
        code = "META_CLOUD",
        label = "Meta Cloud Pass-Through",
        description = "Uses Fast2SMS Meta Graph API pass-through for approved WhatsApp Authentication templates"
    );

    companion object {
        val allowedCodes: Set<String> = entries.map { it.code }.toSet()

        fun fromCode(raw: String?): Fast2SmsAuthMode =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: SMART_OTP
    }
}

@Keep
@IgnoreExtraProperties
data class WhatsAppAuthConfig(
    val enabled: Boolean = true,
    val requireOnRegistration: Boolean = false,
    val apiMode: String = Fast2SmsAuthMode.SMART_OTP.code,
    val otpTemplateId: String = "7c5892e262",
    val smartOtpVariablesValues: String = "",
    val whatsappMessageId: String = "",
    val whatsappPhoneNumberId: String = "",
    val metaTemplateName: String = "",
    val metaLanguageCode: String = "en_US",
    val metaApiVersion: String = "v24.0",
    val otpLength: Int = 6,
    val otpExpiryMinutes: Int = 15,
    val resendCooldownSeconds: Int = 30,
    val backendProxyBaseUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun resolvedMode(): Fast2SmsAuthMode = Fast2SmsAuthMode.fromCode(apiMode)

    fun effectiveOtpLength(): Int = otpLength.coerceIn(4, 8)

    fun effectiveExpiryMinutes(): Int = otpExpiryMinutes.coerceIn(1, 15)

    fun effectiveCooldownSeconds(): Int = resendCooldownSeconds.coerceIn(15, 120)

    fun hasValidBackendProxy(): Boolean {
        val trimmed = backendProxyBaseUrl.trim()
        return trimmed.startsWith("https://", ignoreCase = true) && trimmed.length > 10
    }

    fun missingModeFieldHint(): String? = when (resolvedMode()) {
        Fast2SmsAuthMode.SMART_OTP ->
            if (otpTemplateId.trim().isBlank()) "Fast2SMS Smart OTP Template ID (otp_id) is required in Admin → Settings."
            else null
        Fast2SmsAuthMode.WHATSAPP_TEMPLATE ->
            when {
                whatsappMessageId.trim().isBlank() -> "Fast2SMS WhatsApp Message ID (message_id) is required in Admin → Settings."
                whatsappPhoneNumberId.trim().isBlank() -> "WhatsApp Phone Number ID (phone_number_id) is required in Admin → Settings."
                else -> null
            }
        Fast2SmsAuthMode.META_CLOUD ->
            when {
                whatsappPhoneNumberId.trim().isBlank() -> "WhatsApp Phone Number ID is required in Admin → Settings."
                metaTemplateName.trim().isBlank() -> "Meta Authentication Template Name is required in Admin → Settings."
                else -> null
            }
    }
}

data class CartItem(
    val product: Product,
    val quantity: Int
)

@Keep
@IgnoreExtraProperties
data class OrderItemMap(
    val productId: String = "",
    val name: String = "",
    val qty: Int = 1,
    val price: Double = 0.0
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "name" to name,
        "qty" to qty,
        "price" to price
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val customerAuthUid: String = "",
    val customerAccountId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val deliveryAddress: String = "",
    val pinCode: String = "",
    val customerLat: Double = 19.0760,
    val customerLng: Double = 72.8777,
    val vendorId: String = "",
    val vendorOwnerAuthUid: String = "",
    val vendorName: String = "",
    val vendorLat: Double = 19.0760,
    val vendorLng: Double = 72.8777,
    val partnerAuthUid: String = "",
    val partnerAccountId: String = "",
    val partnerName: String = "",
    val partnerLat: Double = 19.0760,
    val partnerLng: Double = 72.8777,
    val items: List<Map<String, Any>> = emptyList(),
    val subtotal: Double = 0.0,
    val deliveryFee: Double = 0.0,
    val tipAmount: Double = 0.0,
    val discountAmount: Double = 0.0,
    val appliedCouponCode: String? = null,
    val appliedCouponId: String? = null,
    val couponDiscountAmount: Double = 0.0,
    val walletDiscountAmount: Double = 0.0,
    val totalAmount: Double = 0.0,
    val commissionPercent: Double = 12.0,
    val commissionAmount: Double = 0.0,
    val vendorNetAmount: Double = 0.0,
    val vendorCommissionModel: String = "PERCENTAGE",
    val vendorFlatCommissionFee: Double = 0.0,
    val vendorCalculationBase: String = "SUBTOTAL",
    val vendorUsedCustomOverride: Boolean = false,
    val vendorRefundAmount: Double = 0.0,
    val partnerCommissionPercent: Double = 0.0,
    val partnerCommissionAmount: Double = 0.0,
    val partnerPayoutAmount: Double = 0.0,
    val paymentMethod: String = "ONLINE",
    val distanceKm: Double = 0.0,
    val platformFee: Double = 0.0,
    val packagingFee: Double = 0.0,
    val orderGstPercent: Double = 0.0,
    val orderGstAmount: Double = 0.0,
    val surgeMultiplier: Double = 1.0,
    val waitingPay: Double = 0.0,
    val gstAmount: Double = 0.0,
    val tcsAmount: Double = 0.0,
    val vendorTdsAmount: Double = 0.0,
    val riderTdsAmount: Double = 0.0,
    val promoPlatformShare: Double = 0.0,
    val promoVendorShare: Double = 0.0,
    val platformNetRevenue: Double = 0.0,
    val partnerBasePay: Double = 0.0,
    val partnerDistancePay: Double = 0.0,
    val partnerBillableKm: Double = 0.0,
    val partnerIncentiveAmount: Double = 0.0,
    val partnerSurgeBonusAmount: Double = 0.0,
    val partnerExtrasAmount: Double = 0.0,
    val partnerCommissionType: String = "PERCENTAGE",
    val partnerGrossPay: Double = 0.0,
    val partnerWaitingMinutes: Int = 0,
    val partnerPayoutSnapshot: PartnerPayoutSnapshot? = null,
    val codCollected: Boolean = false,
    val deliveryOtp: String = "",
    val otpVerified: Boolean = false,
    val offeredPartnerAuthUid: String = "",
    val offeredPartnerAccountId: String = "",
    val offerExpiresAtMillis: Long = 0L,
    val declinedPartnerUids: List<String> = emptyList(),
    val lastDeclineReason: String? = null,
    val upiTransactionRef: String? = null,
    val paymentGateway: String? = null, // RAZORPAY, PAYTM, UPI_DIRECT, COD
    val paymentSubMethod: String? = null, // UPI, CARD, NETBANKING, WALLET, COD
    val gatewayMode: String? = null, // SANDBOX, LIVE
    val gatewayOrderId: String? = null,
    val gatewayPaymentId: String? = null,
    val paymentFailureReason: String? = null,
    val refundId: String? = null,
    val refundAmount: Double = 0.0,
    val refundStatus: String? = null, // NONE, INITIATED, PROCESSED, FAILED
    val paymentStatus: String = "PAID",
    val status: String = "PLACED",
    val prepTimeMinutes: Int? = null,
    val acceptedAtMillis: Long? = null,
    val readyAtMillis: Long? = null,
    val refundReason: String? = null,
    val cancellationFeeAmount: Double = 0.0,
    val previousCancellationFeeDue: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedItems(): List<OrderItemMap> = items.map { map ->
        OrderItemMap(
            productId = map["productId"] as? String ?: "",
            name = map["name"] as? String ?: "Item",
            qty = (map["qty"] as? Number)?.toInt() ?: 1,
            price = (map["price"] as? Number)?.toDouble() ?: 0.0
        )
    }
}

@Keep
@IgnoreExtraProperties
data class PartnerPresence(
    @DocumentId val id: String = "",
    val accountId: String = "",
    val authUid: String = "",
    val fullName: String = "",
    val phone: String = "",
    val vehicleType: String = "Bike",
    val vehicleNumber: String = "",
    val pinCode: String = "400001",
    val preferredZonePin: String = "400001",
    val latitude: Double = 18.9388,
    val longitude: Double = 72.8354,
    val online: Boolean = false,
    val approved: Boolean = false,
    val blocked: Boolean = false,
    val codFloatBalance: Double = 0.0,
    val rating: Double = 4.8,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class OrderChatChannel(
    val code: String,
    val roleA: String,
    val roleB: String
) {
    CUSTOMER_VENDOR("CUSTOMER_VENDOR", "CUSTOMER", "VENDOR"),
    CUSTOMER_PARTNER("CUSTOMER_PARTNER", "CUSTOMER", "PARTNER"),
    CUSTOMER_ADMIN("CUSTOMER_ADMIN", "CUSTOMER", "ADMIN"),
    VENDOR_ADMIN("VENDOR_ADMIN", "VENDOR", "ADMIN"),
    PARTNER_ADMIN("PARTNER_ADMIN", "PARTNER", "ADMIN");

    fun allowsRole(role: String): Boolean {
        val norm = role.trim().uppercase()
        return norm == roleA || norm == roleB
    }

    fun counterpartyRoleFor(viewerRole: String): String {
        val norm = viewerRole.trim().uppercase()
        return if (norm == roleA) roleB else roleA
    }

    fun counterpartyLabelFor(viewerRole: String): String = when (counterpartyRoleFor(viewerRole)) {
        "CUSTOMER" -> "Customer"
        "VENDOR" -> "Vendor"
        "PARTNER" -> "Rider Partner"
        "ADMIN" -> "Admin"
        else -> "Support"
    }

    companion object {
        fun fromRaw(raw: String?): OrderChatChannel =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: CUSTOMER_VENDOR

        /**
         * Strict post-order role chat matrix:
         * - Customer -> Vendor, Rider Partner, Admin
         * - Vendor -> Customer, Admin
         * - Rider Partner -> Customer, Admin
         * - Admin -> Customer, Vendor, Rider Partner
         */
        fun allowedChannelsForRole(role: String): List<OrderChatChannel> = when (role.trim().uppercase()) {
            "CUSTOMER" -> listOf(CUSTOMER_VENDOR, CUSTOMER_PARTNER, CUSTOMER_ADMIN)
            "VENDOR" -> listOf(CUSTOMER_VENDOR, VENDOR_ADMIN)
            "PARTNER" -> listOf(CUSTOMER_PARTNER, PARTNER_ADMIN)
            "ADMIN" -> listOf(CUSTOMER_ADMIN, VENDOR_ADMIN, PARTNER_ADMIN)
            else -> emptyList()
        }

        val ACTIVE_CHAT_ORDER_STATUSES: Set<String> = setOf(
            "PLACED",
            "ACCEPTED",
            "PREPARING",
            "READY_FOR_PICKUP",
            "DRIVER_ASSIGNED",
            "REACHED_SHOP",
            "PICKED_UP",
            "OUT_FOR_DELIVERY"
        )

        fun isActiveOrderStatusForChat(status: String?): Boolean =
            status?.trim()?.uppercase() in ACTIVE_CHAT_ORDER_STATUSES

        /**
         * Live order chat is strictly available ONLY while an order is active.
         * Disallowed before an order is placed (null / blank id / PAYMENT_PENDING),
         * for cancelled orders (CANCELLED), and for completed/refunded orders (DELIVERED / COMPLETED / REFUNDED).
         */
        fun isOrderEligibleForFreeChat(order: Order?): Boolean =
            order != null && order.id.isNotBlank() && isActiveOrderStatusForChat(order.status)

        fun ineligibleReasonFor(order: Order?): String = when (order?.status?.trim()?.uppercase()) {
            null, "", "PAYMENT_PENDING" -> "Live chat is available only for active placed orders."
            "CANCELLED" -> "Live chat is closed for cancelled orders."
            "DELIVERED", "COMPLETED" -> "Live chat is closed for completed orders."
            "REFUNDED" -> "Live chat is closed for refunded orders."
            else -> "Live chat is only available for active orders."
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val channel: String = OrderChatChannel.CUSTOMER_VENDOR.code,
    val participantAuthUids: List<String> = emptyList(),
    val senderAuthUid: String = "",
    val senderName: String = "",
    val senderRole: String = "CUSTOMER",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun resolvedChannel(): OrderChatChannel = OrderChatChannel.fromRaw(channel)
}

@Keep
@IgnoreExtraProperties
data class Rating(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val vendorId: String = "",
    val productId: String = "",
    val customerAuthUid: String = "",
    val customerName: String = "",
    val stars: Int = 5,
    val comment: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val userAuthUid: String = "",
    val accountId: String = "",
    val vendorId: String? = null,
    val orderId: String? = null,
    val type: String = "ORDER_PAYMENT",
    val amount: Double = 0.0,
    val direction: String = "DEBIT",
    val description: String = "",
    val status: String = "COMPLETED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class WithdrawalRequest(
    @DocumentId val id: String = "",
    val requesterAuthUid: String = "",
    val accountId: String = "",
    val requesterName: String = "",
    val role: String = "VENDOR",
    val amount: Double = 0.0,
    val upiOrBank: String = "",
    val status: String = "PENDING",
    val adminNote: String? = null,
    val idempotencyKey: String? = null,
    val settlementCycle: String? = null,
    val payoutReference: String? = null,
    val batchId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VendorCommissionConfig(
    val commissionModel: String = "PERCENTAGE", // PERCENTAGE, FLAT, HYBRID
    val defaultCommissionPercent: Double = 15.0,
    val defaultFlatFeePerOrder: Double = 0.0,
    val calculationBase: String = "SUBTOTAL", // SUBTOTAL, GROSS_ORDER_VALUE
    val payoutCycle: String = "WEEKLY", // DAILY, WEEKLY, BI_WEEKLY, MANUAL
    val minPayoutThreshold: Double = 200.0,
    val applyMode: String = "NEW_ONLY" // ALL_EXISTING, NEW_ONLY
)

@Keep
@IgnoreExtraProperties
data class CommissionAuditLog(
    @DocumentId val id: String = "",
    val actorAuthUid: String = "",
    val actorName: String = "Admin",
    val scope: String = "GLOBAL", // GLOBAL, VENDOR
    val vendorId: String? = null,
    val vendorName: String? = null,
    val previousSummary: String = "",
    val newSummary: String = "",
    val effectiveFromMillis: Long? = null,
    val effectiveToMillis: Long? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val actorAuthUid: String = "",
    val actorName: String = "Admin",
    val actionType: String = "VENDOR_UPDATED",
    val targetVendorId: String? = null,
    val targetVendorName: String? = null,
    val targetEntityId: String? = null,
    val summary: String = "",
    val details: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientAuthUid: String = "",
    val orderId: String = "",
    val title: String = "",
    val body: String = "",
    val type: String = "ORDER_UPDATE",
    val read: Boolean = false,
    val dismissed: Boolean = false,
    val collapseKey: String = "",
    val targetRole: String = "",
    val orderStatus: String = "",
    val expiresAtMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotificationState(
    @DocumentId val id: String = "",
    val lastSeenNotificationId: String = "",
    val lastReadAtMillis: Long = 0L,
    val lastSessionTimestampMillis: Long = 0L,
    val seenNotificationIds: List<String> = emptyList(),
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userAuthUid: String = "",
    val userName: String = "",
    val userRole: String = "CUSTOMER",
    val subject: String = "",
    val message: String = "",
    val adminReply: String? = null,
    val status: String = "OPEN",
    val orderId: String? = null,
    val ledgerEntryId: String? = null,
    val disputeType: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    @DocumentId val id: String = "",
    val referrerAccountId: String = "",
    val referrerAuthUid: String = "",
    val refereeAccountId: String = "",
    val refereeAuthUid: String = "",
    val refereeName: String = "",
    val codeUsed: String = "",
    val rewardAmount: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class LegalSettings(
    val termsAndConditions: String = DEFAULT_TERMS,
    val privacyPolicy: String = DEFAULT_PRIVACY,
    val refundRules: String = DEFAULT_REFUND
) {
    companion object {
        const val DEFAULT_TERMS =
            "Welcome to Aaharee India. By registering or ordering as a Customer, Vendor Partner, or Delivery Partner, you agree to provide accurate Indian mobile numbers, valid 6-digit PIN codes, and comply with applicable FSSAI food safety and local marketplace regulations. Vendors must maintain accurate menu pricing, packaging charges, hygiene standards, and honest dietary labels (Veg / Non-Veg). Delivery Partners must deliver orders safely and verify delivery OTPs accurately. Fraudulent cancellations or abuse may lead to COD restrictions or account suspension."
        const val DEFAULT_PRIVACY =
            "Aaharee Privacy Policy & Data Safety Disclosure:\n\n" +
                "1. Data We Collect: We collect only the information needed to fulfill orders—your name, mobile number, delivery address, 6-digit PIN code, order & billing history, and payment confirmation references.\n" +
                "2. Foreground Location Only: Optional GPS access is requested strictly while the app is in use (foreground only, never in the background) to discover nearby serviceable stores and estimate delivery distance. You may decline GPS and enter your 6-digit PIN code manually at any time.\n" +
                "3. Media & Notifications: Product and banner uploads use the zero-permission Android Photo Picker without requesting broad storage access. Order alert notifications are optional and controlled by system permissions.\n" +
                "4. Security & Zero Data Sale: All data is encrypted in transit via HTTPS/TLS and protected with strict role-based cloud access controls. We never sell personal data to third parties and do not run third-party advertising trackers.\n" +
                "5. Account Deletion & Retention: You can request permanent account deletion directly inside the app via Profile -> Delete Account. Upon deletion, personal profile details are removed, while statutory GST/tax invoices required under Indian law are retained only as legally mandated.\n" +
                "6. Privacy & Grievance Contact: For privacy requests, data access, or account deletion assistance, contact Aaharee Privacy Support at emokart27@gmail.com."
        const val DEFAULT_REFUND =
            "Orders cancelled before the Vendor marks status as Preparing qualify for a 100% instant wallet or original payment source refund. Orders cancelled after preparation starts may incur a transparent cancellation fee shown prior to confirmation. Damaged, spoiled, or missing food, grocery, bakery, or vegetable items reported within 2 hours of delivery via Help & Support are eligible for a verified full or partial refund."
    }
}

data class ReferEarnSettings(
    val referEnabled: Boolean = true,
    val referrerBonus: Double = 50.0,
    val refereeBonus: Double = 30.0
)

data class MapsConfigSettings(
    val googleMapsApiKey: String = "",
    val defaultCommissionPercent: Double = 12.0
)

data class DeliverySettings(
    val enableShopWiseMinOrder: Boolean = false,
    val globalMinOrderAmount: Double = 149.0,
    val freeDeliveryAmount: Double = 499.0,
    val baseDeliveryCharge: Double = 25.0,
    val perKmCharge: Double = 8.0,
    val deliveryRadiusKm: Double = 10.0,
    val platformFee: Double = 5.0,
    val defaultPackagingCharge: Double = 0.0,
    val orderGstPercent: Double = 0.0,
    val partnerDispatchRadiusKm: Double = 5.0,
    val offerTimeoutSeconds: Int = 30,
    val codEnabled: Boolean = true
) {
    companion object {
        fun resolveDefaultPaymentMethod(upiEnabled: Boolean, codEnabled: Boolean): String = when {
            upiEnabled -> "UPI"
            codEnabled -> "COD"
            else -> "ONLINE"
        }

        fun isPaymentMethodAllowed(method: String, upiEnabled: Boolean, codEnabled: Boolean): Boolean =
            when (method.trim().uppercase()) {
                "COD" -> codEnabled
                "UPI" -> upiEnabled
                "ONLINE" -> true
                else -> false
            }
    }
}

data class UpiConfigSettings(
    val upiEnabled: Boolean = false,
    val merchantUpiId: String = "",
    val merchantPayeeName: String = "Aaharee Marketplace",
    val merchantCode: String = "5411",
    val transactionNotePrefix: String = "Aaharee Order"
)

data class GooglePayConfigSettings(
    val googlePayEnabled: Boolean = true,
    val environment: String = "TEST", // TEST or PRODUCTION
    val merchantId: String = "",
    val merchantName: String = "Aaharee Marketplace",
    val merchantVpa: String = "",
    val gatewayName: String = "",
    val gatewayMerchantId: String = "",
    val merchantCategoryCode: String = "5411",
    val transactionNotePrefix: String = "Aaharee Order"
) {
    fun hasDirectGpayVpa(): Boolean = merchantVpa.trim().isNotBlank()
    fun hasFutureApiIntegration(): Boolean =
        merchantId.trim().isNotBlank() || (gatewayName.trim().isNotBlank() && gatewayMerchantId.trim().isNotBlank())
    fun isReadyForCheckout(): Boolean = googlePayEnabled && hasDirectGpayVpa()
}

data class CommissionEngineSettings(
    val foodCommissionPercent: Double = 18.0,
    val bakeryCommissionPercent: Double = 16.0,
    val groceryCommissionPercent: Double = 10.0,
    val vegetablesCommissionPercent: Double = 8.0,
    val tieredVolumeDiscountPercent: Double = 2.0,
    val excludePackagingFromCommission: Boolean = true,
    val promoPlatformSharePercent: Double = 50.0,
    val riderBasePickupFee: Double = 20.0,
    val riderPerKmRate: Double = 8.0,
    val riderWaitingPayPerMin: Double = 1.5,
    val defaultSurgeMultiplier: Double = 1.0,
    val batchOrderBonus: Double = 15.0,
    val streakTargetOrders: Int = 15,
    val streakBonusAmount: Double = 200.0,
    val hourlyGuaranteeAmount: Double = 120.0,
    val tipPassThroughPercent: Double = 100.0,
    val codLimitAmount: Double = 5000.0,
    val gstOnCommissionPercent: Double = 18.0,
    val tcsPercent: Double = 1.0,
    val vendorTdsPercent: Double = 1.0,
    val riderTdsPercent: Double = 1.0,
    val vendorSettlementCycle: String = "WEEKLY",
    val partnerSettlementCycle: String = "DAILY"
)

data class PartnerPayoutSettings(
    val baseDeliveryAmount: Double = 20.0,
    val baseDistanceThresholdKm: Double = 2.0,
    val perKmRate: Double = 8.0,
    val incentivesEnabled: Boolean = true,
    val dailyTargetOrders: Int = 10,
    val dailyTargetBonus: Double = 150.0,
    val peakHourBonusEnabled: Boolean = false,
    val peakHourBonusAmount: Double = 20.0,
    val batchOrderBonus: Double = 15.0,
    val partnerCommissionEnabled: Boolean = true,
    val partnerCommissionType: String = "PERCENTAGE",
    val partnerCommissionValue: Double = 10.0,
    val surgeEnabled: Boolean = false,
    val surgeMultiplier: Double = 1.0,
    val rainSurgeFlatBonus: Double = 0.0,
    val waitingPayEnabled: Boolean = true,
    val waitingGraceMinutes: Int = 5,
    val waitingChargePerMin: Double = 1.5,
    val tipsPassThroughEnabled: Boolean = true,
    val tipPassThroughPercent: Double = 100.0
)

@Keep
@IgnoreExtraProperties
data class PartnerPayoutSnapshot(
    val baseDeliveryAmount: Double = 20.0,
    val baseDistanceThresholdKm: Double = 2.0,
    val perKmRate: Double = 8.0,
    val incentivesEnabled: Boolean = true,
    val dailyTargetOrders: Int = 10,
    val dailyTargetBonus: Double = 150.0,
    val peakHourBonusEnabled: Boolean = false,
    val peakHourBonusAmount: Double = 20.0,
    val partnerCommissionEnabled: Boolean = true,
    val partnerCommissionType: String = "PERCENTAGE",
    val partnerCommissionValue: Double = 10.0,
    val surgeEnabled: Boolean = false,
    val surgeMultiplier: Double = 1.0,
    val rainSurgeFlatBonus: Double = 0.0,
    val waitingPayEnabled: Boolean = true,
    val waitingGraceMinutes: Int = 5,
    val waitingChargePerMin: Double = 1.5,
    val tipsPassThroughEnabled: Boolean = true,
    val tipPassThroughPercent: Double = 100.0,
    val riderTdsPercent: Double = 1.0,
    val isPeakHour: Boolean = false,
    val capturedAtEpochMs: Long = 0L
) {
    fun toSettings(): PartnerPayoutSettings = PartnerPayoutSettings(
        baseDeliveryAmount = baseDeliveryAmount,
        baseDistanceThresholdKm = baseDistanceThresholdKm,
        perKmRate = perKmRate,
        incentivesEnabled = incentivesEnabled,
        dailyTargetOrders = dailyTargetOrders,
        dailyTargetBonus = dailyTargetBonus,
        peakHourBonusEnabled = peakHourBonusEnabled,
        peakHourBonusAmount = peakHourBonusAmount,
        partnerCommissionEnabled = partnerCommissionEnabled,
        partnerCommissionType = if (partnerCommissionType == "FLAT") "FLAT" else "PERCENTAGE",
        partnerCommissionValue = partnerCommissionValue,
        surgeEnabled = surgeEnabled,
        surgeMultiplier = surgeMultiplier,
        rainSurgeFlatBonus = rainSurgeFlatBonus,
        waitingPayEnabled = waitingPayEnabled,
        waitingGraceMinutes = waitingGraceMinutes,
        waitingChargePerMin = waitingChargePerMin,
        tipsPassThroughEnabled = tipsPassThroughEnabled,
        tipPassThroughPercent = tipPassThroughPercent
    )

    fun toMap(): Map<String, Any> = mapOf(
        "baseDeliveryAmount" to baseDeliveryAmount,
        "baseDistanceThresholdKm" to baseDistanceThresholdKm,
        "perKmRate" to perKmRate,
        "incentivesEnabled" to incentivesEnabled,
        "dailyTargetOrders" to dailyTargetOrders,
        "dailyTargetBonus" to dailyTargetBonus,
        "peakHourBonusEnabled" to peakHourBonusEnabled,
        "peakHourBonusAmount" to peakHourBonusAmount,
        "partnerCommissionEnabled" to partnerCommissionEnabled,
        "partnerCommissionType" to partnerCommissionType,
        "partnerCommissionValue" to partnerCommissionValue,
        "surgeEnabled" to surgeEnabled,
        "surgeMultiplier" to surgeMultiplier,
        "rainSurgeFlatBonus" to rainSurgeFlatBonus,
        "waitingPayEnabled" to waitingPayEnabled,
        "waitingGraceMinutes" to waitingGraceMinutes,
        "waitingChargePerMin" to waitingChargePerMin,
        "tipsPassThroughEnabled" to tipsPassThroughEnabled,
        "tipPassThroughPercent" to tipPassThroughPercent,
        "riderTdsPercent" to riderTdsPercent,
        "isPeakHour" to isPeakHour,
        "capturedAtEpochMs" to capturedAtEpochMs
    )
}

data class PartnerPayoutBreakdown(
    val totalDistanceKm: Double,
    val baseDistanceThresholdKm: Double,
    val billableDistanceKm: Double,
    val perKmRate: Double,
    val basePay: Double,
    val distancePay: Double,
    val peakHourBonus: Double,
    val dailyMilestoneBonus: Double,
    val incentivePay: Double,
    val surgePay: Double,
    val billableWaitingMinutes: Int,
    val waitingPay: Double,
    val tipPay: Double,
    val extrasBeforeTip: Double,
    val extrasTotal: Double,
    val grossBeforeTip: Double,
    val grossTotal: Double,
    val commissionType: String,
    val commissionValueApplied: Double,
    val commissionDeduction: Double,
    val tdsDeduction: Double,
    val netPayout: Double
)

object PartnerPayoutCalculator {
    fun round2(value: Double): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        return kotlin.math.round(value * 100.0) / 100.0
    }

    fun isPeakMealHour(hourOfDay24: Int): Boolean =
        hourOfDay24 in 12..14 || hourOfDay24 in 19..22

    fun snapshotFrom(
        settings: PartnerPayoutSettings,
        riderTdsPercent: Double,
        isPeakHour: Boolean = false,
        capturedAtEpochMs: Long = System.currentTimeMillis()
    ): PartnerPayoutSnapshot = PartnerPayoutSnapshot(
        baseDeliveryAmount = round2(settings.baseDeliveryAmount.coerceAtLeast(0.0)),
        baseDistanceThresholdKm = round2(settings.baseDistanceThresholdKm.coerceAtLeast(0.0)),
        perKmRate = round2(settings.perKmRate.coerceAtLeast(0.0)),
        incentivesEnabled = settings.incentivesEnabled,
        dailyTargetOrders = settings.dailyTargetOrders.coerceAtLeast(0),
        dailyTargetBonus = round2(settings.dailyTargetBonus.coerceAtLeast(0.0)),
        peakHourBonusEnabled = settings.peakHourBonusEnabled,
        peakHourBonusAmount = round2(settings.peakHourBonusAmount.coerceAtLeast(0.0)),
        partnerCommissionEnabled = settings.partnerCommissionEnabled,
        partnerCommissionType = if (settings.partnerCommissionType == "FLAT") "FLAT" else "PERCENTAGE",
        partnerCommissionValue = round2(settings.partnerCommissionValue.coerceAtLeast(0.0)),
        surgeEnabled = settings.surgeEnabled,
        surgeMultiplier = round2(settings.surgeMultiplier.coerceAtLeast(1.0)),
        rainSurgeFlatBonus = round2(settings.rainSurgeFlatBonus.coerceAtLeast(0.0)),
        waitingPayEnabled = settings.waitingPayEnabled,
        waitingGraceMinutes = settings.waitingGraceMinutes.coerceAtLeast(0),
        waitingChargePerMin = round2(settings.waitingChargePerMin.coerceAtLeast(0.0)),
        tipsPassThroughEnabled = settings.tipsPassThroughEnabled,
        tipPassThroughPercent = round2(settings.tipPassThroughPercent.coerceIn(0.0, 100.0)),
        riderTdsPercent = round2(riderTdsPercent.coerceIn(0.0, 20.0)),
        isPeakHour = isPeakHour,
        capturedAtEpochMs = capturedAtEpochMs
    )

    fun calculate(
        settings: PartnerPayoutSettings,
        distanceKmRaw: Double,
        waitingMinutesRaw: Int = 0,
        tipAmountRaw: Double = 0.0,
        completedOrdersCount: Int = 0,
        isPeakHour: Boolean = false,
        applyDailyBonusOverride: Boolean? = null,
        riderTdsPercent: Double = 0.0,
        partnerAccountCommissionPercent: Double? = null
    ): PartnerPayoutBreakdown {
        val totalDistKm = round2(distanceKmRaw.coerceAtLeast(0.0))
        val thresholdKm = round2(settings.baseDistanceThresholdKm.coerceAtLeast(0.0))
        val billableKm = round2((totalDistKm - thresholdKm).coerceAtLeast(0.0))
        val effectivePerKm = round2(settings.perKmRate.coerceAtLeast(0.0))

        val basePay = round2(settings.baseDeliveryAmount.coerceAtLeast(0.0))
        val distancePay = round2(billableKm * effectivePerKm)

        val peakBonus = if (settings.incentivesEnabled && settings.peakHourBonusEnabled && isPeakHour) {
            round2(settings.peakHourBonusAmount.coerceAtLeast(0.0))
        } else 0.0

        val qualifiesDaily = applyDailyBonusOverride ?: (
            settings.incentivesEnabled &&
                settings.dailyTargetOrders > 0 &&
                completedOrdersCount >= 0 &&
                (completedOrdersCount + 1) % settings.dailyTargetOrders == 0
            )
        val dailyMilestoneBonus = if (settings.incentivesEnabled && qualifiesDaily) {
            round2(settings.dailyTargetBonus.coerceAtLeast(0.0))
        } else 0.0
        val incentivePay = round2(peakBonus + dailyMilestoneBonus)

        val surgePay = if (settings.surgeEnabled) {
            val multBoost = ((basePay + distancePay) * (settings.surgeMultiplier.coerceAtLeast(1.0) - 1.0)).coerceAtLeast(0.0)
            round2(multBoost + settings.rainSurgeFlatBonus.coerceAtLeast(0.0))
        } else 0.0

        val graceMin = settings.waitingGraceMinutes.coerceAtLeast(0)
        val billableWait = (waitingMinutesRaw.coerceAtLeast(0) - graceMin).coerceAtLeast(0)
        val waitingPay = if (settings.waitingPayEnabled && billableWait > 0) {
            round2(billableWait * settings.waitingChargePerMin.coerceAtLeast(0.0))
        } else 0.0

        val tipPay = if (settings.tipsPassThroughEnabled) {
            round2(tipAmountRaw.coerceAtLeast(0.0) * (settings.tipPassThroughPercent.coerceIn(0.0, 100.0) / 100.0))
        } else 0.0

        val extrasBeforeTip = round2(surgePay + waitingPay)
        val extrasTotal = round2(extrasBeforeTip + tipPay)
        val grossBeforeTip = round2(basePay + distancePay + incentivePay + extrasBeforeTip)
        val grossTotal = round2(grossBeforeTip + tipPay)

        val commType: String
        val commAppliedVal: Double
        val rawCommissionDeduction: Double
        if (partnerAccountCommissionPercent != null && partnerAccountCommissionPercent > 0.0) {
            commType = "PERCENTAGE"
            commAppliedVal = round2(partnerAccountCommissionPercent.coerceIn(0.0, 60.0))
            rawCommissionDeduction = round2(grossBeforeTip * commAppliedVal / 100.0)
        } else if (!settings.partnerCommissionEnabled) {
            commType = if (settings.partnerCommissionType == "FLAT") "FLAT" else "PERCENTAGE"
            commAppliedVal = 0.0
            rawCommissionDeduction = 0.0
        } else if (settings.partnerCommissionType == "FLAT") {
            commType = "FLAT"
            commAppliedVal = round2(settings.partnerCommissionValue.coerceAtLeast(0.0))
            rawCommissionDeduction = commAppliedVal
        } else {
            commType = "PERCENTAGE"
            commAppliedVal = round2(settings.partnerCommissionValue.coerceIn(0.0, 60.0))
            rawCommissionDeduction = round2(grossBeforeTip * commAppliedVal / 100.0)
        }
        val commissionDeduction = round2(rawCommissionDeduction.coerceIn(0.0, grossBeforeTip))

        val afterCommission = (grossBeforeTip - commissionDeduction).coerceAtLeast(0.0)
        val tdsDeduction = round2((afterCommission * riderTdsPercent.coerceIn(0.0, 20.0)) / 100.0)
            .coerceIn(0.0, afterCommission)

        val netPayout = round2((afterCommission - tdsDeduction).coerceAtLeast(0.0) + tipPay)

        return PartnerPayoutBreakdown(
            totalDistanceKm = totalDistKm,
            baseDistanceThresholdKm = thresholdKm,
            billableDistanceKm = billableKm,
            perKmRate = effectivePerKm,
            basePay = basePay,
            distancePay = distancePay,
            peakHourBonus = peakBonus,
            dailyMilestoneBonus = dailyMilestoneBonus,
            incentivePay = incentivePay,
            surgePay = surgePay,
            billableWaitingMinutes = billableWait,
            waitingPay = waitingPay,
            tipPay = tipPay,
            extrasBeforeTip = extrasBeforeTip,
            extrasTotal = extrasTotal,
            grossBeforeTip = grossBeforeTip,
            grossTotal = grossTotal,
            commissionType = commType,
            commissionValueApplied = commAppliedVal,
            commissionDeduction = commissionDeduction,
            tdsDeduction = tdsDeduction,
            netPayout = netPayout
        )
    }
}

data class EffectiveVendorCommissionRule(
    val isCustomOverride: Boolean,
    val model: String,
    val commissionPercent: Double,
    val flatFeePerOrder: Double,
    val calculationBase: String,
    val payoutCycle: String,
    val minPayoutThreshold: Double,
    val effectiveFromMillis: Long? = null,
    val effectiveToMillis: Long? = null
)

data class VendorCommissionResult(
    val rule: EffectiveVendorCommissionRule,
    val commissionableBase: Double,
    val percentagePart: Double,
    val flatPart: Double,
    val totalCommission: Double,
    val gstOnCommission: Double,
    val tcsAmount: Double,
    val vendorTdsAmount: Double,
    val refundAmount: Double,
    val netVendorEarnings: Double
)

object VendorCommissionCalculator {
    fun round2(value: Double): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        return kotlin.math.round(value * 100.0) / 100.0
    }

    fun isOverrideEffectiveAt(vendor: Vendor, nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (vendor.useGlobalCommission) return false
        val start = vendor.commissionEffectiveFromMillis
        val end = vendor.commissionEffectiveToMillis
        if (start != null && nowMillis < start) return false
        if (end != null && nowMillis > end) return false
        return true
    }

    fun resolveRule(
        vendor: Vendor,
        globalConfig: VendorCommissionConfig,
        nowMillis: Long = System.currentTimeMillis()
    ): EffectiveVendorCommissionRule {
        val useOverride = isOverrideEffectiveAt(vendor, nowMillis)
        return if (useOverride) {
            EffectiveVendorCommissionRule(
                isCustomOverride = true,
                model = vendor.commissionModel.uppercase().takeIf { it in listOf("PERCENTAGE", "FLAT", "HYBRID") } ?: "PERCENTAGE",
                commissionPercent = round2(vendor.commissionRate.coerceIn(0.0, 60.0)),
                flatFeePerOrder = round2(vendor.flatCommissionFee.coerceAtLeast(0.0)),
                calculationBase = if (vendor.calculationBase.equals("GROSS_ORDER_VALUE", ignoreCase = true)) "GROSS_ORDER_VALUE" else "SUBTOTAL",
                payoutCycle = vendor.payoutCycle.uppercase().takeIf { it in listOf("DAILY", "WEEKLY", "BI_WEEKLY", "MANUAL") } ?: globalConfig.payoutCycle,
                minPayoutThreshold = round2(vendor.minPayoutThreshold.coerceAtLeast(0.0)),
                effectiveFromMillis = vendor.commissionEffectiveFromMillis,
                effectiveToMillis = vendor.commissionEffectiveToMillis
            )
        } else {
            EffectiveVendorCommissionRule(
                isCustomOverride = false,
                model = globalConfig.commissionModel.uppercase().takeIf { it in listOf("PERCENTAGE", "FLAT", "HYBRID") } ?: "PERCENTAGE",
                commissionPercent = round2(globalConfig.defaultCommissionPercent.coerceIn(0.0, 60.0)),
                flatFeePerOrder = round2(globalConfig.defaultFlatFeePerOrder.coerceAtLeast(0.0)),
                calculationBase = if (globalConfig.calculationBase.equals("GROSS_ORDER_VALUE", ignoreCase = true)) "GROSS_ORDER_VALUE" else "SUBTOTAL",
                payoutCycle = globalConfig.payoutCycle.uppercase().takeIf { it in listOf("DAILY", "WEEKLY", "BI_WEEKLY", "MANUAL") } ?: "WEEKLY",
                minPayoutThreshold = round2(globalConfig.minPayoutThreshold.coerceAtLeast(0.0))
            )
        }
    }

    fun formatRuleSummary(rule: EffectiveVendorCommissionRule): String {
        val modelDesc = when (rule.model) {
            "FLAT" -> "Flat ₹${round2(rule.flatFeePerOrder)}/order"
            "HYBRID" -> "${round2(rule.commissionPercent)}% + ₹${round2(rule.flatFeePerOrder)}/order"
            else -> "${round2(rule.commissionPercent)}%"
        }
        val baseDesc = if (rule.calculationBase == "GROSS_ORDER_VALUE") "Gross" else "Subtotal"
        return "$modelDesc on $baseDesc • ${rule.payoutCycle} • Min ₹${round2(rule.minPayoutThreshold)}"
    }

    fun calculate(
        vendor: Vendor,
        globalConfig: VendorCommissionConfig,
        subtotal: Double,
        packagingFee: Double = 0.0,
        deliveryFee: Double = 0.0,
        platformFee: Double = 0.0,
        promoVendorShare: Double = 0.0,
        refundAmount: Double = 0.0,
        engine: CommissionEngineSettings = CommissionEngineSettings(),
        nowMillis: Long = System.currentTimeMillis()
    ): VendorCommissionResult {
        val rule = resolveRule(vendor, globalConfig, nowMillis)
        val tierDiscount = when (vendor.merchantTier.uppercase()) {
            "PLATINUM" -> engine.tieredVolumeDiscountPercent * 2.0
            "GOLD" -> engine.tieredVolumeDiscountPercent
            else -> 0.0
        }
        val effectivePct = if (rule.model == "FLAT") 0.0 else round2((rule.commissionPercent - tierDiscount).coerceIn(0.0, 60.0))
        val effectiveFlat = if (rule.model == "PERCENTAGE") 0.0 else round2(rule.flatFeePerOrder.coerceAtLeast(0.0))

        val rawBase = if (rule.calculationBase == "GROSS_ORDER_VALUE") {
            (subtotal + packagingFee + deliveryFee + platformFee - promoVendorShare).coerceAtLeast(0.0)
        } else {
            if (engine.excludePackagingFromCommission) {
                (subtotal - promoVendorShare).coerceAtLeast(0.0)
            } else {
                (subtotal + packagingFee - promoVendorShare).coerceAtLeast(0.0)
            }
        }
        val commissionableBase = round2(rawBase)

        val pctPart = if (rule.model == "PERCENTAGE" || rule.model == "HYBRID") {
            round2(commissionableBase * effectivePct / 100.0)
        } else 0.0
        val flatPart = if (rule.model == "FLAT" || rule.model == "HYBRID") effectiveFlat else 0.0
        val totalCommission = round2((pctPart + flatPart).coerceIn(0.0, commissionableBase))

        val gstOnCommission = round2(totalCommission * engine.gstOnCommissionPercent / 100.0)
        val taxableVendorBase = (subtotal - promoVendorShare).coerceAtLeast(0.0)
        val tcsAmount = round2(taxableVendorBase * engine.tcsPercent / 100.0)
        val vendorTdsAmount = round2(taxableVendorBase * engine.vendorTdsPercent / 100.0)
        val cleanRefund = round2(refundAmount.coerceAtLeast(0.0))

        val netEarnings = round2(
            (subtotal + packagingFee - promoVendorShare - totalCommission - gstOnCommission - tcsAmount - vendorTdsAmount - cleanRefund)
                .coerceAtLeast(0.0)
        )

        return VendorCommissionResult(
            rule = rule.copy(commissionPercent = effectivePct, flatFeePerOrder = effectiveFlat),
            commissionableBase = commissionableBase,
            percentagePart = pctPart,
            flatPart = flatPart,
            totalCommission = totalCommission,
            gstOnCommission = gstOnCommission,
            tcsAmount = tcsAmount,
            vendorTdsAmount = vendorTdsAmount,
            refundAmount = cleanRefund,
            netVendorEarnings = netEarnings
        )
    }
}

object CatalogValidationUtils {
    fun toSlug(raw: String): String =
        raw.trim()
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .take(60)

    fun toCategoryCode(name: String): String =
        name.trim()
            .uppercase()
            .replace(Regex("[^A-Z0-9]+"), "_")
            .trim('_')
            .take(40)

    fun hasDuplicateCategoryName(
        categories: List<CatalogCategory>,
        candidateName: String,
        excludeId: String? = null
    ): Boolean {
        val clean = candidateName.trim()
        if (clean.isEmpty()) return false
        return categories.any { cat ->
            cat.id != excludeId && cat.name.trim().equals(clean, ignoreCase = true)
        }
    }

    fun hasDuplicateSubCategoryName(
        subCategories: List<CatalogSubCategory>,
        parentCategoryCode: String,
        candidateName: String,
        excludeId: String? = null
    ): Boolean {
        val clean = candidateName.trim()
        if (clean.isEmpty()) return false
        return subCategories.any { sub ->
            sub.id != excludeId &&
                sub.categoryCode.equals(parentCategoryCode.trim(), ignoreCase = true) &&
                sub.name.trim().equals(clean, ignoreCase = true)
        }
    }

    fun filterActiveSubCategories(
        activeCategories: List<CatalogCategory>,
        subCategories: List<CatalogSubCategory>
    ): List<CatalogSubCategory> {
        val activeCodes = activeCategories.filter { it.active }.map { it.code.uppercase() }.toSet()
        return subCategories.filter { sub ->
            sub.active && (activeCodes.isEmpty() || sub.categoryCode.uppercase() in activeCodes)
        }.sortedBy { it.sortOrder }
    }
}

data class OrderFinancialBreakdown(
    val distanceKm: Double,
    val withinRadius: Boolean,
    val effectiveMinOrder: Double,
    val meetsMinOrder: Boolean,
    val subtotal: Double,
    val packagingFee: Double,
    val deliveryFee: Double,
    val isFreeDelivery: Boolean,
    val platformFee: Double,
    val orderGstPercent: Double = 0.0,
    val orderGstAmount: Double = 0.0,
    val tipAmount: Double,
    val discountAmount: Double,
    val totalAmount: Double,
    val commissionPercent: Double,
    val commissionAmount: Double,
    val vendorCommissionModel: String = "PERCENTAGE",
    val vendorFlatCommissionFee: Double = 0.0,
    val vendorCalculationBase: String = "SUBTOTAL",
    val vendorUsedCustomOverride: Boolean = false,
    val gstAmount: Double,
    val tcsAmount: Double,
    val vendorTdsAmount: Double,
    val promoPlatformShare: Double,
    val promoVendorShare: Double,
    val vendorNetAmount: Double,
    val riderGrossDeliveryPay: Double,
    val riderTdsAmount: Double,
    val partnerPayoutAmount: Double,
    val platformNetRevenue: Double,
    val partnerBreakdown: PartnerPayoutBreakdown,
    val partnerPayoutSnapshot: PartnerPayoutSnapshot,
    val pendingCancellationFeeDue: Double = 0.0
)

object OrderFinancialCalculator {
    private fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0

    fun effectiveMinOrder(vendor: Vendor, delivery: DeliverySettings): Double =
        if (delivery.enableShopWiseMinOrder) vendor.minOrderAmount.coerceAtLeast(0.0)
        else delivery.globalMinOrderAmount.coerceAtLeast(0.0)

    fun effectivePackagingFee(vendor: Vendor, delivery: DeliverySettings): Double =
        round2(
            if (vendor.packagingFee > 0.0) vendor.packagingFee.coerceAtLeast(0.0)
            else delivery.defaultPackagingCharge.coerceAtLeast(0.0)
        )

    fun compute(
        vendor: Vendor,
        primaryCategory: String,
        subtotal: Double,
        distanceKmRaw: Double,
        tipAmount: Double,
        discountAmount: Double,
        delivery: DeliverySettings,
        engine: CommissionEngineSettings,
        partnerPayoutConfig: PartnerPayoutSettings = PartnerPayoutSettings(),
        vendorCommissionConfig: VendorCommissionConfig? = null,
        isPeakHour: Boolean = false,
        nowMillis: Long = System.currentTimeMillis(),
        pendingCancellationFeeDue: Double = 0.0,
        deliveryPinCode: String = ""
    ): OrderFinancialBreakdown {
        val distKm = kotlin.math.round(distanceKmRaw.coerceAtLeast(0.0) * 10.0) / 10.0
        val effectiveRadiusKm = when {
            delivery.deliveryRadiusKm > 0.0 && vendor.deliveryRadiusKm > 0.0 ->
                minOf(delivery.deliveryRadiusKm, vendor.deliveryRadiusKm)
            vendor.deliveryRadiusKm > 0.0 -> vendor.deliveryRadiusKm
            else -> delivery.deliveryRadiusKm
        }
        val cleanDeliveryPin = deliveryPinCode.trim()
        val pinExplicitlyServiced = cleanDeliveryPin.length == 6 &&
            cleanDeliveryPin.all(Char::isDigit) &&
            vendor.deliversToPin(cleanDeliveryPin)
        val withinRadius = pinExplicitlyServiced || effectiveRadiusKm <= 0.0 || distKm <= effectiveRadiusKm
        val minOrder = effectiveMinOrder(vendor, delivery)
        val meetsMinOrder = subtotal + 0.001 >= minOrder

        val isFreeDelivery = delivery.freeDeliveryAmount > 0.0 && subtotal >= delivery.freeDeliveryAmount
        val deliveryFee = if (isFreeDelivery) 0.0
        else round2((delivery.baseDeliveryCharge + distKm * delivery.perKmCharge).coerceAtLeast(0.0))

        val packaging = effectivePackagingFee(vendor, delivery)
        val platformFee = round2(delivery.platformFee.coerceAtLeast(0.0))
        val orderGstPercent = round2(delivery.orderGstPercent.coerceIn(0.0, 28.0))
        val orderGstAmount = round2(((subtotal + packaging).coerceAtLeast(0.0)) * (orderGstPercent / 100.0))
        val prevCancelDue = round2(pendingCancellationFeeDue.coerceIn(0.0, 5000.0))
        val total = round2((subtotal + packaging + deliveryFee + platformFee + orderGstAmount + prevCancelDue + tipAmount - discountAmount).coerceAtLeast(0.0))

        val promoPlatShare = round2(discountAmount * (engine.promoPlatformSharePercent.coerceIn(0.0, 100.0) / 100.0))
        val promoVendShare = round2((discountAmount - promoPlatShare).coerceAtLeast(0.0))

        val categoryDefaultComm = when (primaryCategory.trim().uppercase()) {
            "FOOD" -> engine.foodCommissionPercent
            "BAKERY" -> engine.bakeryCommissionPercent
            "GROCERY" -> engine.groceryCommissionPercent
            "VEGETABLES" -> engine.vegetablesCommissionPercent
            else -> engine.foodCommissionPercent
        }
        val effectiveGlobalCfg = vendorCommissionConfig ?: VendorCommissionConfig(
            commissionModel = "PERCENTAGE",
            defaultCommissionPercent = if (vendor.commissionRate > 0.0) vendor.commissionRate else categoryDefaultComm,
            defaultFlatFeePerOrder = 0.0,
            calculationBase = "SUBTOTAL"
        )
        val vResult = VendorCommissionCalculator.calculate(
            vendor = vendor,
            globalConfig = effectiveGlobalCfg,
            subtotal = subtotal,
            packagingFee = packaging,
            deliveryFee = deliveryFee,
            platformFee = platformFee,
            promoVendorShare = promoVendShare,
            refundAmount = 0.0,
            engine = engine,
            nowMillis = nowMillis
        )
        val commissionPercent = vResult.rule.commissionPercent
        val commissionAmount = vResult.totalCommission
        val gstOnCommission = vResult.gstOnCommission
        val tcsAmount = vResult.tcsAmount
        val vendorTdsAmount = vResult.vendorTdsAmount
        val vendorNetAmount = vResult.netVendorEarnings

        val snapshot = PartnerPayoutCalculator.snapshotFrom(
            settings = partnerPayoutConfig,
            riderTdsPercent = engine.riderTdsPercent,
            isPeakHour = isPeakHour
        )
        val pBreakdown = PartnerPayoutCalculator.calculate(
            settings = partnerPayoutConfig,
            distanceKmRaw = distKm,
            waitingMinutesRaw = 0,
            tipAmountRaw = tipAmount,
            completedOrdersCount = 0,
            isPeakHour = isPeakHour,
            applyDailyBonusOverride = false,
            riderTdsPercent = engine.riderTdsPercent
        )
        val riderTdsAmount = pBreakdown.tdsDeduction
        val partnerPayout = pBreakdown.netPayout
        val platformNet = round2(
            commissionAmount + platformFee + deliveryFee - pBreakdown.grossBeforeTip + pBreakdown.commissionDeduction - promoPlatShare
        )

        return OrderFinancialBreakdown(
            distanceKm = distKm,
            withinRadius = withinRadius,
            effectiveMinOrder = minOrder,
            meetsMinOrder = meetsMinOrder,
            subtotal = round2(subtotal),
            packagingFee = packaging,
            deliveryFee = deliveryFee,
            isFreeDelivery = isFreeDelivery,
            platformFee = platformFee,
            orderGstPercent = orderGstPercent,
            orderGstAmount = orderGstAmount,
            tipAmount = round2(tipAmount),
            discountAmount = round2(discountAmount),
            totalAmount = total,
            commissionPercent = commissionPercent,
            commissionAmount = commissionAmount,
            vendorCommissionModel = vResult.rule.model,
            vendorFlatCommissionFee = vResult.rule.flatFeePerOrder,
            vendorCalculationBase = vResult.rule.calculationBase,
            vendorUsedCustomOverride = vResult.rule.isCustomOverride,
            gstAmount = gstOnCommission,
            tcsAmount = tcsAmount,
            vendorTdsAmount = vendorTdsAmount,
            promoPlatformShare = promoPlatShare,
            promoVendorShare = promoVendShare,
            vendorNetAmount = vendorNetAmount,
            riderGrossDeliveryPay = pBreakdown.grossBeforeTip,
            riderTdsAmount = riderTdsAmount,
            partnerPayoutAmount = partnerPayout,
            platformNetRevenue = platformNet,
            partnerBreakdown = pBreakdown,
            partnerPayoutSnapshot = snapshot,
            pendingCancellationFeeDue = prevCancelDue
        )
    }
}

object VendorOrderStateMachine {
    private val vendorTransitions: Map<String, Set<String>> = mapOf(
        "PLACED" to setOf("ACCEPTED", "PREPARING", "CANCELLED"),
        "ACCEPTED" to setOf("PREPARING", "CANCELLED"),
        "PREPARING" to setOf("READY_FOR_PICKUP", "CANCELLED"),
        "READY_FOR_PICKUP" to setOf("CANCELLED")
    )

    fun allowedVendorNextStates(currentStatus: String): List<String> =
        vendorTransitions[currentStatus.trim().uppercase()]?.toList().orEmpty()

    fun primaryVendorNextState(currentStatus: String): String? = when (currentStatus.trim().uppercase()) {
        "PLACED" -> "ACCEPTED"
        "ACCEPTED" -> "PREPARING"
        "PREPARING" -> "READY_FOR_PICKUP"
        else -> null
    }

    fun canVendorTransition(fromStatus: String, toStatus: String): Boolean =
        toStatus.trim().uppercase() in (vendorTransitions[fromStatus.trim().uppercase()] ?: emptySet())

    fun canAdminRefund(currentStatus: String): Boolean =
        currentStatus.trim().uppercase() !in setOf("REFUNDED")
}

data class VendorDashboardMetrics(
    val todayOrdersCount: Int,
    val activeQueueCount: Int,
    val totalDeliveredOrders: Int,
    val todayGrossSales: Double,
    val totalGrossSales: Double,
    val totalCommissionDeducted: Double,
    val totalTaxesDeducted: Double,
    val totalNetPayout: Double,
    val pendingSettlementAmount: Double,
    val avgPrepTimeMinutes: Int,
    val customerRating: Double,
    val ratingCount: Int
)

object VendorDashboardMetricsCalculator {
    private fun round2(value: Double): Double {
        if (value.isNaN() || value.isInfinite()) return 0.0
        return kotlin.math.round(value * 100.0) / 100.0
    }

    fun compute(
        vendor: Vendor?,
        orders: List<Order>,
        withdrawals: List<WithdrawalRequest> = emptyList(),
        nowMillis: Long = System.currentTimeMillis()
    ): VendorDashboardMetrics {
        val cal = java.util.Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(java.util.Calendar.HOUR_OF_DAY, 0)
            set(java.util.Calendar.MINUTE, 0)
            set(java.util.Calendar.SECOND, 0)
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val startOfDayMillis = cal.timeInMillis

        val todayOrders = orders.filter { ord ->
            val ts = ord.createdAt?.toDate()?.time ?: 0L
            ts >= startOfDayMillis && ord.status !in setOf("CANCELLED", "REFUNDED")
        }
        val activeQueue = orders.filter { ord ->
            ord.status in setOf("PLACED", "ACCEPTED", "PREPARING", "READY_FOR_PICKUP", "DRIVER_ASSIGNED", "REACHED_SHOP", "PICKED_UP", "OUT_FOR_DELIVERY")
        }
        val deliveredOrders = orders.filter { it.status == "DELIVERED" }

        val todayGross = round2(todayOrders.sumOf { it.subtotal + it.packagingFee })
        val totalGross = round2(deliveredOrders.sumOf { it.subtotal + it.packagingFee })
        val totalComm = round2(deliveredOrders.sumOf { it.commissionAmount })
        val totalTaxes = round2(deliveredOrders.sumOf { it.gstAmount + it.tcsAmount + it.vendorTdsAmount })
        val totalNet = round2(deliveredOrders.sumOf { it.vendorNetAmount })
        val committedWithdrawals = withdrawals
            .filter { it.status !in setOf("REJECTED", "FAILED") }
            .sumOf { it.amount }
        val pendingSettlement = round2((totalNet - committedWithdrawals).coerceAtLeast(0.0))

        val measuredPreps = orders.mapNotNull { ord ->
            ord.prepTimeMinutes?.takeIf { it > 0 } ?: run {
                val acc = ord.acceptedAtMillis
                val rdy = ord.readyAtMillis
                if (acc != null && rdy != null && rdy > acc) {
                    ((rdy - acc) / 60000L).toInt().coerceIn(1, 180)
                } else null
            }
        }
        val avgPrep = if (measuredPreps.isNotEmpty()) {
            kotlin.math.round(measuredPreps.average()).toInt().coerceAtLeast(1)
        } else {
            (vendor?.defaultPrepTimeMinutes ?: 20).coerceAtLeast(1)
        }

        return VendorDashboardMetrics(
            todayOrdersCount = todayOrders.size,
            activeQueueCount = activeQueue.size,
            totalDeliveredOrders = deliveredOrders.size,
            todayGrossSales = todayGross,
            totalGrossSales = totalGross,
            totalCommissionDeducted = totalComm,
            totalTaxesDeducted = totalTaxes,
            totalNetPayout = totalNet,
            pendingSettlementAmount = pendingSettlement,
            avgPrepTimeMinutes = avgPrep,
            customerRating = round2(vendor?.rating ?: 0.0),
            ratingCount = vendor?.ratingCount ?: 0
        )
    }

    fun buildVendorStatementCsv(
        vendor: Vendor?,
        orders: List<Order>,
        withdrawals: List<WithdrawalRequest>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Aaharee Vendor Payout Statement,${vendor?.shopName?.replace(",", " ") ?: "Store"}")
        sb.appendLine("Order ID,Status,Customer,Subtotal,Packaging,Commission %,Commission Amt,Taxes (GST/TCS/TDS),Refund,Net Payout")
        orders.filter { it.status in setOf("DELIVERED", "REFUNDED") }.forEach { ord ->
            val taxes = round2(ord.gstAmount + ord.tcsAmount + ord.vendorTdsAmount)
            sb.appendLine(
                "${ord.id},${ord.status},${ord.customerName.replace(",", " ")},${round2(ord.subtotal)},${round2(ord.packagingFee)},${ord.commissionPercent},${round2(ord.commissionAmount)},$taxes,${round2(ord.vendorRefundAmount)},${round2(ord.vendorNetAmount)}"
            )
        }
        sb.appendLine()
        sb.appendLine("Withdrawal ID,Status,Cycle,Amount,Destination,Reference")
        withdrawals.forEach { w ->
            sb.appendLine(
                "${w.id},${w.status},${w.settlementCycle ?: "WEEKLY"},${round2(w.amount)},${w.upiOrBank.replace(",", " ")},${w.payoutReference.orEmpty().replace(",", " ")}"
            )
        }
        return sb.toString()
    }
}

@Keep
@IgnoreExtraProperties
data class CouponOffer(
    @DocumentId val id: String = "",
    val code: String = "",
    val title: String = "",
    val description: String? = null,
    val badgeText: String? = null,
    val discountType: String = "PERCENTAGE", // PERCENTAGE | FLAT | FREE_DELIVERY
    val discountValue: Double = 10.0,
    val maxDiscountAmount: Double = 100.0,
    val minOrderAmount: Double = 0.0,
    val targetLocationType: String = "ALL", // ALL | PIN_CODES | CITY_AREA
    val targetPinCodes: List<String> = emptyList(),
    val targetLocationNames: List<String> = emptyList(),
    val categoryCode: String? = null,
    val usageLimit: Int = 0, // 0 = unlimited
    val usedCount: Int = 0,
    val validUntilMillis: Long? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    @get:Exclude
    val locationScope: String get() = targetLocationType

    @get:Exclude
    val targetCityAreas: List<String> get() = targetLocationNames

    @get:Exclude
    val applicableCategoryCode: String? get() = categoryCode

    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val expiry = validUntilMillis ?: return false
        return expiry > 0L && nowMillis > expiry
    }

    fun isUsageExhausted(): Boolean = usageLimit > 0 && usedCount >= usageLimit

    fun headlineBenefit(): String = shortBenefitLabel()

    fun locationSummary(): String = locationSummaryLabel()

    fun shortBenefitLabel(): String = when (discountType.trim().uppercase()) {
        "FLAT" -> "Flat ₹${discountValue.toInt()} OFF"
        "FREE_DELIVERY" -> "FREE DELIVERY"
        else -> {
            val cap = if (maxDiscountAmount > 0.0) " up to ₹${maxDiscountAmount.toInt()}" else ""
            "${discountValue.toInt()}% OFF$cap"
        }
    }

    fun locationSummaryLabel(): String = when (targetLocationType.trim().uppercase()) {
        "PIN_CODES" -> if (targetPinCodes.isEmpty()) "Specific PINs" else "PIN: ${targetPinCodes.take(3).joinToString(", ")}${if (targetPinCodes.size > 3) " +${targetPinCodes.size - 3}" else ""}"
        "CITY_AREA" -> if (targetLocationNames.isEmpty()) "Specific Areas" else targetLocationNames.take(2).joinToString(", ")
        else -> "All Locations"
    }
}

data class CouponEvaluation(
    val valid: Boolean,
    val coupon: CouponOffer? = null,
    val discountAmount: Double = 0.0,
    val unlocksFreeDelivery: Boolean = false,
    val message: String = ""
) {
    val applicable: Boolean get() = valid
    val reason: String get() = message
    val freeDeliveryApplied: Boolean get() = unlocksFreeDelivery
}

object VendorDeliveryPinUtils {
    const val MAX_DELIVERY_PINS = 100

    fun isValidPin(raw: String): Boolean {
        val clean = raw.trim()
        return clean.length == 6 && clean.all(Char::isDigit)
    }

    fun extractValidPins(raw: String): List<String> =
        raw.split(",", ";", " ", "\n", "\t", "|", "/")
            .map { it.trim() }
            .filter { isValidPin(it) }
            .distinct()
            .take(MAX_DELIVERY_PINS)

    fun mergeDeliveryPins(primaryPin: String, extraPins: Collection<String>): List<String> {
        val ordered = LinkedHashSet<String>()
        val cleanPrimary = primaryPin.trim()
        if (isValidPin(cleanPrimary)) {
            ordered.add(cleanPrimary)
        }
        extraPins.forEach { candidate ->
            val clean = candidate.trim()
            if (isValidPin(clean) && ordered.size < MAX_DELIVERY_PINS) {
                ordered.add(clean)
            }
        }
        return ordered.toList()
    }

    fun removeDeliveryPin(primaryPin: String, currentPins: Collection<String>, pinToRemove: String): List<String> {
        val cleanPrimary = primaryPin.trim()
        val cleanRemove = pinToRemove.trim()
        val remaining = currentPins.filterNot { it.trim() == cleanRemove && it.trim() != cleanPrimary }
        return mergeDeliveryPins(cleanPrimary, remaining)
    }
}

object CouponCalculator {
    private fun round2(v: Double): Double = kotlin.math.round(v * 100.0) / 100.0

    fun isApplicableToLocation(
        coupon: CouponOffer,
        pinCode: String,
        locality: String,
        fullAddress: String = ""
    ): Boolean {
        val cleanPin = pinCode.trim()
        val cleanLocality = locality.trim().lowercase()
        val cleanAddress = fullAddress.trim().lowercase()
        val combinedArea = listOf(cleanLocality, cleanAddress)
            .filter { it.isNotBlank() }
            .joinToString(" ")
        val hasCustomerLocation = cleanPin.isNotBlank() || combinedArea.isNotBlank()
        return when (coupon.targetLocationType.trim().uppercase()) {
            "PIN_CODES" -> {
                val pins = coupon.targetPinCodes.map { it.trim() }.filter { VendorDeliveryPinUtils.isValidPin(it) }
                pins.isNotEmpty() && cleanPin.isNotBlank() && cleanPin in pins
            }
            "CITY_AREA" -> {
                val areas = coupon.targetLocationNames.map { it.trim().lowercase() }.filter { it.length >= 2 }
                val pins = coupon.targetPinCodes.map { it.trim() }.filter { VendorDeliveryPinUtils.isValidPin(it) }
                if (areas.isEmpty() && pins.isEmpty()) return false
                val pinMatch = cleanPin.isNotBlank() && cleanPin in pins
                val areaMatch = combinedArea.isNotBlank() && areas.any { area ->
                    combinedArea.contains(area) ||
                        (cleanLocality.length >= 3 && !cleanLocality.startsWith("pin ") && area.contains(cleanLocality))
                }
                pinMatch || areaMatch
            }
            "ALL" -> hasCustomerLocation
            else -> false
        }
    }

    fun filterEligibleForLocation(
        coupons: List<CouponOffer>,
        pinCode: String,
        locality: String,
        fullAddress: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): List<CouponOffer> = coupons.filter { c ->
        c.active &&
            !c.isExpired(nowMillis) &&
            !c.isUsageExhausted() &&
            isApplicableToLocation(c, pinCode, locality, fullAddress)
    }

    fun evaluate(
        coupon: CouponOffer,
        subtotal: Double,
        deliveryFee: Double,
        pinCode: String,
        locality: String,
        primaryCategory: String? = null,
        nowMillis: Long = System.currentTimeMillis(),
        fullAddress: String = ""
    ): CouponEvaluation {
        if (!coupon.active) {
            return CouponEvaluation(valid = false, coupon = coupon, message = "Coupon ${coupon.code} is currently inactive.")
        }
        val expiry = coupon.validUntilMillis
        if (expiry != null && expiry > 0L && nowMillis > expiry) {
            return CouponEvaluation(valid = false, coupon = coupon, message = "Coupon ${coupon.code} has expired.")
        }
        if (coupon.usageLimit > 0 && coupon.usedCount >= coupon.usageLimit) {
            return CouponEvaluation(valid = false, coupon = coupon, message = "Coupon ${coupon.code} has reached its usage limit.")
        }
        if (!isApplicableToLocation(coupon, pinCode, locality, fullAddress)) {
            return CouponEvaluation(
                valid = false,
                coupon = coupon,
                message = "No Active Offers At Your Location for ${coupon.code} (valid for ${coupon.locationSummaryLabel()})."
            )
        }
        if (!coupon.categoryCode.isNullOrBlank() &&
            !primaryCategory.isNullOrBlank() &&
            !coupon.categoryCode.equals(primaryCategory, ignoreCase = true)
        ) {
            return CouponEvaluation(
                valid = false,
                coupon = coupon,
                message = "Coupon ${coupon.code} applies only to ${coupon.categoryCode} items."
            )
        }
        if (coupon.minOrderAmount > 0.0 && subtotal < coupon.minOrderAmount) {
            val needed = round2(coupon.minOrderAmount - subtotal)
            return CouponEvaluation(
                valid = false,
                coupon = coupon,
                message = "Add ₹${"%.0f".format(needed)} more to unlock ${coupon.code} (Min order ₹${coupon.minOrderAmount.toInt()})."
            )
        }

        return when (coupon.discountType.trim().uppercase()) {
            "FREE_DELIVERY" -> {
                val saved = round2(deliveryFee.coerceAtLeast(0.0))
                CouponEvaluation(
                    valid = true,
                    coupon = coupon,
                    discountAmount = saved,
                    unlocksFreeDelivery = true,
                    message = if (saved > 0.0) "Free Delivery applied! You save ₹${"%.2f".format(saved)}" else "Free Delivery coupon applied!"
                )
            }
            "FLAT" -> {
                val saved = round2(coupon.discountValue.coerceAtLeast(0.0).coerceAtMost(subtotal))
                CouponEvaluation(
                    valid = saved > 0.0,
                    coupon = coupon,
                    discountAmount = saved,
                    message = "Coupon ${coupon.code} applied! You save ₹${"%.2f".format(saved)}"
                )
            }
            else -> { // PERCENTAGE
                val pct = coupon.discountValue.coerceIn(0.0, 100.0)
                val raw = subtotal * (pct / 100.0)
                val capped = if (coupon.maxDiscountAmount > 0.0) minOf(raw, coupon.maxDiscountAmount) else raw
                val saved = round2(capped.coerceAtMost(subtotal).coerceAtLeast(0.0))
                CouponEvaluation(
                    valid = saved > 0.0,
                    coupon = coupon,
                    discountAmount = saved,
                    message = "Coupon ${coupon.code} applied! You save ₹${"%.2f".format(saved)}"
                )
            }
        }
    }
}

/**
 * Remote app version & maintenance metadata stored at `app_settings/app_release`.
 *
 * Strictly Play Console compliant: directs updates exclusively through Google Play In-App Updates
 * (Flexible / Immediate) or the official Google Play Store listing — never external APKs or sideloading.
 */
@Keep
@IgnoreExtraProperties
data class AppReleaseConfig(
    val minSupportedVersionCode: Int = 1,
    val latestVersionCode: Int = 1,
    val recommendedUpdateMode: String = "FLEXIBLE", // NONE, FLEXIBLE, IMMEDIATE
    val maintenanceMode: Boolean = false,
    val maintenanceTitle: String = "Scheduled Maintenance",
    val maintenanceMessage: String = "Aaharee is undergoing a brief update to serve you better. Please check back in a few minutes.",
    val updateTitle: String = "Update Available on Google Play",
    val updateMessage: String = "A newer version of Aaharee is available on Google Play with faster delivery tracking and reliability improvements.",
    val playStorePackageName: String = "com.aistudio.emokart.xkqtzm",
    val playRecoveryPromptEnabled: Boolean = true,
    val releaseNotes: String = "",
    val catalogRevision: Long = 1L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Deduplicated, server-timestamped real-time broadcast record in `sync_events/{eventId}`
 * for Admin -> All Users (catalog/price/fee/promo/policy/status) and Users -> Admin telemetry.
 * Contains zero PII or secrets.
 */
@Keep
@IgnoreExtraProperties
data class SyncBroadcastEvent(
    @DocumentId val id: String = "",
    val scope: String = "GLOBAL", // GLOBAL (Admin -> All Users), USER_TO_ADMIN (Users/Riders -> Admin)
    val eventType: String = "", // CATALOG_UPDATED, FEES_UPDATED, PROMO_UPDATED, ORDER_STATUS_UPDATED, RELEASE_UPDATED, USER_MUTATION
    val entityType: String = "", // PRODUCT, VENDOR, DELIVERY_SETTINGS, COUPON, ORDER, ACCOUNT, SUPPORT_TICKET, APP_RELEASE
    val entityId: String = "",
    val actorAuthUid: String = "",
    val actorRole: String = "ADMIN", // ADMIN, CUSTOMER, VENDOR, PARTNER
    val idempotencyKey: String = "",
    val summary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SyncLogEntry(
    val timestampMillis: Long,
    val tag: String,
    val direction: String, // ADMIN_TO_USERS, USERS_TO_ADMIN, PLAY_UPDATE
    val status: String, // OK, RETRYING, QUEUED_OFFLINE, ERROR
    val message: String,
    val idempotencyKey: String = ""
)

data class SyncHealthState(
    val isOfflinePersistenceEnabled: Boolean = true,
    val activeListenerCount: Int = 0,
    val pendingOfflineWrites: Int = 0,
    val retryCount: Int = 0,
    val lastSyncedAtMillis: Long = 0L,
    val lastBroadcastSummary: String = "",
    val lastErrorMessage: String? = null,
    val recentLogs: List<SyncLogEntry> = emptyList()
)

/**
 * Authorized Google Play Console Reviewer account record stored at
 * `authorized_review_admins/{lowercaseEmail}`.
 *
 * Managed strictly by Primary Admins so Google Play reviewers can sign in with a dedicated
 * Google test account and test live two-way Cloud Firestore Admin sync with zero code changes.
 */
@Keep
@IgnoreExtraProperties
data class AuthorizedReviewAdmin(
    @DocumentId val id: String = "",
    val email: String = "",
    val label: String = "Google Play Console Reviewer",
    val addedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)



