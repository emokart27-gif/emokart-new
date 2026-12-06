package com.example.data

import android.content.Context
import com.example.payment.PaymentCredentialCipher
import com.example.ui.theme.AppThemeMode

data class StoredUserSession(
    val accountId: String,
    val sessionUid: String,
    val pinCode: String = ""
)

class UserSessionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun save(accountId: String, sessionUid: String, pinCode: String = "") {
        prefs.edit()
            .putString(KEY_ACCOUNT_ID, accountId)
            .putString(KEY_SESSION_UID, sessionUid)
            .putString(KEY_PIN_CODE, pinCode)
            .apply()
    }

    fun load(): StoredUserSession? {
        val accId = prefs.getString(KEY_ACCOUNT_ID, null)?.trim().orEmpty()
        val uid = prefs.getString(KEY_SESSION_UID, null)?.trim().orEmpty()
        if (accId.isBlank() || uid.isBlank()) return null
        val pin = prefs.getString(KEY_PIN_CODE, null)?.trim().orEmpty()
        return StoredUserSession(accountId = accId, sessionUid = uid, pinCode = pin)
    }

    fun saveLanguage(languageCode: String) {
        prefs.edit().putString(KEY_LANGUAGE, languageCode.trim().lowercase().ifBlank { "en" }).apply()
    }

    fun loadLanguage(): String {
        return prefs.getString(KEY_LANGUAGE, "en")?.trim()?.lowercase().orEmpty().ifBlank { "en" }
    }

    fun saveThemeMode(mode: AppThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.code).apply()
    }

    fun loadThemeMode(): AppThemeMode {
        val raw = prefs.getString(KEY_THEME_MODE, AppThemeMode.SYSTEM.code)
        return AppThemeMode.fromCode(raw)
    }

    /**
     * Encrypts the Admin's PAYMENT_VAULT_SECRET using hardware-backed Android Keystore (ks1:...)
     * so it is never stored in plaintext locally or synced alongside the Firestore ciphertext vault.
     */
    fun savePaymentVaultSecret(rawSecret: String) {
        val clean = rawSecret.trim()
        if (clean.isBlank()) {
            prefs.edit()
                .remove(KEY_PAYMENT_VAULT_SECRET_ENC)
                .remove(KEY_PAYMENT_VAULT_SECRET_MASK)
                .apply()
            return
        }
        val wrapped = PaymentCredentialCipher.encrypt(clean, vaultPassphrase = "")
        val mask = PaymentCredentialCipher.maskSecret(clean)
        prefs.edit()
            .putString(KEY_PAYMENT_VAULT_SECRET_ENC, wrapped)
            .putString(KEY_PAYMENT_VAULT_SECRET_MASK, mask)
            .apply()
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

    fun clear() {
        val lang = loadLanguage()
        val theme = loadThemeMode()
        val vaultEnc = prefs.getString(KEY_PAYMENT_VAULT_SECRET_ENC, null)
        val vaultMask = prefs.getString(KEY_PAYMENT_VAULT_SECRET_MASK, null)
        prefs.edit()
            .remove(KEY_ACCOUNT_ID)
            .remove(KEY_SESSION_UID)
            .remove(KEY_PIN_CODE)
            .putString(KEY_LANGUAGE, lang)
            .putString(KEY_THEME_MODE, theme.code)
            .apply {
                if (!vaultEnc.isNullOrBlank()) putString(KEY_PAYMENT_VAULT_SECRET_ENC, vaultEnc)
                if (!vaultMask.isNullOrBlank()) putString(KEY_PAYMENT_VAULT_SECRET_MASK, vaultMask)
            }
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "emokart_user_session"
        private const val KEY_ACCOUNT_ID = "account_id"
        private const val KEY_SESSION_UID = "session_uid"
        private const val KEY_PIN_CODE = "pin_code"
        private const val KEY_LANGUAGE = "preferred_language"
        private const val KEY_THEME_MODE = "app_theme_mode"
        private const val KEY_PAYMENT_VAULT_SECRET_ENC = "admin_payment_vault_secret_enc"
        private const val KEY_PAYMENT_VAULT_SECRET_MASK = "admin_payment_vault_secret_mask"
    }
}
