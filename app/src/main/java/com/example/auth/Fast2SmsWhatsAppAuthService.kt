package com.example.auth

import com.example.BuildConfig
import com.example.model.Fast2SmsAuthMode
import com.example.model.WhatsAppAuthConfig
import com.example.util.FormatUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.concurrent.ConcurrentHashMap

enum class WhatsAppOtpPurpose(val code: String) {
    LOGIN("LOGIN"),
    REGISTER("REGISTER"),
    PASSWORD_RESET("PASSWORD_RESET")
}

data class WhatsAppOtpSendResult(
    val normalizedPhone: String,
    val maskedPhone: String,
    val requestId: String,
    val cooldownSeconds: Int,
    val expiryMinutes: Int,
    val deliveryChannelLabel: String
)

data class WhatsAppOtpVerifyResult(
    val normalizedPhone: String,
    val verifiedAtMillis: Long,
    val message: String
)

/**
 * Real Fast2SMS WhatsApp OTP authentication engine (https://www.fast2sms.com).
 *
 * Supports all 3 official Fast2SMS WhatsApp OTP APIs:
 * 1. SMART_OTP: POST https://www.fast2sms.com/dev/otp/send & /dev/otp/verify
 *    (Fast2SMS generates, delivers via WhatsApp, and verifies server-side).
 * 2. WHATSAPP_TEMPLATE: GET https://www.fast2sms.com/dev/whatsapp
 *    (Direct Fast2SMS WhatsApp template with SecureRandom salted SHA-256 OTP verification).
 * 3. META_CLOUD: POST https://www.fast2sms.com/dev/whatsapp/{version}/{phone_number_id}/messages
 *    (Official Meta Authentication template pass-through with salted SHA-256 verification).
 *
 * Also supports delegating send/verify calls to an HTTPS backend proxy
 * (`/api/auth/whatsapp/send-otp` and `/api/auth/whatsapp/verify-otp`) so production
 * deployments keep `FAST2SMS_API_KEY` strictly on the server.
 *
 * Security invariants:
 * - API key is NEVER hardcoded; read only from BuildConfig.FAST2SMS_API_KEY (injected via AI Studio Secrets)
 *   or kept server-side when backendProxyBaseUrl is configured.
 * - Never logs the API key or plaintext OTP.
 * - Uses raw `authorization` header (Fast2SMS rejects `Bearer ` prefixes).
 * - Local template verification uses java.security.SecureRandom, salted SHA-256,
 *   constant-time MessageDigest.isEqual, 5-attempt lock, strict TTL, and single-use invalidation.
 */
class Fast2SmsWhatsAppAuthService(
    private val apiKeyProvider: () -> String = { BuildConfig.FAST2SMS_API_KEY },
    private val clockMillis: () -> Long = { System.currentTimeMillis() },
    private val httpExecutor: HttpExecutor = DefaultHttpExecutor()
) {
    interface HttpExecutor {
        fun execute(
            method: String,
            url: String,
            headers: Map<String, String>,
            jsonBody: String? = null
        ): HttpResponse
    }

    data class HttpResponse(
        val statusCode: Int,
        val body: String
    )

    private data class PendingOtpSession(
        val phone: String,
        val purpose: WhatsAppOtpPurpose,
        val salt: String,
        val otpHashHex: String,
        val createdAtMillis: Long,
        val expiresAtMillis: Long,
        val attemptsUsed: Int = 0
    )

    private val secureRandom = SecureRandom()
    private val pendingSessions = ConcurrentHashMap<String, PendingOtpSession>()
    private val lastSendMillisByKey = ConcurrentHashMap<String, Long>()

    fun isClientApiKeyConfigured(): Boolean {
        val raw = apiKeyProvider().trim()
        return raw.isNotBlank() && raw != PLACEHOLDER_API_KEY
    }

    fun isReadyToSend(config: WhatsAppAuthConfig): Boolean {
        if (!config.enabled) return false
        if (config.hasValidBackendProxy()) return true
        return isClientApiKeyConfigured() && config.missingModeFieldHint() == null
    }

    fun configurationStatusSummary(config: WhatsAppAuthConfig): String {
        if (!config.enabled) return "Disabled by Admin"
        if (config.hasValidBackendProxy()) return "Live via Secure Backend Server"
        if (!isClientApiKeyConfigured()) return "Paste your Fast2SMS API Key below to activate"
        config.missingModeFieldHint()?.let { return it }
        return "Live & Ready (${config.resolvedMode().label})"
    }

    fun userFacingStatusMessage(config: WhatsAppAuthConfig): String {
        if (!config.enabled) {
            return "WhatsApp OTP login is currently turned off. Please sign in with your Username & Password."
        }
        if (isReadyToSend(config)) {
            return "Instant ${config.effectiveOtpLength()}-digit verification code sent directly to your Indian WhatsApp."
        }
        return "WhatsApp OTP is being activated. Please sign in with your Username & Password for now."
    }

    fun remainingCooldownSeconds(
        phone: String,
        purpose: WhatsAppOtpPurpose,
        config: WhatsAppAuthConfig
    ): Int {
        val normalized = FormatUtils.normalizeIndianWhatsApp(phone)
        if (normalized.isEmpty()) return 0
        val key = sessionKey(normalized, purpose)
        val lastSent = lastSendMillisByKey[key] ?: return 0
        val elapsedMs = (clockMillis() - lastSent).coerceAtLeast(0L)
        val cooldownMs = config.effectiveCooldownSeconds() * 1000L
        return if (elapsedMs >= cooldownMs) 0 else ((cooldownMs - elapsedMs + 999L) / 1000L).toInt()
    }

    fun clearSession(phone: String, purpose: WhatsAppOtpPurpose) {
        val normalized = FormatUtils.normalizeIndianWhatsApp(phone)
        if (normalized.isNotEmpty()) {
            pendingSessions.remove(sessionKey(normalized, purpose))
        }
    }

    suspend fun sendOtp(
        rawPhone: String,
        purpose: WhatsAppOtpPurpose,
        config: WhatsAppAuthConfig
    ): Result<WhatsAppOtpSendResult> = withContext(Dispatchers.IO) {
        try {
            if (!config.enabled) {
                return@withContext Result.failure(
                    IllegalStateException("WhatsApp OTP authentication is currently disabled by Admin.")
                )
            }
            val normalized = FormatUtils.normalizeIndianWhatsApp(rawPhone)
            if (normalized.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Enter a valid 10-digit Indian WhatsApp number (starts with 6–9).")
                )
            }

            val remaining = remainingCooldownSeconds(normalized, purpose, config)
            if (remaining > 0) {
                return@withContext Result.failure(
                    IllegalStateException("Please wait ${remaining}s before requesting another WhatsApp OTP.")
                )
            }

            val key = sessionKey(normalized, purpose)

            // Option A: Production HTTPS Backend Proxy (keeps FAST2SMS_API_KEY strictly server-side)
            if (config.hasValidBackendProxy()) {
                val proxyBase = config.backendProxyBaseUrl.trim().trimEnd('/')
                val payload = JSONObject().apply {
                    put("mobile", normalized)
                    put("purpose", purpose.code)
                }.toString()
                val res = httpExecutor.execute(
                    method = "POST",
                    url = "$proxyBase/api/auth/whatsapp/send-otp",
                    headers = mapOf(
                        "Content-Type" to "application/json",
                        "Accept" to "application/json"
                    ),
                    jsonBody = payload
                )
                val parsed = parseFast2SmsOrProxyResponse(res)
                if (!parsed.success) {
                    return@withContext Result.failure(IllegalStateException(parsed.message))
                }
                lastSendMillisByKey[key] = clockMillis()
                return@withContext Result.success(
                    WhatsAppOtpSendResult(
                        normalizedPhone = normalized,
                        maskedPhone = maskIndianPhone(normalized),
                        requestId = parsed.requestId,
                        cooldownSeconds = config.effectiveCooldownSeconds(),
                        expiryMinutes = config.effectiveExpiryMinutes(),
                        deliveryChannelLabel = "WhatsApp (Fast2SMS)"
                    )
                )
            }

            // Option B: Direct Fast2SMS HTTPS API using configured API key
            val apiKey = apiKeyProvider().trim()
            if (apiKey.isBlank() || apiKey == PLACEHOLDER_API_KEY) {
                return@withContext Result.failure(
                    IllegalStateException(
                        "WhatsApp OTP is not activated yet. Please sign in with your Username & Password, or ask the store admin to enable WhatsApp OTP."
                    )
                )
            }
            config.missingModeFieldHint()?.let { missing ->
                return@withContext Result.failure(IllegalStateException(missing))
            }

            val otpLength = config.effectiveOtpLength()
            val expiryMinutes = config.effectiveExpiryMinutes()
            val mode = config.resolvedMode()

            val response = when (mode) {
                Fast2SmsAuthMode.SMART_OTP -> {
                    val body = buildSmartOtpSendPayload(
                        mobile = normalized,
                        otpTemplateId = config.otpTemplateId.trim(),
                        otpLength = otpLength,
                        otpExpiryMinutes = expiryMinutes,
                        variablesValues = config.smartOtpVariablesValues.trim()
                    )
                    httpExecutor.execute(
                        method = "POST",
                        url = FAST2SMS_SMART_OTP_SEND_URL,
                        headers = fast2SmsHeaders(apiKey, includeJsonContentType = true),
                        jsonBody = body
                    )
                }

                Fast2SmsAuthMode.WHATSAPP_TEMPLATE -> {
                    val otpCode = generateSecureNumericOtp(otpLength)
                    val url = buildWhatsAppTemplateUrl(
                        messageId = config.whatsappMessageId.trim(),
                        phoneNumberId = config.whatsappPhoneNumberId.trim(),
                        mobile = normalized,
                        otpCode = otpCode
                    )
                    val resp = httpExecutor.execute(
                        method = "GET",
                        url = url,
                        headers = fast2SmsHeaders(apiKey, includeJsonContentType = false)
                    )
                    val parsedTmp = parseFast2SmsOrProxyResponse(resp)
                    if (parsedTmp.success) {
                        storePendingOtpSession(normalized, purpose, otpCode, expiryMinutes)
                    }
                    resp
                }

                Fast2SmsAuthMode.META_CLOUD -> {
                    val otpCode = generateSecureNumericOtp(otpLength)
                    val version = sanitizeGraphVersion(config.metaApiVersion)
                    val phoneNumberId = urlEncode(config.whatsappPhoneNumberId.trim())
                    val url = "$FAST2SMS_WHATSAPP_BASE_URL/$version/$phoneNumberId/messages"
                    val body = buildMetaAuthTemplatePayload(
                        mobile = normalized,
                        templateName = config.metaTemplateName.trim(),
                        languageCode = config.metaLanguageCode.trim().ifBlank { "en_US" },
                        otpCode = otpCode
                    )
                    val resp = httpExecutor.execute(
                        method = "POST",
                        url = url,
                        headers = fast2SmsHeaders(apiKey, includeJsonContentType = true),
                        jsonBody = body
                    )
                    val parsedTmp = parseFast2SmsOrProxyResponse(resp)
                    if (parsedTmp.success) {
                        storePendingOtpSession(normalized, purpose, otpCode, expiryMinutes)
                    }
                    resp
                }
            }

            val parsed = parseFast2SmsOrProxyResponse(response)
            if (!parsed.success) {
                return@withContext Result.failure(IllegalStateException(parsed.message))
            }

            lastSendMillisByKey[key] = clockMillis()
            Result.success(
                WhatsAppOtpSendResult(
                    normalizedPhone = normalized,
                    maskedPhone = maskIndianPhone(normalized),
                    requestId = parsed.requestId,
                    cooldownSeconds = config.effectiveCooldownSeconds(),
                    expiryMinutes = expiryMinutes,
                    deliveryChannelLabel = "WhatsApp (${mode.label})"
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "Could not send WhatsApp OTP. Check your internet connection and try again."
                )
            )
        }
    }

    suspend fun verifyOtp(
        rawPhone: String,
        rawOtp: String,
        purpose: WhatsAppOtpPurpose,
        config: WhatsAppAuthConfig
    ): Result<WhatsAppOtpVerifyResult> = withContext(Dispatchers.IO) {
        try {
            if (!config.enabled) {
                return@withContext Result.failure(
                    IllegalStateException("WhatsApp OTP authentication is currently disabled by Admin.")
                )
            }
            val normalized = FormatUtils.normalizeIndianWhatsApp(rawPhone)
            if (normalized.isEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Enter a valid 10-digit Indian WhatsApp number.")
                )
            }
            val cleanOtp = rawOtp.filter { it.isDigit() }
            val expectedLen = config.effectiveOtpLength()
            if (cleanOtp.length != expectedLen) {
                return@withContext Result.failure(
                    IllegalArgumentException("Enter the $expectedLen-digit OTP received on WhatsApp.")
                )
            }

            // Option A: Backend proxy verification
            if (config.hasValidBackendProxy()) {
                val proxyBase = config.backendProxyBaseUrl.trim().trimEnd('/')
                val payload = JSONObject().apply {
                    put("mobile", normalized)
                    put("otp", cleanOtp)
                    put("purpose", purpose.code)
                }.toString()
                val res = httpExecutor.execute(
                    method = "POST",
                    url = "$proxyBase/api/auth/whatsapp/verify-otp",
                    headers = mapOf(
                        "Content-Type" to "application/json",
                        "Accept" to "application/json"
                    ),
                    jsonBody = payload
                )
                val parsed = parseFast2SmsOrProxyResponse(res)
                if (!parsed.success) {
                    return@withContext Result.failure(IllegalArgumentException(parsed.message))
                }
                return@withContext Result.success(
                    WhatsAppOtpVerifyResult(
                        normalizedPhone = normalized,
                        verifiedAtMillis = clockMillis(),
                        message = parsed.message.ifBlank { "WhatsApp OTP verified successfully" }
                    )
                )
            }

            // Option B: Fast2SMS Smart OTP server-side verification
            if (config.resolvedMode() == Fast2SmsAuthMode.SMART_OTP) {
                val apiKey = apiKeyProvider().trim()
                if (apiKey.isBlank() || apiKey == PLACEHOLDER_API_KEY) {
                    return@withContext Result.failure(
                        IllegalStateException("Fast2SMS API key is not configured.")
                    )
                }
                val payload = buildSmartOtpVerifyPayload(mobile = normalized, otp = cleanOtp)
                val res = httpExecutor.execute(
                    method = "POST",
                    url = FAST2SMS_SMART_OTP_VERIFY_URL,
                    headers = fast2SmsHeaders(apiKey, includeJsonContentType = true),
                    jsonBody = payload
                )
                val parsed = parseFast2SmsOrProxyResponse(res)
                if (!parsed.success) {
                    return@withContext Result.failure(IllegalArgumentException(parsed.message))
                }
                return@withContext Result.success(
                    WhatsAppOtpVerifyResult(
                        normalizedPhone = normalized,
                        verifiedAtMillis = clockMillis(),
                        message = parsed.message.ifBlank { "WhatsApp OTP verified successfully" }
                    )
                )
            }

            // Option C: Local salted SHA-256 constant-time verification for WHATSAPP_TEMPLATE & META_CLOUD
            val key = sessionKey(normalized, purpose)
            val session = pendingSessions[key]
                ?: return@withContext Result.failure(
                    IllegalStateException("No active OTP found. Please request a new WhatsApp OTP.")
                )
            val now = clockMillis()
            if (now > session.expiresAtMillis) {
                pendingSessions.remove(key)
                return@withContext Result.failure(
                    IllegalStateException("Your WhatsApp OTP has expired. Please tap Resend OTP.")
                )
            }
            if (session.attemptsUsed >= MAX_VERIFY_ATTEMPTS) {
                pendingSessions.remove(key)
                return@withContext Result.failure(
                    IllegalStateException("Too many incorrect OTP attempts. Please request a new WhatsApp OTP.")
                )
            }

            val candidateHash = sha256Hex("${session.salt}:$normalized:$cleanOtp")
            val matches = MessageDigest.isEqual(
                candidateHash.toByteArray(Charsets.UTF_8),
                session.otpHashHex.toByteArray(Charsets.UTF_8)
            )
            if (!matches) {
                val nextAttempts = session.attemptsUsed + 1
                if (nextAttempts >= MAX_VERIFY_ATTEMPTS) {
                    pendingSessions.remove(key)
                    return@withContext Result.failure(
                        IllegalArgumentException("Incorrect OTP. Maximum attempts reached — please request a new OTP.")
                    )
                }
                pendingSessions[key] = session.copy(attemptsUsed = nextAttempts)
                val left = MAX_VERIFY_ATTEMPTS - nextAttempts
                return@withContext Result.failure(
                    IllegalArgumentException("Incorrect OTP. $left attempt${if (left == 1) "" else "s"} remaining.")
                )
            }

            // Single-use invalidation upon successful verification
            pendingSessions.remove(key)
            Result.success(
                WhatsAppOtpVerifyResult(
                    normalizedPhone = normalized,
                    verifiedAtMillis = now,
                    message = "WhatsApp OTP verified successfully"
                )
            )
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "OTP verification failed. Please try again."
                )
            )
        }
    }

    private fun storePendingOtpSession(
        normalizedPhone: String,
        purpose: WhatsAppOtpPurpose,
        otpCode: String,
        expiryMinutes: Int
    ) {
        val now = clockMillis()
        val saltBytes = ByteArray(16)
        secureRandom.nextBytes(saltBytes)
        val salt = saltBytes.joinToString("") { "%02x".format(it) }
        val hash = sha256Hex("$salt:$normalizedPhone:$otpCode")
        pendingSessions[sessionKey(normalizedPhone, purpose)] = PendingOtpSession(
            phone = normalizedPhone,
            purpose = purpose,
            salt = salt,
            otpHashHex = hash,
            createdAtMillis = now,
            expiresAtMillis = now + expiryMinutes * 60_000L,
            attemptsUsed = 0
        )
    }

    private fun generateSecureNumericOtp(length: Int): String {
        val bounded = length.coerceIn(4, 8)
        val sb = StringBuilder(bounded)
        repeat(bounded) {
            sb.append(secureRandom.nextInt(10))
        }
        return sb.toString()
    }

    private fun sessionKey(normalizedPhone: String, purpose: WhatsAppOtpPurpose): String =
        "${purpose.code}:$normalizedPhone"

    private class DefaultHttpExecutor : HttpExecutor {
        override fun execute(
            method: String,
            url: String,
            headers: Map<String, String>,
            jsonBody: String?
        ): HttpResponse {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = method
                connectTimeout = 15_000
                readTimeout = 20_000
                doInput = true
                headers.forEach { (k, v) -> setRequestProperty(k, v) }
                if (jsonBody != null && method in listOf("POST", "PUT", "PATCH")) {
                    val bodyBytes = jsonBody.toByteArray(Charsets.UTF_8)
                    setRequestProperty("Content-Length", bodyBytes.size.toString())
                    setFixedLengthStreamingMode(bodyBytes.size)
                    doOutput = true
                    outputStream.use { out ->
                        out.write(bodyBytes)
                    }
                }
            }
            return try {
                val code = conn.responseCode
                val stream = if (code in 200..299) conn.inputStream else (conn.errorStream ?: conn.inputStream)
                val body = stream?.use { input ->
                    BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
                }.orEmpty()
                HttpResponse(statusCode = code, body = body)
            } finally {
                conn.disconnect()
            }
        }
    }

    data class ParsedApiResponse(
        val success: Boolean,
        val message: String,
        val requestId: String
    )

    companion object {
        const val PLACEHOLDER_API_KEY = "MY_FAST2SMS_API_KEY"
        const val FAST2SMS_SMART_OTP_SEND_URL = "https://www.fast2sms.com/dev/otp/send"
        const val FAST2SMS_SMART_OTP_VERIFY_URL = "https://www.fast2sms.com/dev/otp/verify"
        const val FAST2SMS_WHATSAPP_BASE_URL = "https://www.fast2sms.com/dev/whatsapp"
        const val MAX_VERIFY_ATTEMPTS = 5

        /**
         * Fast2SMS requires the raw API key in the `authorization` header (never `Bearer `).
         */
        fun fast2SmsHeaders(apiKey: String, includeJsonContentType: Boolean): Map<String, String> {
            val map = linkedMapOf(
                "authorization" to apiKey.trim(),
                "Accept" to "application/json",
                "cache-control" to "no-cache"
            )
            if (includeJsonContentType) {
                map["Content-Type"] = "application/json"
            }
            return map
        }

        fun buildSmartOtpSendPayload(
            mobile: String,
            otpTemplateId: String,
            otpLength: Int = 6,
            otpExpiryMinutes: Int = 15,
            customOtp: String? = null,
            variablesValues: String = ""
        ): String = JSONObject().apply {
            put("mobile", mobile.trim())
            put("otp_id", otpTemplateId.trim())
            put("otp_expiry", otpExpiryMinutes.coerceIn(1, 15))
            put("otp_length", otpLength.coerceIn(4, 8))
            customOtp?.trim()?.takeIf { it.isNotEmpty() }?.let { put("otp", it) }
            variablesValues.trim().takeIf { it.isNotEmpty() }?.let { put("variables_values", it) }
        }.toString()

        fun buildSmartOtpVerifyPayload(mobile: String, otp: String): String =
            JSONObject().apply {
                put("mobile", mobile.trim())
                put("otp", otp.trim())
            }.toString()

        fun buildWhatsAppTemplateUrl(
            messageId: String,
            phoneNumberId: String,
            mobile: String,
            otpCode: String
        ): String {
            val qMsg = urlEncode(messageId.trim())
            val qPn = urlEncode(phoneNumberId.trim())
            val qNum = urlEncode(mobile.trim())
            val qVar = urlEncode(otpCode.trim())
            return "$FAST2SMS_WHATSAPP_BASE_URL?message_id=$qMsg&phone_number_id=$qPn&numbers=$qNum&variables_values=$qVar"
        }

        fun buildMetaAuthTemplatePayload(
            mobile: String,
            templateName: String,
            languageCode: String = "en_US",
            otpCode: String
        ): String {
            val recipient = if (mobile.length == 10) "91$mobile" else mobile
            val bodyComponent = JSONObject().apply {
                put("type", "body")
                put(
                    "parameters",
                    JSONArray().put(
                        JSONObject().apply {
                            put("type", "text")
                            put("text", otpCode)
                        }
                    )
                )
            }
            val buttonComponent = JSONObject().apply {
                put("type", "button")
                put("sub_type", "url")
                put("index", "0")
                put(
                    "parameters",
                    JSONArray().put(
                        JSONObject().apply {
                            put("type", "text")
                            put("text", otpCode)
                        }
                    )
                )
            }
            return JSONObject().apply {
                put("messaging_product", "whatsapp")
                put("recipient_type", "individual")
                put("to", recipient)
                put("type", "template")
                put(
                    "template",
                    JSONObject().apply {
                        put("name", templateName.trim())
                        put("language", JSONObject().put("code", languageCode.trim().ifBlank { "en_US" }))
                        put("components", JSONArray().put(bodyComponent).put(buttonComponent))
                    }
                )
            }.toString()
        }

        fun parseFast2SmsOrProxyResponse(response: HttpResponse): ParsedApiResponse {
            val rawBody = response.body.trim()
            val json = runCatching { if (rawBody.startsWith("{")) JSONObject(rawBody) else null }.getOrNull()
            if (json == null) {
                val ok = response.statusCode in 200..299
                return ParsedApiResponse(
                    success = ok,
                    message = if (ok) "OK" else "Fast2SMS request failed (HTTP ${response.statusCode}).",
                    requestId = ""
                )
            }

            // Meta Cloud Graph API response format: {"messages":[{"id":"wamid..."}]} or {"error":{"message":"..."}}
            if (json.has("messages") && !json.has("return")) {
                val arr = json.optJSONArray("messages")
                val msgId = arr?.optJSONObject(0)?.optString("id").orEmpty()
                if (response.statusCode in 200..299 && msgId.isNotBlank()) {
                    return ParsedApiResponse(success = true, message = "WhatsApp OTP sent", requestId = msgId)
                }
            }
            if (json.has("error") && json.opt("error") is JSONObject) {
                val errMsg = json.optJSONObject("error")?.optString("message").orEmpty()
                    .ifBlank { "WhatsApp API error (HTTP ${response.statusCode})" }
                return ParsedApiResponse(success = false, message = errMsg, requestId = "")
            }

            // Fast2SMS Smart OTP / Direct WhatsApp / Backend Proxy JSON format:
            // {"return": true, "status_code": 200, "request_id": "...", "message": "..." or ["..."]}
            val hasReturn = json.has("return")
            val hasVerified = json.has("verified")
            val hasSuccess = json.has("success")
            val isOk = when {
                hasReturn -> json.optBoolean("return", false)
                hasVerified -> json.optBoolean("verified", false)
                hasSuccess -> json.optBoolean("success", false)
                else -> response.statusCode in 200..299
            }
            val msg = extractMessage(json)
                .ifBlank {
                    if (isOk) "Success" else "Fast2SMS request failed (HTTP ${response.statusCode})."
                }
            val requestId = json.optString("request_id")
                .ifBlank { json.optString("requestId") }
                .ifBlank { json.optString("message_id") }

            return ParsedApiResponse(
                success = isOk && response.statusCode in 200..299,
                message = msg,
                requestId = requestId
            )
        }

        fun maskIndianPhone(normalized10: String): String {
            val clean = FormatUtils.normalizeIndianWhatsApp(normalized10)
            if (clean.length != 10) return "+91 $normalized10"
            return "+91 ${clean.take(2)}••••${clean.takeLast(4)}"
        }

        fun sanitizeGraphVersion(raw: String): String {
            val cleaned = raw.trim()
            return if (cleaned.matches(Regex("^v[0-9]{1,2}\\.[0-9]{1,2}$"))) cleaned else "v24.0"
        }

        private fun extractMessage(json: JSONObject): String {
            val raw = json.opt("message") ?: json.opt("error")
            return when (raw) {
                is String -> raw.trim()
                is JSONArray -> (0 until raw.length())
                    .mapNotNull { idx -> raw.optString(idx).takeIf { it.isNotBlank() } }
                    .joinToString("; ")
                else -> ""
            }
        }

        private fun sha256Hex(input: String): String {
            val digest = MessageDigest.getInstance("SHA-256")
                .digest(input.toByteArray(Charsets.UTF_8))
            return digest.joinToString("") { "%02x".format(it) }
        }

        private fun urlEncode(value: String): String =
            URLEncoder.encode(value, Charsets.UTF_8.name())
    }
}
