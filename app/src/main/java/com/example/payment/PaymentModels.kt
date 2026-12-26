package com.example.payment

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class PaymentGatewayProvider(val code: String, val displayName: String) {
    RAZORPAY("RAZORPAY", "Razorpay"),
    PAYTM("PAYTM", "Paytm");

    companion object {
        fun fromCode(raw: String?): PaymentGatewayProvider =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: RAZORPAY
    }
}

enum class GatewayEnvironmentMode(val code: String, val label: String) {
    SANDBOX("SANDBOX", "Sandbox (Test)"),
    LIVE("LIVE", "Live (Production)");

    companion object {
        fun fromCode(raw: String?): GatewayEnvironmentMode =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: SANDBOX
    }
}

enum class GatewayPaymentMethod(val code: String, val label: String) {
    UPI("UPI", "UPI"),
    CARD("CARD", "Cards"),
    NETBANKING("NETBANKING", "Net Banking"),
    WALLET("WALLET", "Wallets");

    companion object {
        val defaultCodes: List<String> = entries.map { it.code }
        fun fromCode(raw: String?): GatewayPaymentMethod =
            entries.firstOrNull { it.code.equals(raw?.trim(), ignoreCase = true) } ?: UPI
    }
}

/**
 * Public, non-secret gateway configuration stored in `app_settings/payment_gateways_public`.
 * Readable by customers at checkout to discover active gateways, modes, supported methods,
 * and publishable identifiers (Razorpay Key ID / Paytm MID). Never contains secret keys.
 */
@Keep
@IgnoreExtraProperties
data class PaymentGatewayPublicConfig(
    val razorpayEnabled: Boolean = false,
    val razorpayMode: String = GatewayEnvironmentMode.SANDBOX.code,
    val razorpayKeyId: String = "",
    val razorpayMethods: List<String> = GatewayPaymentMethod.defaultCodes,
    val paytmEnabled: Boolean = false,
    val paytmMode: String = GatewayEnvironmentMode.SANDBOX.code,
    val paytmMerchantId: String = "",
    val paytmWebsite: String = "WEBSTAGING",
    val paytmIndustryType: String = "Retail",
    val paytmMethods: List<String> = GatewayPaymentMethod.defaultCodes,
    val primaryGateway: String = PaymentGatewayProvider.RAZORPAY.code,
    val allowCustomerChoice: Boolean = true,
    val paymentBackendBaseUrl: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun activeGateways(): List<PaymentGatewayProvider> {
        val primary = PaymentGatewayProvider.fromCode(primaryGateway)
        val enabled = buildList {
            if (razorpayEnabled) add(PaymentGatewayProvider.RAZORPAY)
            if (paytmEnabled) add(PaymentGatewayProvider.PAYTM)
        }
        return enabled.sortedBy { if (it == primary) 0 else 1 }
    }

    /**
     * Gateways selectable by customers at checkout:
     * - If both are active & allowCustomerChoice is true -> both shown (primary first)
     * - If both are active & allowCustomerChoice is false -> primary gateway only
     * - If only one is active -> that gateway only
     * - If none are active -> empty list
     */
    fun checkoutSelectableGateways(): List<PaymentGatewayProvider> {
        val active = activeGateways()
        if (active.size <= 1) return active
        return if (allowCustomerChoice) active else listOf(active.first())
    }

    fun methodsFor(gateway: PaymentGatewayProvider): List<GatewayPaymentMethod> {
        val codes = when (gateway) {
            PaymentGatewayProvider.RAZORPAY -> razorpayMethods
            PaymentGatewayProvider.PAYTM -> paytmMethods
        }
        val parsed = codes.mapNotNull { code ->
            GatewayPaymentMethod.entries.firstOrNull { it.code.equals(code, ignoreCase = true) }
        }.distinct()
        return parsed.ifEmpty { GatewayPaymentMethod.entries }
    }

    fun modeFor(gateway: PaymentGatewayProvider): GatewayEnvironmentMode =
        when (gateway) {
            PaymentGatewayProvider.RAZORPAY -> GatewayEnvironmentMode.fromCode(razorpayMode)
            PaymentGatewayProvider.PAYTM -> GatewayEnvironmentMode.fromCode(paytmMode)
        }

    fun webhookUrlFor(gateway: PaymentGatewayProvider): String {
        val base = paymentBackendBaseUrl.trim().trimEnd('/')
        val path = when (gateway) {
            PaymentGatewayProvider.RAZORPAY -> "/webhooks/razorpay"
            PaymentGatewayProvider.PAYTM -> "/webhooks/paytm"
        }
        return if (base.isBlank()) "https://your-payment-server.example.com$path" else "$base$path"
    }

    fun hasValidBackendUrl(): Boolean =
        PaymentSignatureVerifier.isSafeHttpsBackendUrl(paymentBackendBaseUrl)

    fun isGatewayConfigured(gateway: PaymentGatewayProvider): Boolean = when (gateway) {
        PaymentGatewayProvider.RAZORPAY -> razorpayEnabled && razorpayKeyId.trim().isNotBlank()
        PaymentGatewayProvider.PAYTM -> paytmEnabled && paytmMerchantId.trim().isNotBlank()
    }
}

/**
 * Encrypted secret credentials stored exclusively in `admin_gateway_secrets/payment_gateways`.
 * Protected by strict `allow read, write: if isAdmin();` Firestore rules.
 */
@Keep
@IgnoreExtraProperties
data class PaymentGatewaySecretVault(
    val razorpayKeySecretEnc: String = "",
    val razorpayKeySecretMask: String = "",
    val razorpayWebhookSecretEnc: String = "",
    val razorpayWebhookSecretMask: String = "",
    val paytmMerchantKeyEnc: String = "",
    val paytmMerchantKeyMask: String = "",
    val paytmWebhookSecretEnc: String = "",
    val paytmWebhookSecretMask: String = "",
    val encryptionVersion: String = "AES-256-GCM-v1",
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun hasRazorpaySecret(): Boolean = razorpayKeySecretEnc.isNotBlank()
    fun hasRazorpayWebhookSecret(): Boolean = razorpayWebhookSecretEnc.isNotBlank()
    fun hasPaytmMerchantKey(): Boolean = paytmMerchantKeyEnc.isNotBlank()
    fun hasPaytmWebhookSecret(): Boolean = paytmWebhookSecretEnc.isNotBlank()

    fun storedEncryptedPayloads(): List<String> = listOf(
        razorpayKeySecretEnc,
        razorpayWebhookSecretEnc,
        paytmMerchantKeyEnc,
        paytmWebhookSecretEnc
    ).filter { it.isNotBlank() }

    fun hasAnySavedSecrets(): Boolean = storedEncryptedPayloads().isNotEmpty()

    fun allSecretsServerDecryptable(): Boolean {
        val saved = storedEncryptedPayloads()
        return saved.isNotEmpty() && saved.all { PaymentCredentialCipher.isServerDecryptable(it) }
    }

    fun hasDeviceKeystoreOnlySecrets(): Boolean =
        storedEncryptedPayloads().any { PaymentCredentialCipher.isDeviceKeystoreOnly(it) }
}

/**
 * Payment transaction & refund audit log stored in `payment_logs/{logId}`.
 */
@Keep
@IgnoreExtraProperties
data class PaymentTransactionLog(
    @DocumentId val id: String = "",
    val orderId: String = "",
    val customerAuthUid: String = "",
    val customerName: String = "",
    val vendorId: String = "",
    val vendorName: String = "",
    val gateway: String = PaymentGatewayProvider.RAZORPAY.code,
    val mode: String = GatewayEnvironmentMode.SANDBOX.code,
    val paymentMethod: String = GatewayPaymentMethod.UPI.code,
    val status: String = "CREATED", // CREATED, PENDING, CAPTURED, FAILED, CANCELLED, REFUND_PENDING, REFUNDED, PARTIAL_REFUND
    val amount: Double = 0.0,
    val currency: String = "INR",
    val gatewayOrderId: String = "",
    val gatewayPaymentId: String = "",
    val signatureVerified: Boolean = false,
    val failureReason: String? = null,
    val webhookEvent: String? = null,
    val refundId: String? = null,
    val refundAmount: Double = 0.0,
    val refundReason: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/**
 * Client checkout session returned by backend `/payments/create-order`.
 */
data class GatewayOrderInitResponse(
    val orderId: String,
    val gateway: PaymentGatewayProvider,
    val mode: GatewayEnvironmentMode,
    val gatewayOrderId: String,
    val txnToken: String = "",
    val amountPaise: Long,
    val amountInr: Double,
    val currency: String = "INR",
    val publishableKey: String = "",
    val callbackUrl: String = "",
    val website: String = ""
)

data class GatewayPaymentCallbackResult(
    val orderId: String,
    val gateway: PaymentGatewayProvider,
    val gatewayOrderId: String,
    val gatewayPaymentId: String,
    val gatewaySignature: String,
    val rawParams: Map<String, String> = emptyMap()
)

data class GatewayVerificationResponse(
    val verified: Boolean,
    val status: String,
    val gatewayPaymentId: String,
    val message: String
)

data class GatewayRefundResponse(
    val success: Boolean,
    val refundId: String,
    val status: String,
    val refundedAmount: Double,
    val message: String
)

/**
 * Tracks an in-progress or failed/cancelled payment session in Customer Checkout so the user
 * can retry or switch to another active gateway without losing their cart.
 */
data class ActiveGatewayCheckoutSession(
    val orderId: String,
    val paymentLogId: String,
    val gateway: PaymentGatewayProvider,
    val mode: GatewayEnvironmentMode,
    val preferredMethod: GatewayPaymentMethod,
    val initResponse: GatewayOrderInitResponse? = null,
    val customerName: String = "",
    val customerEmail: String = "",
    val customerPhone: String = "",
    val shopName: String = "",
    val amountInr: Double = 0.0,
    val deliveryAddress: String = "",
    val useWalletDiscount: Boolean = false,
    val walletDiscountAmount: Double = 0.0,
    val appliedCouponCode: String? = null,
    val appliedCouponId: String? = null,
    val isLaunchingCheckout: Boolean = false,
    val isVerifying: Boolean = false,
    val lastFailureMessage: String? = null
)
