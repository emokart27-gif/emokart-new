package com.example

import com.example.auth.Fast2SmsWhatsAppAuthService
import com.example.auth.WhatsAppOtpPurpose
import com.example.model.Fast2SmsAuthMode
import com.example.model.WhatsAppAuthConfig
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class Fast2SmsWhatsAppAuthTest {

    private class FakeHttpExecutor(
        private val handler: (method: String, url: String, headers: Map<String, String>, body: String?) -> Fast2SmsWhatsAppAuthService.HttpResponse
    ) : Fast2SmsWhatsAppAuthService.HttpExecutor {
        val calls = mutableListOf<CallRecord>()

        data class CallRecord(
            val method: String,
            val url: String,
            val headers: Map<String, String>,
            val body: String?
        )

        override fun execute(
            method: String,
            url: String,
            headers: Map<String, String>,
            jsonBody: String?
        ): Fast2SmsWhatsAppAuthService.HttpResponse {
            calls.add(CallRecord(method, url, headers, jsonBody))
            return handler(method, url, headers, jsonBody)
        }
    }

    @Test
    fun smartOtpSendAndVerify_usesRawAuthorizationHeaderAndOfficialEndpoints() = runTest {
        var nowMs = 1_700_000_000_000L
        val fakeHttp = FakeHttpExecutor { _, url, _, _ ->
            when {
                url.endsWith("/dev/otp/send") -> Fast2SmsWhatsAppAuthService.HttpResponse(
                    statusCode = 200,
                    body = """{"return":true,"request_id":"req_f2s_101","message":"OTP sent successfully"}"""
                )
                url.endsWith("/dev/otp/verify") -> Fast2SmsWhatsAppAuthService.HttpResponse(
                    statusCode = 200,
                    body = """{"return":true,"status_code":200,"message":"OTP verified successfully"}"""
                )
                else -> Fast2SmsWhatsAppAuthService.HttpResponse(404, """{"return":false,"message":"Not found"}""")
            }
        }
        val service = Fast2SmsWhatsAppAuthService(
            apiKeyProvider = { "test_fast2sms_key_abc" },
            clockMillis = { nowMs },
            httpExecutor = fakeHttp
        )
        val defaultConfig = WhatsAppAuthConfig()
        assertEquals("7c5892e262", defaultConfig.otpTemplateId)
        assertEquals(15, defaultConfig.otpExpiryMinutes)
        assertEquals(6, defaultConfig.otpLength)

        val config = defaultConfig.copy(
            smartOtpVariablesValues = "value1|value2",
            resendCooldownSeconds = 30
        )

        val sendRes = service.sendOtp("+91 98765-43210", WhatsAppOtpPurpose.LOGIN, config)
        assertTrue(sendRes.isSuccess)
        val sent = sendRes.getOrThrow()
        assertEquals("9876543210", sent.normalizedPhone)
        assertEquals("+91 98••••3210", sent.maskedPhone)
        assertEquals("req_f2s_101", sent.requestId)

        // Verify Fast2SMS raw authorization header (NO "Bearer " prefix) & exact JSON keys
        assertEquals(1, fakeHttp.calls.size)
        val sendCall = fakeHttp.calls[0]
        assertEquals("POST", sendCall.method)
        assertEquals(Fast2SmsWhatsAppAuthService.FAST2SMS_SMART_OTP_SEND_URL, sendCall.url)
        assertEquals("test_fast2sms_key_abc", sendCall.headers["authorization"])
        val reqJson = JSONObject(sendCall.body.orEmpty())
        assertEquals("9876543210", reqJson.getString("mobile"))
        assertEquals("7c5892e262", reqJson.getString("otp_id"))
        assertEquals(6, reqJson.getInt("otp_length"))
        assertEquals(15, reqJson.getInt("otp_expiry"))
        assertEquals("value1|value2", reqJson.getString("variables_values"))

        // Cooldown prevents immediate resend
        val rapidResend = service.sendOtp("9876543210", WhatsAppOtpPurpose.LOGIN, config)
        assertTrue(rapidResend.isFailure)

        // Verify OTP against Fast2SMS /dev/otp/verify
        val verifyRes = service.verifyOtp("9876543210", "048291", WhatsAppOtpPurpose.LOGIN, config)
        assertTrue(verifyRes.isSuccess)
        val verifyCall = fakeHttp.calls[1]
        assertEquals(Fast2SmsWhatsAppAuthService.FAST2SMS_SMART_OTP_VERIFY_URL, verifyCall.url)
        val verifyJson = JSONObject(verifyCall.body.orEmpty())
        assertEquals("048291", verifyJson.getString("otp")) // Leading zero preserved as string

        // After cooldown elapses, resend succeeds
        nowMs += 31_000L
        assertTrue(service.sendOtp("9876543210", WhatsAppOtpPurpose.LOGIN, config).isSuccess)
    }

    @Test
    fun whatsAppTemplateMode_enforcesSecureHashVerify_singleUse_expiry_and_attemptLockout() = runTest {
        var nowMs = 1_700_000_000_000L
        var capturedOtp = ""
        val fakeHttp = FakeHttpExecutor { method, url, _, _ ->
            assertEquals("GET", method)
            val match = Regex("variables_values=([0-9]+)").find(url)
            assertNotNull("Expected OTP in variables_values query param", match)
            capturedOtp = match!!.groupValues[1]
            Fast2SmsWhatsAppAuthService.HttpResponse(
                statusCode = 200,
                body = """{"return":true,"request_id":"wa_tpl_99","message":["WhatsApp message sent"]}"""
            )
        }
        val service = Fast2SmsWhatsAppAuthService(
            apiKeyProvider = { "test_fast2sms_key_abc" },
            clockMillis = { nowMs },
            httpExecutor = fakeHttp
        )
        val config = WhatsAppAuthConfig(
            enabled = true,
            apiMode = Fast2SmsAuthMode.WHATSAPP_TEMPLATE.code,
            whatsappMessageId = "8812",
            whatsappPhoneNumberId = "1055599223344",
            otpLength = 6,
            otpExpiryMinutes = 5,
            resendCooldownSeconds = 30
        )

        // 1. Send + wrong OTP fails + right OTP succeeds + replay fails (single-use)
        assertTrue(service.sendOtp("9123456789", WhatsAppOtpPurpose.REGISTER, config).isSuccess)
        assertEquals(6, capturedOtp.length)
        val wrongOtp = if (capturedOtp == "000000") "111111" else "000000"
        assertTrue(service.verifyOtp("9123456789", wrongOtp, WhatsAppOtpPurpose.REGISTER, config).isFailure)
        assertTrue(service.verifyOtp("9123456789", capturedOtp, WhatsAppOtpPurpose.REGISTER, config).isSuccess)
        // Replay attack must fail
        assertTrue(service.verifyOtp("9123456789", capturedOtp, WhatsAppOtpPurpose.REGISTER, config).isFailure)

        // 2. Expiry enforcement
        nowMs += 31_000L
        assertTrue(service.sendOtp("9123456789", WhatsAppOtpPurpose.REGISTER, config).isSuccess)
        nowMs += 6 * 60_000L // past 5 min expiry
        assertTrue(service.verifyOtp("9123456789", capturedOtp, WhatsAppOtpPurpose.REGISTER, config).isFailure)

        // 3. Max attempt lockout (5 wrong attempts invalidates session)
        nowMs += 31_000L
        assertTrue(service.sendOtp("9123456789", WhatsAppOtpPurpose.REGISTER, config).isSuccess)
        val badCode = if (capturedOtp == "999999") "888888" else "999999"
        repeat(Fast2SmsWhatsAppAuthService.MAX_VERIFY_ATTEMPTS) {
            assertTrue(service.verifyOtp("9123456789", badCode, WhatsAppOtpPurpose.REGISTER, config).isFailure)
        }
        // Even correct OTP now fails because session was invalidated after 5 failures
        assertTrue(service.verifyOtp("9123456789", capturedOtp, WhatsAppOtpPurpose.REGISTER, config).isFailure)
    }

    @Test
    fun metaCloudModeAndBackendProxy_buildValidPayloadsAndRejectUnconfiguredKeys() = runTest {
        val fakeHttp = FakeHttpExecutor { _, url, _, _ ->
            if (url.contains("/messages")) {
                Fast2SmsWhatsAppAuthService.HttpResponse(
                    statusCode = 200,
                    body = """{"messaging_product":"whatsapp","messages":[{"id":"wamid.HBgMOTE5ODc2NTQzMjEw"}]}"""
                )
            } else {
                Fast2SmsWhatsAppAuthService.HttpResponse(
                    statusCode = 200,
                    body = """{"return":true,"verified":true,"request_id":"proxy_req_1","message":"OK"}"""
                )
            }
        }

        // Placeholder API key treated as unconfigured
        val unconfigured = Fast2SmsWhatsAppAuthService(
            apiKeyProvider = { Fast2SmsWhatsAppAuthService.PLACEHOLDER_API_KEY },
            httpExecutor = fakeHttp
        )
        assertFalse(unconfigured.isClientApiKeyConfigured())
        assertTrue(
            unconfigured.sendOtp(
                "9876543210",
                WhatsAppOtpPurpose.LOGIN,
                WhatsAppAuthConfig(otpTemplateId = "smart12345")
            ).isFailure
        )

        // Backend proxy works even without client API key (keeps FAST2SMS_API_KEY server-side)
        val proxyConfig = WhatsAppAuthConfig(
            enabled = true,
            backendProxyBaseUrl = "https://api.aaharee.example.com"
        )
        assertTrue(unconfigured.isReadyToSend(proxyConfig))
        val proxySend = unconfigured.sendOtp("9876543210", WhatsAppOtpPurpose.LOGIN, proxyConfig)
        assertTrue(proxySend.isSuccess)
        assertEquals("https://api.aaharee.example.com/api/auth/whatsapp/send-otp", fakeHttp.calls.last().url)

        // Meta Cloud mode payload structure
        val metaService = Fast2SmsWhatsAppAuthService(
            apiKeyProvider = { "real_key_xyz" },
            httpExecutor = fakeHttp
        )
        val metaConfig = WhatsAppAuthConfig(
            enabled = true,
            apiMode = Fast2SmsAuthMode.META_CLOUD.code,
            whatsappPhoneNumberId = "1055599223344",
            metaTemplateName = "aaharee_login_otp",
            metaLanguageCode = "en_US",
            metaApiVersion = "v24.0"
        )
        val metaSend = metaService.sendOtp("9876543210", WhatsAppOtpPurpose.PASSWORD_RESET, metaConfig)
        assertTrue(metaSend.isSuccess)
        val metaCall = fakeHttp.calls.last()
        assertEquals(
            "https://www.fast2sms.com/dev/whatsapp/v24.0/1055599223344/messages",
            metaCall.url
        )
        val metaJson = JSONObject(metaCall.body.orEmpty())
        assertEquals("whatsapp", metaJson.getString("messaging_product"))
        assertEquals("919876543210", metaJson.getString("to"))
        assertEquals("aaharee_login_otp", metaJson.getJSONObject("template").getString("name"))
    }
}
