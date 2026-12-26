package com.example.payment

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.net.InetAddress
import java.net.URI
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Encrypts sensitive payment gateway credentials (Razorpay Key Secret, Paytm Merchant Key,
 * and Webhook Secrets) using AES-256-GCM before persisting them to Firestore.
 *
 * Key sourcing (zero hardcoded or build-time secrets):
 * 1. If an Admin-managed vault passphrase is set in the Admin Console (stored locally in
 *    hardware Android Keystore and matched to the live payment server's PAYMENT_VAULT_SECRET),
 *    derives a unique 256-bit key per ciphertext using PBKDF2WithHmacSHA256 + 16-byte random salt.
 * 2. Otherwise uses a hardware-backed Android Keystore AES-256-GCM key (`emokart_payment_vault_v1`).
 */
object PaymentCredentialCipher {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "emokart_payment_vault_v1"
    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val SALT_BYTES = 16
    private const val PBKDF2_ITERATIONS = 100_000
    private const val VAULT_SECRET_CHARSET = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"
    private val secureRandom = SecureRandom()

    fun generateStrongVaultSecret(length: Int = 32): String {
        val targetLength = length.coerceIn(16, 64)
        return buildString(targetLength) {
            repeat(targetLength) {
                append(VAULT_SECRET_CHARSET[secureRandom.nextInt(VAULT_SECRET_CHARSET.length)])
            }
        }
    }

    fun isServerDecryptable(encryptedPayload: String): Boolean =
        encryptedPayload.trim().startsWith("v1:")

    fun isDeviceKeystoreOnly(encryptedPayload: String): Boolean =
        encryptedPayload.trim().startsWith("ks1:")

    fun maskSecret(raw: String?): String {
        val clean = raw?.trim().orEmpty()
        if (clean.isBlank()) return ""
        return if (clean.length <= 4) "••••" else "••••••${clean.takeLast(4)}"
    }

    fun encrypt(plaintext: String, vaultPassphrase: String = ""): String {
        val clean = plaintext.trim()
        if (clean.isBlank()) return ""
        return if (vaultPassphrase.isNotBlank()) {
            encryptWithPassphrase(clean, vaultPassphrase)
        } else {
            encryptWithAndroidKeystore(clean)
        }
    }

    fun decrypt(encryptedPayload: String, vaultPassphrase: String = ""): String {
        val payload = encryptedPayload.trim()
        if (payload.isBlank()) return ""
        return when {
            payload.startsWith("v1:") -> decryptWithPassphrase(payload, vaultPassphrase)
            payload.startsWith("ks1:") -> decryptWithAndroidKeystore(payload)
            else -> ""
        }
    }

    /**
     * Re-encrypts an existing vault ciphertext under a new passphrase (e.g. when the Admin
     * sets or rotates PAYMENT_VAULT_SECRET inside the Admin Console). Falls back to keeping
     * the existing ciphertext untouched if decryption with the previous key fails.
     */
    fun reEncrypt(
        existingCiphertext: String,
        previousPassphrase: String,
        newPassphrase: String
    ): String {
        val clean = existingCiphertext.trim()
        if (clean.isBlank()) return ""
        val plaintext = decrypt(clean, previousPassphrase)
        if (plaintext.isBlank()) return clean
        return encrypt(plaintext, newPassphrase)
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun encryptWithPassphrase(plaintext: String, passphrase: String): String {
        require(passphrase.isNotBlank()) { "Vault passphrase is required" }
        val salt = ByteArray(SALT_BYTES).also { secureRandom.nextBytes(it) }
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val key = deriveAes256Key(passphrase, salt)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return "v1:${Base64.encode(salt)}:${Base64.encode(iv)}:${Base64.encode(cipherBytes)}"
    }

    @OptIn(ExperimentalEncodingApi::class)
    fun decryptWithPassphrase(payload: String, passphrase: String): String {
        if (passphrase.isBlank()) return ""
        val parts = payload.split(":")
        if (parts.size != 4 || parts[0] != "v1") return ""
        return runCatching {
            val salt = Base64.decode(parts[1])
            val iv = Base64.decode(parts[2])
            val cipherBytes = Base64.decode(parts[3])
            val key = deriveAes256Key(passphrase, salt)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("")
    }

    private fun deriveAes256Key(passphrase: String, salt: ByteArray): SecretKey {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }

    private fun getOrCreateKeystoreKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(KEYSTORE_ALIAS, null) as? SecretKey
        if (existing != null) return existing
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEYSTORE_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun encryptWithAndroidKeystore(plaintext: String): String {
        val key = getOrCreateKeystoreKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return "ks1:${Base64.encode(iv)}:${Base64.encode(cipherBytes)}"
    }

    @OptIn(ExperimentalEncodingApi::class)
    private fun decryptWithAndroidKeystore(payload: String): String {
        val parts = payload.split(":")
        if (parts.size != 3 || parts[0] != "ks1") return ""
        return runCatching {
            val iv = Base64.decode(parts[1])
            val cipherBytes = Base64.decode(parts[2])
            val key = getOrCreateKeystoreKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrDefault("")
    }
}

/**
 * Cryptographic signature verification and SSRF-safe URL validation utilities
 * for Razorpay (HMAC-SHA256) and Paytm (sorted-parameter HMAC/checksum verification).
 */
object PaymentSignatureVerifier {

    fun computeHmacSha256Hex(payload: String, secret: String): String {
        if (payload.isEmpty() || secret.isEmpty()) return ""
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val digest = mac.doFinal(payload.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun constantTimeEquals(a: String, b: String): Boolean {
        if (a.isEmpty() || b.isEmpty()) return false
        return MessageDigest.isEqual(
            a.trim().lowercase().toByteArray(Charsets.UTF_8),
            b.trim().lowercase().toByteArray(Charsets.UTF_8)
        )
    }

    /**
     * Verifies Razorpay checkout callback signature:
     * `HMAC-SHA256(razorpay_order_id + "|" + razorpay_payment_id, key_secret)`
     */
    fun verifyRazorpayPaymentSignature(
        gatewayOrderId: String,
        gatewayPaymentId: String,
        receivedSignature: String,
        keySecret: String
    ): Boolean {
        if (gatewayOrderId.isBlank() || gatewayPaymentId.isBlank() || receivedSignature.isBlank() || keySecret.isBlank()) {
            return false
        }
        val expected = computeHmacSha256Hex("${gatewayOrderId.trim()}|${gatewayPaymentId.trim()}", keySecret)
        return constantTimeEquals(expected, receivedSignature)
    }

    /**
     * Verifies Razorpay asynchronous webhook `X-Razorpay-Signature` header against raw JSON body.
     */
    fun verifyRazorpayWebhookSignature(
        rawWebhookBody: String,
        webhookSignatureHeader: String,
        webhookSecret: String
    ): Boolean {
        if (rawWebhookBody.isBlank() || webhookSignatureHeader.isBlank() || webhookSecret.isBlank()) {
            return false
        }
        val expected = computeHmacSha256Hex(rawWebhookBody, webhookSecret)
        return constantTimeEquals(expected, webhookSignatureHeader)
    }

    /**
     * Builds canonical sorted pipe-delimited string for Paytm parameter verification.
     */
    fun buildPaytmCanonicalString(params: Map<String, String>): String =
        params.entries
            .filter { !it.key.equals("CHECKSUMHASH", ignoreCase = true) }
            .sortedBy { it.key }
            .joinToString("|") { (_, v) ->
                if (v.equals("null", ignoreCase = true)) "" else v.trim()
            }

    /**
     * Verifies Paytm webhook/callback HMAC-SHA256 signature over canonical sorted parameters.
     */
    fun verifyPaytmCallbackHmac(
        params: Map<String, String>,
        receivedSignature: String,
        webhookSecret: String
    ): Boolean {
        if (params.isEmpty() || receivedSignature.isBlank() || webhookSecret.isBlank()) return false
        val canonical = buildPaytmCanonicalString(params)
        val expected = computeHmacSha256Hex(canonical, webhookSecret)
        return constantTimeEquals(expected, receivedSignature)
    }

    /**
     * Validates that the Admin-configured payment backend base URL uses HTTPS
     * and does not target loopback, link-local metadata, or private RFC1918 networks (SSRF protection).
     */
    fun isSafeHttpsBackendUrl(rawUrl: String?): Boolean {
        val trimmed = rawUrl?.trim().orEmpty()
        if (trimmed.isBlank()) return false
        val uri = runCatching { URI(trimmed) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        if (!uri.userInfo.isNullOrBlank()) return false
        val host = uri.host?.trim()?.lowercase().orEmpty()
        if (host.isBlank() || !host.contains(".")) return false
        if (host == "localhost" || host.endsWith(".local") || host.endsWith(".internal")) return false
        if (isPrivateOrLoopbackHostLiteral(host)) return false
        return true
    }

    internal fun isPrivateOrLoopbackHostLiteral(host: String): Boolean {
        val clean = host.trim().removePrefix("[").removeSuffix("]")
        if (clean == "localhost" || clean == "::1" || clean == "0.0.0.0") return true
        val ipv4 = Regex("""^(\d{1,3})\.(\d{1,3})\.(\d{1,3})\.(\d{1,3})$""").matchEntire(clean)
        if (ipv4 != null) {
            val octets = ipv4.groupValues.drop(1).mapNotNull { it.toIntOrNull() }
            if (octets.size != 4 || octets.any { it !in 0..255 }) return true
            val (a, b) = octets[0] to octets[1]
            if (a == 127 || a == 10 || a == 0) return true
            if (a == 169 && b == 254) return true
            if (a == 192 && b == 168) return true
            if (a == 172 && b in 16..31) return true
        }
        return false
    }

    /**
     * Resolves DNS before making outbound HTTPS requests to ensure host does not resolve
     * to loopback, private, or link-local metadata addresses.
     */
    fun verifyResolvedHostNotPrivate(rawUrl: String): Boolean {
        if (!isSafeHttpsBackendUrl(rawUrl)) return false
        return runCatching {
            val uri = URI(rawUrl.trim())
            val addresses = InetAddress.getAllByName(uri.host)
            addresses.isNotEmpty() && addresses.none { addr ->
                addr.isLoopbackAddress ||
                    addr.isAnyLocalAddress ||
                    addr.isLinkLocalAddress ||
                    addr.isSiteLocalAddress ||
                    addr.isMulticastAddress
            }
        }.getOrDefault(false)
    }
}
