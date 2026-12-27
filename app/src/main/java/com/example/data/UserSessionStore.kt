package com.example.data

import android.content.Context
import androidx.core.content.edit
import com.example.payment.PaymentCredentialCipher
import com.example.ui.theme.AppThemeMode

data class StoredUserSession(
    val accountId: String,
    val sessionUid: String,
    val pinCode: String = ""
)

data class StoredLocation(
    val pinCode: String,
    val locality: String,
    val fullAddress: String,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0
)

data class LocalNotificationCursor(
    val lastSeenNotificationId: String = "",
    val lastReadAtMillis: Long = 0L,
    val lastSessionTimestampMillis: Long = 0L,
    val seenNotificationIds: Set<String> = emptySet(),
    val lastOrderStatuses: Map<String, String> = emptyMap()
)

class UserSessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(accountId: String, sessionUid: String, pinCode: String = "") {
        prefs.edit {
            putString(KEY_ACCOUNT_ID, accountId)
            putString(KEY_SESSION_UID, sessionUid)
            putString(KEY_PIN_CODE, pinCode)
        }
    }

    fun load(): StoredUserSession? {
        val accId = prefs.getString(KEY_ACCOUNT_ID, null)?.trim().orEmpty()
        val uid = prefs.getString(KEY_SESSION_UID, null)?.trim().orEmpty()
        if (accId.isBlank() || uid.isBlank()) return null
        val pin = prefs.getString(KEY_PIN_CODE, null)?.trim().orEmpty()
        return StoredUserSession(accountId = accId, sessionUid = uid, pinCode = pin)
    }

    fun saveSelectedLocation(location: StoredLocation) {
        val cleanPin = location.pinCode.trim()
        if (cleanPin.isBlank() && location.fullAddress.isBlank()) {
            clearSelectedLocation()
            return
        }
        prefs.edit {
            putString(KEY_SAVED_LOC_PIN, cleanPin)
            putString(KEY_SAVED_LOC_LOCALITY, location.locality.trim())
            putString(KEY_SAVED_LOC_ADDRESS, location.fullAddress.trim())
            putString(KEY_SAVED_LOC_LAT, location.latitude.toString())
            putString(KEY_SAVED_LOC_LNG, location.longitude.toString())
        }
    }

    fun loadSelectedLocation(): StoredLocation? {
        val pin = prefs.getString(KEY_SAVED_LOC_PIN, null)?.trim().orEmpty()
        val locality = prefs.getString(KEY_SAVED_LOC_LOCALITY, null)?.trim().orEmpty()
        val address = prefs.getString(KEY_SAVED_LOC_ADDRESS, null)?.trim().orEmpty()
        if (pin.isBlank() && address.isBlank()) return null
        val lat = prefs.getString(KEY_SAVED_LOC_LAT, null)?.toDoubleOrNull() ?: 0.0
        val lng = prefs.getString(KEY_SAVED_LOC_LNG, null)?.toDoubleOrNull() ?: 0.0
        return StoredLocation(
            pinCode = pin,
            locality = locality,
            fullAddress = address,
            latitude = lat,
            longitude = lng
        )
    }

    fun clearSelectedLocation() {
        prefs.edit {
            remove(KEY_SAVED_LOC_PIN)
            remove(KEY_SAVED_LOC_LOCALITY)
            remove(KEY_SAVED_LOC_ADDRESS)
            remove(KEY_SAVED_LOC_LAT)
            remove(KEY_SAVED_LOC_LNG)
        }
    }

    fun saveLanguage(languageCode: String) {
        prefs.edit { putString(KEY_LANGUAGE, languageCode.trim().lowercase().ifBlank { "en" }) }
    }

    fun loadLanguage(): String {
        return prefs.getString(KEY_LANGUAGE, "en")?.trim()?.lowercase().orEmpty().ifBlank { "en" }
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit { putString(KEY_THEME_MODE, mode.code) }
    }

    fun loadThemeMode(): AppThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.DAY.code)
        return AppThemeMode.fromCode(raw)
    }

    /**
     * Encrypts the Admin's PAYMENT_VAULT_SECRET using hardware-backed Android Keystore (ks1:...)
     * so it is never stored in plaintext locally or synced alongside the Firestore ciphertext vault.
     */
    fun savePaymentVaultSecret(rawSecret: String) {
        val clean = rawSecret.trim()
        if (clean.isBlank()) {
            prefs.edit {
                remove(KEY_PAYMENT_VAULT_SECRET_ENC)
                remove(KEY_PAYMENT_VAULT_SECRET_MASK)
            }
            return
        }
        val wrapped = PaymentCredentialCipher.encrypt(clean, vaultPassphrase = "")
        val mask = PaymentCredentialCipher.maskSecret(clean)
        prefs.edit {
            putString(KEY_PAYMENT_VAULT_SECRET_ENC, wrapped)
            putString(KEY_PAYMENT_VAULT_SECRET_MASK, mask)
        }
    }

    fun loadPaymentVaultSecret(): String {
        val enc = prefs.getString(KEY_PAYMENT_VAULT_SECRET_ENC, null)?.trim().orEmpty()
        if (enc.isBlank()) return ""
        return PaymentCredentialCipher.decrypt(enc, vaultPassphrase = "")
    }

    fun loadPaymentVaultSecretMask(): String {
        return prefs.getString(KEY_PAYMENT_VAULT_SECRET_MASK, null)?.trim().orEmpty()
    }

    fun hasLocalPaymentVaultSecret(): Boolean {
        return !prefs.getString(KEY_PAYMENT_VAULT_SECRET_ENC, null).isNullOrBlank()
    }

    /**
     * Encrypts the Admin's Fast2SMS API key using hardware-backed Android Keystore (ks1:...)
     * so it is never stored in plaintext locally and allows instant live OTP testing from Admin.
     */
    fun saveFast2SmsApiKey(rawKey: String) {
        val clean = rawKey.trim()
        if (clean.isBlank()) {
            prefs.edit {
                remove(KEY_FAST2SMS_API_KEY_ENC)
                remove(KEY_FAST2SMS_API_KEY_MASK)
            }
            return
        }
        val wrapped = PaymentCredentialCipher.encrypt(clean, vaultPassphrase = "")
        val mask = PaymentCredentialCipher.maskSecret(clean)
        prefs.edit {
            putString(KEY_FAST2SMS_API_KEY_ENC, wrapped)
            putString(KEY_FAST2SMS_API_KEY_MASK, mask)
        }
    }

    fun loadFast2SmsApiKey(): String {
        val enc = prefs.getString(KEY_FAST2SMS_API_KEY_ENC, null)?.trim().orEmpty()
        if (enc.isBlank()) return ""
        return PaymentCredentialCipher.decrypt(enc, vaultPassphrase = "")
    }

    fun loadFast2SmsApiKeyMask(): String {
        return prefs.getString(KEY_FAST2SMS_API_KEY_MASK, null)?.trim().orEmpty()
    }

    fun hasLocalFast2SmsApiKey(): Boolean {
        return !prefs.getString(KEY_FAST2SMS_API_KEY_ENC, null).isNullOrBlank()
    }

    /**
     * Per-user persisted notification cursor & deduplication state.
     * Scoped strictly by [uid] so switching accounts or logging out never leaks seen state
     * or replays old notifications when a user signs back in.
     */
    fun loadNotificationState(uid: String): LocalNotificationCursor {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return LocalNotificationCursor()
        val p = notifKeyPrefix(cleanUid)
        val lastSeenId = prefs.getString("${p}last_seen_id", "")?.trim().orEmpty()
        val lastReadAt = prefs.getLong("${p}last_read_at", 0L).coerceAtLeast(0L)
        val lastSessionTs = prefs.getLong("${p}last_session_ts", 0L).coerceAtLeast(0L)
        val seenRaw = prefs.getString("${p}seen_ids", "").orEmpty()
        val seenSet = if (seenRaw.isBlank()) {
            emptySet()
        } else {
            seenRaw.split(',').map { it.trim() }.filter { it.isNotBlank() }.toSet()
        }
        val statusRaw = prefs.getString("${p}order_statuses", "").orEmpty()
        val statusMap = buildMap {
            if (statusRaw.isNotBlank()) {
                statusRaw.split(';').forEach { entry ->
                    val idx = entry.indexOf('=')
                    if (idx > 0 && idx < entry.lastIndex) {
                        val orderId = entry.substring(0, idx).trim()
                        val st = entry.substring(idx + 1).trim()
                        if (orderId.isNotBlank() && st.isNotBlank()) put(orderId, st)
                    }
                }
            }
        }
        return LocalNotificationCursor(
            lastSeenNotificationId = lastSeenId,
            lastReadAtMillis = lastReadAt,
            lastSessionTimestampMillis = lastSessionTs,
            seenNotificationIds = seenSet,
            lastOrderStatuses = statusMap
        )
    }

    fun saveNotificationState(uid: String, cursor: LocalNotificationCursor) {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return
        val p = notifKeyPrefix(cleanUid)
        // Bound stored collections so SharedPreferences stays fast and lightweight
        val boundedSeen = cursor.seenNotificationIds.toList().takeLast(MAX_PERSISTED_SEEN_IDS)
        val boundedStatuses = cursor.lastOrderStatuses.entries.toList().takeLast(MAX_PERSISTED_ORDER_STATUSES)
        val statusEncoded = boundedStatuses.joinToString(";") { (k, v) ->
            "${k.replace(";", "").replace("=", "")}=${v.replace(";", "").replace("=", "")}"
        }
        prefs.edit {
            putString("${p}last_seen_id", cursor.lastSeenNotificationId.take(128))
            putLong("${p}last_read_at", cursor.lastReadAtMillis.coerceAtLeast(0L))
            putLong("${p}last_session_ts", cursor.lastSessionTimestampMillis.coerceAtLeast(0L))
            putString("${p}seen_ids", boundedSeen.joinToString(","))
            putString("${p}order_statuses", statusEncoded)
        }
    }

    fun recordLastSessionTimestamp(uid: String, timestampMillis: Long = System.currentTimeMillis()) {
        val cleanUid = uid.trim()
        if (cleanUid.isBlank()) return
        val p = notifKeyPrefix(cleanUid)
        val existing = prefs.getLong("${p}last_session_ts", 0L)
        if (timestampMillis > existing) {
            prefs.edit { putLong("${p}last_session_ts", timestampMillis) }
        }
    }

    private fun notifKeyPrefix(uid: String): String = "notif_state_${uid.hashCode()}_${uid.take(24)}_"

    fun clear() {
        val lang = loadLanguage()
        val theme = loadThemeMode()
        val savedLoc = loadSelectedLocation()
        val vaultEnc = prefs.getString(KEY_PAYMENT_VAULT_SECRET_ENC, null)
        val vaultMask = prefs.getString(KEY_PAYMENT_VAULT_SECRET_MASK, null)
        val f2sEnc = prefs.getString(KEY_FAST2SMS_API_KEY_ENC, null)
        val f2sMask = prefs.getString(KEY_FAST2SMS_API_KEY_MASK, null)
        prefs.edit {
            remove(KEY_ACCOUNT_ID)
            remove(KEY_SESSION_UID)
            remove(KEY_PIN_CODE)
            putString(KEY_LANGUAGE, lang)
            putString(KEY_THEME_MODE, theme.code)
            if (savedLoc != null) {
                putString(KEY_SAVED_LOC_PIN, savedLoc.pinCode)
                putString(KEY_SAVED_LOC_LOCALITY, savedLoc.locality)
                putString(KEY_SAVED_LOC_ADDRESS, savedLoc.fullAddress)
                putString(KEY_SAVED_LOC_LAT, savedLoc.latitude.toString())
                putString(KEY_SAVED_LOC_LNG, savedLoc.longitude.toString())
            }
            if (!vaultEnc.isNullOrBlank()) putString(KEY_PAYMENT_VAULT_SECRET_ENC, vaultEnc)
            if (!vaultMask.isNullOrBlank()) putString(KEY_PAYMENT_VAULT_SECRET_MASK, vaultMask)
            if (!f2sEnc.isNullOrBlank()) putString(KEY_FAST2SMS_API_KEY_ENC, f2sEnc)
            if (!f2sMask.isNullOrBlank()) putString(KEY_FAST2SMS_API_KEY_MASK, f2sMask)
        }
    }

    companion object {
        private const val PREFS_NAME = "emokart_user_session"
        private const val KEY_ACCOUNT_ID = "account_id"
        private const val KEY_SESSION_UID = "session_uid"
        private const val KEY_PIN_CODE = "pin_code"
        private const val KEY_SAVED_LOC_PIN = "saved_location_pin"
        private const val KEY_SAVED_LOC_LOCALITY = "saved_location_locality"
        private const val KEY_SAVED_LOC_ADDRESS = "saved_location_address"
        private const val KEY_SAVED_LOC_LAT = "saved_location_lat"
        private const val KEY_SAVED_LOC_LNG = "saved_location_lng"
        private const val KEY_LANGUAGE = "preferred_language"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_PAYMENT_VAULT_SECRET_ENC = "admin_payment_vault_secret_enc"
        private const val KEY_PAYMENT_VAULT_SECRET_MASK = "admin_payment_vault_secret_mask"
        private const val KEY_FAST2SMS_API_KEY_ENC = "admin_fast2sms_api_key_enc"
        private const val KEY_FAST2SMS_API_KEY_MASK = "admin_fast2sms_api_key_mask"
        private const val MAX_PERSISTED_SEEN_IDS = 250
        private const val MAX_PERSISTED_ORDER_STATUSES = 100
    }
}
