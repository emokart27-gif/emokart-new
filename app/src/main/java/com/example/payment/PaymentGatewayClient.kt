package com.example.payment

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Production HTTPS client communicating with the merchant's backend payment server
 * (Cloud Functions / Express) for:
 * 1. Authoritative server-side gateway order creation (preventing client-side amount tampering)
 * 2. Server-side cryptographic signature & capture verification before confirming food orders
 * 3. Admin-authenticated Razorpay / Paytm refund initiation
 * 4. Asynchronous webhook status reconciliation
 */
class PaymentGatewayClient {

    suspend fun createGatewayOrder(
        backendBaseUrl: String,
        orderId: String,
        gateway: PaymentGatewayProvider,
        mode: GatewayEnvironmentMode,
        preferredMethod: GatewayPaymentMethod,
        customerAccountId: String,
        customerName: String,
        customerPhone: String,
        customerEmail: String,
        vendorId: String,
        items: List<Map<String, Any>>,
        tipAmount: Double,
        couponCode: String?,
        applyWalletDiscount: Boolean,
        authBearerToken: String? = null
    ): Result<GatewayOrderInitResponse> = withContext(Dispatchers.IO) {
        runCatching {
            require(PaymentSignatureVerifier.verifyResolvedHostNotPrivate(backendBaseUrl)) {
                "Invalid or insecure payment backend URL. Admin must configure a valid HTTPS payment server URL."
            }
            val itemsJson = JSONArray()
            items.forEach { map ->
                itemsJson.put(
                    JSONObject().apply {
                        put("productId", map["productId"]?.toString().orEmpty())
                        put("qty", (map["qty"] as? Number)?.toInt() ?: 1)
                    }
                )
            }
            val payload = JSONObject().apply {
                put("orderId", orderId)
                put("gateway", gateway.code)
                put("mode", mode.code)
                put("preferredMethod", preferredMethod.code)
                put("customerAccountId", customerAccountId)
                put("customerName", customerName)
                put("customerPhone", customerPhone)
                put("customerEmail", customerEmail)
                put("vendorId", vendorId)
                put("items", itemsJson)
                put("tipAmount", tipAmount)
                if (!couponCode.isNullOrBlank()) put("couponCode", couponCode)
                put("applyWalletDiscount", applyWalletDiscount)
            }
            val resp = postJson(
                url = "${backendBaseUrl.trim().trimEnd('/')}/payments/create-order",
                body = payload,
                bearerToken = authBearerToken
            )
            val gatewayOrderId = resp.optString("gatewayOrderId").trim()
            require(gatewayOrderId.isNotBlank()) {
                resp.optString("error").ifBlank { "Payment server did not return a gateway order ID." }
            }
            val amountPaise = resp.optLong("amountPaise", 0L)
            require(amountPaise > 0L) { "Payment server returned invalid order amount." }

            GatewayOrderInitResponse(
                orderId = orderId,
                gateway = PaymentGatewayProvider.fromCode(resp.optString("gateway", gateway.code)),
                mode = GatewayEnvironmentMode.fromCode(resp.optString("mode", mode.code)),
                gatewayOrderId = gatewayOrderId,
                txnToken = resp.optString("txnToken"),
                amountPaise = amountPaise,
                amountInr = amountPaise / 100.0,
                currency = resp.optString("currency", "INR").ifBlank { "INR" },
                publishableKey = resp.optString("publishableKey"),
                callbackUrl = resp.optString("callbackUrl"),
                website = resp.optString("website")
            )
        }
    }

    suspend fun verifyGatewayPayment(
        backendBaseUrl: String,
        callback: GatewayPaymentCallbackResult,
        authBearerToken: String? = null
    ): Result<GatewayVerificationResponse> = withContext(Dispatchers.IO) {
        runCatching {
            require(PaymentSignatureVerifier.verifyResolvedHostNotPrivate(backendBaseUrl)) {
                "Invalid payment backend URL."
            }
            val rawParamsObj = JSONObject()
            callback.rawParams.forEach { (k, v) -> rawParamsObj.put(k, v) }
            val payload = JSONObject().apply {
                put("orderId", callback.orderId)
                put("gateway", callback.gateway.code)
                put("gatewayOrderId", callback.gatewayOrderId)
                put("gatewayPaymentId", callback.gatewayPaymentId)
                put("gatewaySignature", callback.gatewaySignature)
                put("rawParams", rawParamsObj)
            }
            val resp = postJson(
                url = "${backendBaseUrl.trim().trimEnd('/')}/payments/verify",
                body = payload,
                bearerToken = authBearerToken
            )
            GatewayVerificationResponse(
                verified = resp.optBoolean("verified", false),
                status = resp.optString("status", "FAILED"),
                gatewayPaymentId = resp.optString("gatewayPaymentId", callback.gatewayPaymentId),
                message = resp.optString("message", if (resp.optBoolean("verified", false)) "Payment verified" else "Signature verification failed")
            )
        }
    }

    suspend fun initiateRefund(
        backendBaseUrl: String,
        orderId: String,
        paymentLogId: String,
        gateway: PaymentGatewayProvider,
        gatewayPaymentId: String,
        gatewayOrderId: String,
        amountInr: Double,
        reason: String,
        adminIdToken: String
    ): Result<GatewayRefundResponse> = withContext(Dispatchers.IO) {
        runCatching {
            require(PaymentSignatureVerifier.verifyResolvedHostNotPrivate(backendBaseUrl)) {
                "Invalid payment backend URL."
            }
            require(adminIdToken.isNotBlank()) { "Admin authentication token required for refunds." }
            val payload = JSONObject().apply {
                put("orderId", orderId)
                put("paymentLogId", paymentLogId)
                put("gateway", gateway.code)
                put("gatewayPaymentId", gatewayPaymentId)
                put("gatewayOrderId", gatewayOrderId)
                put("amountPaise", kotlin.math.round(amountInr * 100.0).toLong())
                put("reason", reason.trim())
            }
            val resp = postJson(
                url = "${backendBaseUrl.trim().trimEnd('/')}/payments/refund",
                body = payload,
                bearerToken = adminIdToken
            )
            val success = resp.optBoolean("success", false)
            GatewayRefundResponse(
                success = success,
                refundId = resp.optString("refundId"),
                status = resp.optString("status", if (success) "REFUNDED" else "FAILED"),
                refundedAmount = resp.optDouble("refundedAmount", amountInr),
                message = resp.optString("message", if (success) "Refund processed" else "Refund failed")
            )
        }
    }

    private fun postJson(
        url: String,
        body: JSONObject,
        bearerToken: String?
    ): JSONObject {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 20_000
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("Accept", "application/json")
            if (!bearerToken.isNullOrBlank()) {
                setRequestProperty("Authorization", "Bearer $bearerToken")
            }
        }
        return try {
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(body.toString())
                writer.flush()
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.let { s ->
                BufferedReader(InputStreamReader(s, Charsets.UTF_8)).use { it.readText() }
            }.orEmpty()
            val parsed = runCatching { JSONObject(text) }.getOrElse { JSONObject() }
            if (code !in 200..299) {
                val errMsg = parsed.optString("error")
                    .ifBlank { parsed.optString("message") }
                    .ifBlank { "Payment server returned HTTP $code" }
                throw IllegalStateException(errMsg)
            }
            parsed
        } finally {
            conn.disconnect()
        }
    }
}
