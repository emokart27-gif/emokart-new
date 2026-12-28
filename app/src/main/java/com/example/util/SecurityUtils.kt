package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import com.google.firebase.Timestamp
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object PasswordHasher {
    const val DEFAULT_ADMIN_USERNAME = "EmoKart@Admin"
    private const val DEFAULT_ADMIN_SALT = "emokart_adm_salt_2026"
    private const val DEFAULT_ADMIN_HASH =
        "e31fe230176c86a6fc51506850e33d4905bc1184a367cc5f3095e51ca54c699a"

    fun generateSalt(): String {
        val bytes = ByteArray(12)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$salt:$password".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String, salt: String, expectedHash: String): Boolean {
        if (password.isBlank() || salt.isBlank() || expectedHash.isBlank()) return false
        val actual = hashPassword(password, salt).toByteArray(Charsets.UTF_8)
        val expected = expectedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    fun verifyDefaultAdminCredentials(username: String, password: String): Boolean {
        return username.trim() == DEFAULT_ADMIN_USERNAME &&
            verifyPassword(password, DEFAULT_ADMIN_SALT, DEFAULT_ADMIN_HASH)
    }

    fun defaultAdminCredentialsPair(): Pair<String, String> =
        DEFAULT_ADMIN_SALT to DEFAULT_ADMIN_HASH

    // Developer & Play Console Review credentials (isolated review console for Admin — NEVER grants live Firestore Admin privileges)
    const val DEV_BYPASS_USER_ID = "8093432712"
    const val DEV_BYPASS_ACCOUNT_ID = "acc_dev_test_8093432712"
    const val DEV_BYPASS_AUTH_UID = "usr_dev_test_8093432712"
    const val DEV_BYPASS_VENDOR_ID = "ven_dev_test_8093432712"
    private const val DEV_BYPASS_SALT = "emokart_dev_bypass_2026"
    private const val DEV_BYPASS_HASH =
        "0921ce362f635776a02b2671d1f3accfda0d1eb98ad9fb0c61bc10b6c204af5f"

    fun devBypassAccountId(role: String): String = when (role.trim().uppercase()) {
        "VENDOR" -> "${DEV_BYPASS_ACCOUNT_ID}_vendor"
        "PARTNER" -> "${DEV_BYPASS_ACCOUNT_ID}_partner"
        else -> DEV_BYPASS_ACCOUNT_ID
    }

    fun devBypassAuthUid(role: String): String = when (role.trim().uppercase()) {
        "VENDOR" -> "${DEV_BYPASS_AUTH_UID}_vendor"
        "PARTNER" -> "${DEV_BYPASS_AUTH_UID}_partner"
        else -> DEV_BYPASS_AUTH_UID
    }

    fun isDeveloperBypassUserId(identifier: String): Boolean {
        val trimmed = identifier.trim()
        val normalized = FormatUtils.normalizeIndianWhatsApp(trimmed)
        return trimmed == DEV_BYPASS_USER_ID || normalized == DEV_BYPASS_USER_ID
    }

    fun verifyDeveloperBypassCredentials(userId: String, password: String): Boolean {
        if (!isDeveloperBypassUserId(userId)) return false
        return verifyPassword(password.trim(), DEV_BYPASS_SALT, DEV_BYPASS_HASH)
    }

    /**
     * Developer & Google Play Review Admin verification (salted SHA-256 hash).
     * Opens the isolated in-memory review Admin Console without requiring Google Sign-In
     * and without granting live production Firestore Admin privileges.
     */
    fun verifyDemoAdminCredentials(username: String, password: String): Boolean =
        verifyDeveloperBypassCredentials(username, password)

    fun developerBypassSaltAndHash(): Pair<String, String> =
        DEV_BYPASS_SALT to DEV_BYPASS_HASH
}

object ImageUtils {
    private fun calculateInSampleSize(srcWidth: Int, srcHeight: Int, reqSize: Int): Int {
        var inSampleSize = 1
        if (srcHeight > reqSize || srcWidth > reqSize) {
            val halfHeight = srcHeight / 2
            val halfWidth = srcWidth / 2
            while ((halfHeight / inSampleSize) >= reqSize && (halfWidth / inSampleSize) >= reqSize) {
                inSampleSize *= 2
            }
        }
        return inSampleSize.coerceAtLeast(1)
    }

    fun encodeUriToBase64(context: Context, uri: Uri, maxDim: Int = 420): String? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            } ?: return null

            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                    calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
                } else {
                    1
                }
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val original = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, decodeOpts)
            } ?: return null

            val scale = minOf(
                maxDim.toFloat() / original.width.coerceAtLeast(1),
                maxDim.toFloat() / original.height.coerceAtLeast(1),
                1f
            )
            val targetW = (original.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (original.height * scale).roundToInt().coerceAtLeast(1)
            val resized = if (targetW == original.width && targetH == original.height) {
                original
            } else {
                original.scale(targetW, targetH)
            }
            val out = ByteArrayOutputStream()
            resized.compress(Bitmap.CompressFormat.JPEG, 72, out)
            if (resized !== original) {
                resized.recycle()
            }
            original.recycle()
            val bytes = out.toByteArray()
            Base64.encodeToString(bytes, Base64.NO_WRAP)
        } catch (_: Throwable) {
            null
        }
    }

    private val decodedBitmapCache = LruCache<String, ImageBitmap>(48)

    fun decodeBase64ToImageBitmap(base64: String?): ImageBitmap? {
        if (base64.isNullOrBlank()) return null
        val cacheKey = "${base64.length}_${base64.hashCode()}"
        decodedBitmapCache.get(cacheKey)?.let { return it }
        return try {
            val clean = base64.substringAfter("base64,", base64)
            val bytes = Base64.decode(clean, Base64.DEFAULT)
            if (bytes.isEmpty()) return null
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val decodeOpts = BitmapFactory.Options().apply {
                if (bounds.outWidth > 1024 || bounds.outHeight > 1024) {
                    inSampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1024)
                }
            }
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)?.asImageBitmap()
            if (bitmap != null) {
                decodedBitmapCache.put(cacheKey, bitmap)
            }
            bitmap
        } catch (_: Throwable) {
            null
        }
    }
}

object GeoUtils {
    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }

    fun estimateEtaMinutes(distanceKm: Double): Int {
        return max(4, (distanceKm * 3.5 + 4).roundToInt())
    }
}

object FormatUtils {
    private val indianLocale: Locale = Locale.Builder().setLanguage("en").setRegion("IN").build()
    private val inrFormatLocal = object : ThreadLocal<NumberFormat>() {
        override fun initialValue(): NumberFormat = NumberFormat.getCurrencyInstance(indianLocale)
    }
    private val dateFormatLocal = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue(): SimpleDateFormat = SimpleDateFormat("dd MMM, hh:mm a", indianLocale)
    }

    fun inr(amount: Double): String {
        val safeAmount = if (amount.isFinite()) amount else 0.0
        return runCatching { inrFormatLocal.get()?.format(safeAmount) }.getOrNull()
            ?: "₹${String.format(Locale.US, "%.2f", safeAmount)}"
    }

    fun dateTime(ts: Timestamp?): String {
        val d = ts?.toDate() ?: return "Just now"
        return runCatching { dateFormatLocal.get()?.format(d) }.getOrNull() ?: "Just now"
    }

    fun isValidIndianPin(pin: String): Boolean =
        pin.trim().length == 6 && pin.trim().all { it.isDigit() }

    /**
     * Normalizes an Indian WhatsApp number by removing spaces, dashes, leading '+',
     * and optional '91' country code or leading '0', returning the 10-digit national number
     * when valid (starts with 6-9), or empty string if invalid.
     */
    fun normalizeIndianWhatsApp(raw: String): String {
        val digits = raw.filter { it.isDigit() }
        val tenDigits = when {
            digits.length == 12 && digits.startsWith("91") -> digits.substring(2)
            digits.length == 11 && digits.startsWith("0") -> digits.substring(1)
            digits.length == 10 -> digits
            else -> return ""
        }
        return if (tenDigits.length == 10 && tenDigits.first() in '6'..'9') tenDigits else ""
    }

    fun isValidIndianWhatsApp(raw: String): Boolean =
        normalizeIndianWhatsApp(raw).isNotEmpty()

    fun formatIndianWhatsAppDisplay(raw: String): String {
        val norm = normalizeIndianWhatsApp(raw)
        return if (norm.isNotEmpty()) "+91 $norm" else raw.trim()
    }
}
