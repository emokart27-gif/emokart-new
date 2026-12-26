package com.example

import com.example.payment.GatewayEnvironmentMode
import com.example.payment.GatewayPaymentMethod
import com.example.payment.PaymentCredentialCipher
import com.example.payment.PaymentGatewayProvider
import com.example.payment.PaymentGatewayPublicConfig
import com.example.payment.PaymentGatewaySecretVault
import com.example.payment.PaymentSignatureVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class PaymentGatewaySystemTest {

    @Test
    fun aesGcmCredentialCipher_encryptsDecryptsAndRandomizesSaltIv() {
        val secret = "rzp_live_secret_AbCdEf987654"
        val vaultPassphrase = "test-vault-passphrase-2026-strong"

        val cipher1 = PaymentCredentialCipher.encrypt(secret, vaultPassphrase)
        val cipher2 = PaymentCredentialCipher.encrypt(secret, vaultPassphrase)

        assertTrue("Expected v1 AES-GCM envelope", cipher1.startsWith("v1:"))
        assertTrue(PaymentCredentialCipher.isServerDecryptable(cipher1))
        assertFalse(PaymentCredentialCipher.isDeviceKeystoreOnly(cipher1))
        assertNotEquals("Each encryption must use a fresh random salt/IV", cipher1, cipher2)
        assertFalse("Ciphertext must never expose plaintext", cipher1.contains(secret))

        assertEquals(secret, PaymentCredentialCipher.decrypt(cipher1, vaultPassphrase))
        assertEquals(secret, PaymentCredentialCipher.decrypt(cipher2, vaultPassphrase))
        assertEquals(
            "Decryption with wrong passphrase must fail GCM authentication and return empty string",
            "",
            PaymentCredentialCipher.decrypt(cipher1, "wrong-passphrase")
        )
    }

    @Test
    fun aesGcmCredentialCipher_reEncryptRotatesPassphraseCleanly() {
        val razorpaySecret = "rzp_live_secret_RotateMe99"
        val oldVaultSecret = "old-admin-vault-secret-2026"
        val newVaultSecret = "new-admin-vault-secret-2027"

        val encryptedOld = PaymentCredentialCipher.encrypt(razorpaySecret, oldVaultSecret)
        val rotated = PaymentCredentialCipher.reEncrypt(encryptedOld, oldVaultSecret, newVaultSecret)

        assertTrue(rotated.startsWith("v1:"))
        assertNotEquals(encryptedOld, rotated)
        assertEquals(razorpaySecret, PaymentCredentialCipher.decrypt(rotated, newVaultSecret))
        assertEquals("", PaymentCredentialCipher.decrypt(rotated, oldVaultSecret))
    }

    @Test
    fun generateStrongVaultSecret_producesUniqueHighEntropyKeysAndTracksVaultStatus() {
        val key1 = PaymentCredentialCipher.generateStrongVaultSecret(32)
        val key2 = PaymentCredentialCipher.generateStrongVaultSecret(32)

        assertEquals(32, key1.length)
        assertEquals(32, key2.length)
        assertNotEquals("Generated vault secrets must be random", key1, key2)
        assertTrue(key1.all { it.isLetterOrDigit() || it == '-' || it == '_' })

        val emptyVault = PaymentGatewaySecretVault()
        assertFalse(emptyVault.hasAnySavedSecrets())
        assertFalse(emptyVault.allSecretsServerDecryptable())
        assertFalse(emptyVault.hasDeviceKeystoreOnlySecrets())

        val serverEncryptedVault = PaymentGatewaySecretVault(
            razorpayKeySecretEnc = PaymentCredentialCipher.encrypt("rzp_live_secret_1234", key1),
            paytmMerchantKeyEnc = PaymentCredentialCipher.encrypt("ptm_live_key_5678", key1)
        )
        assertTrue(serverEncryptedVault.hasAnySavedSecrets())
        assertTrue(serverEncryptedVault.allSecretsServerDecryptable())
        assertFalse(serverEncryptedVault.hasDeviceKeystoreOnlySecrets())

        val mixedVault = serverEncryptedVault.copy(
            razorpayWebhookSecretEnc = "ks1:ivBase64:cipherBase64"
        )
        assertFalse(mixedVault.allSecretsServerDecryptable())
        assertTrue(mixedVault.hasDeviceKeystoreOnlySecrets())
    }

    @Test
    fun maskSecret_hidesPrefixAndShowsTailSafely() {
        assertEquals("", PaymentCredentialCipher.maskSecret(""))
        assertEquals("••••", PaymentCredentialCipher.maskSecret("abcd"))
        assertEquals("••••••6789", PaymentCredentialCipher.maskSecret("sk_live_123456789"))
    }

    @Test
    fun razorpayAndWebhookSignatureVerification_validatesAndRejectsTampering() {
        val orderId = "order_RzpTest001"
        val paymentId = "pay_RzpTest999"
        val keySecret = "test_razorpay_secret_key"

        val expectedSig = PaymentSignatureVerifier.computeHmacSha256Hex("$orderId|$paymentId", keySecret)
        assertTrue(PaymentSignatureVerifier.verifyRazorpayPaymentSignature(orderId, paymentId, expectedSig, keySecret))
        assertFalse(PaymentSignatureVerifier.verifyRazorpayPaymentSignature(orderId, "pay_TAMPERED", expectedSig, keySecret))
        assertFalse(PaymentSignatureVerifier.verifyRazorpayPaymentSignature(orderId, paymentId, expectedSig, "wrong_secret"))

        val webhookPayload = """{"event":"payment.captured","payload":{"payment":{"entity":{"id":"pay_1"}}}}"""
        val webhookSecret = "whsec_test_9911"
        val webhookSig = PaymentSignatureVerifier.computeHmacSha256Hex(webhookPayload, webhookSecret)
        assertTrue(PaymentSignatureVerifier.verifyRazorpayWebhookSignature(webhookPayload, webhookSig, webhookSecret))
        assertFalse(PaymentSignatureVerifier.verifyRazorpayWebhookSignature(webhookPayload + " ", webhookSig, webhookSecret))
    }

    @Test
    fun paytmCanonicalString_excludesChecksumAndSortsKeys() {
        val params = mapOf(
            "TXNAMOUNT" to "274.00",
            "ORDERID" to "EMK_ORD_1001",
            "CHECKSUMHASH" to "ignored_value",
            "MID" to "EMOKART_MID"
        )
        val canonical = PaymentSignatureVerifier.buildPaytmCanonicalString(params)
        assertEquals("EMOKART_MID|EMK_ORD_1001|274.00", canonical)

        val mac = PaymentSignatureVerifier.computeHmacSha256Hex(canonical, "paytm_merchant_secret")
        assertTrue(PaymentSignatureVerifier.verifyPaytmCallbackHmac(params, mac, "paytm_merchant_secret"))
        assertFalse(PaymentSignatureVerifier.verifyPaytmCallbackHmac(params + ("TXNAMOUNT" to "1.00"), mac, "paytm_merchant_secret"))
    }

    @Test
    fun ssrfGuard_blocksInsecureAndPrivateBackendUrls() {
        assertTrue(PaymentSignatureVerifier.isSafeHttpsBackendUrl("https://payments.emokart.app"))
        assertTrue(PaymentSignatureVerifier.isSafeHttpsBackendUrl("https://us-central1-emokart.cloudfunctions.net/api"))

        assertFalse(PaymentSignatureVerifier.isSafeHttpsBackendUrl(""))
        assertFalse(PaymentSignatureVerifier.isSafeHttpsBackendUrl("http://payments.emokart.app"))
        assertFalse(PaymentSignatureVerifier.isSafeHttpsBackendUrl("https://localhost:8080"))
        assertFalse(PaymentSignatureVerifier.isSafeHttpsBackendUrl("https://127.0.0.1/pay"))
        assertFalse(PaymentSignatureVerifier.isSafeHttpsBackendUrl("https://169.254.169.254/latest/meta-data"))
        assertFalse(PaymentSignatureVerifier.isSafeHttpsBackendUrl("https://10.0.0.5/internal"))
        assertFalse(PaymentSignatureVerifier.isSafeHttpsBackendUrl("https://192.168.1.10/pay"))
        assertFalse(PaymentSignatureVerifier.isSafeHttpsBackendUrl("https://172.16.0.2/pay"))
        assertFalse(PaymentSignatureVerifier.isSafeHttpsBackendUrl("https://user:pass@payments.emokart.app"))
    }

    @Test
    fun gatewayRoutingConfig_respectsIndependentTogglesPrimaryAndCustomerChoice() {
        val bothChoiceOn = PaymentGatewayPublicConfig(
            razorpayEnabled = true,
            paytmEnabled = true,
            primaryGateway = PaymentGatewayProvider.PAYTM.code,
            allowCustomerChoice = true,
            paymentBackendBaseUrl = "https://pay.emokart.app"
        )
        assertEquals(
            listOf(PaymentGatewayProvider.PAYTM, PaymentGatewayProvider.RAZORPAY),
            bothChoiceOn.checkoutSelectableGateways()
        )
        assertEquals("https://pay.emokart.app/webhooks/razorpay", bothChoiceOn.webhookUrlFor(PaymentGatewayProvider.RAZORPAY))
        assertEquals("https://pay.emokart.app/webhooks/paytm", bothChoiceOn.webhookUrlFor(PaymentGatewayProvider.PAYTM))

        val bothChoiceOff = bothChoiceOn.copy(allowCustomerChoice = false)
        assertEquals(listOf(PaymentGatewayProvider.PAYTM), bothChoiceOff.checkoutSelectableGateways())

        val onlyRazorpay = bothChoiceOff.copy(paytmEnabled = false, razorpayEnabled = true)
        assertEquals(listOf(PaymentGatewayProvider.RAZORPAY), onlyRazorpay.checkoutSelectableGateways())

        val noneEnabled = bothChoiceOn.copy(razorpayEnabled = false, paytmEnabled = false)
        assertTrue(noneEnabled.checkoutSelectableGateways().isEmpty())

        assertEquals(GatewayEnvironmentMode.SANDBOX, bothChoiceOn.modeFor(PaymentGatewayProvider.RAZORPAY))
        assertEquals(GatewayPaymentMethod.entries, bothChoiceOn.methodsFor(PaymentGatewayProvider.RAZORPAY))
    }
}
