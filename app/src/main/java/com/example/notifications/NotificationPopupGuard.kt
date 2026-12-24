package com.example.notifications

import android.util.Log
import com.example.BuildConfig
import com.example.model.AppNotification

/**
 * Deterministic, side-effect-free live notification popup evaluator.
 *
 * Strictly separates historical Inbox items from real-time popups / OS alerts so that:
 * 1. Historical notifications fetched on launch or listener attach never replay.
 * 2. Already-seen, read, dismissed, expired, role-mismatched, or duplicate-key alerts are skipped.
 * 3. Order alerts only fire when an order's status actually advances beyond the last cached status.
 * 4. Debug builds emit concise skip/show diagnostics (compiled as a no-op in release builds).
 */
object NotificationPopupGuard {

    private const val TAG = "EmoKartNotifGuard"

    /** Retention window beyond which notifications are inbox-only and never pop up (24 hours). */
    const val RETENTION_WINDOW_MILLIS: Long = 24L * 60L * 60L * 1000L

    /** Short TTL for transient live order status alerts so delayed messages don't flood on launch (15 minutes). */
    const val TRANSIENT_ORDER_ALERT_TTL_MILLIS: Long = 15L * 60L * 1000L

    /** Default TTL for non-transient alerts (e.g. payout/account updates, 6 hours). */
    const val GENERAL_ALERT_TTL_MILLIS: Long = 6L * 60L * 60L * 1000L

    val ORDER_STATUS_TYPES: Set<String> = setOf(
        "PLACED",
        "ACCEPTED",
        "PREPARING",
        "READY",
        "READY_FOR_PICKUP",
        "DRIVER_ASSIGNED",
        "REACHED_SHOP",
        "PICKED_UP",
        "OUT_FOR_DELIVERY",
        "ARRIVED",
        "DELIVERED",
        "CANCELLED",
        "ORDER_CANCELLED",
        "REFUNDED",
        "REJECTED",
        "NEW_ORDER",
        "ORDER_OFFER"
    )

    val URGENT_ACCEPTANCE_TYPES: Set<String> = setOf(
        "NEW_ORDER",
        "ORDER_OFFER"
    )

    val TERMINAL_ORDER_STATUSES: Set<String> = setOf(
        "DELIVERED",
        "CANCELLED",
        "REFUNDED",
        "REJECTED"
    )

    val VENDOR_GOVERNANCE_TYPES: Set<String> = setOf(
        "STORE_OVERRIDE_CHANGED",
        "MENU_POLICY_UPDATED",
        "COMPLIANCE_VERIFIED",
        "VENDOR_APPROVED",
        "VENDOR_REJECTED",
        "VENDOR_SUSPENDED",
        "VENDOR_REACTIVATED",
        "MENU_CHANGE_APPROVED",
        "MENU_CHANGE_REJECTED"
    )

    /**
     * Routine admin configuration / store-override updates stay quietly inside the in-app
     * Notification Center instead of interrupting the Android OS notification tray.
     */
    val INBOX_ONLY_NOTIFICATION_TYPES: Set<String> = setOf(
        "STORE_OVERRIDE_CHANGED",
        "MENU_POLICY_UPDATED",
        "COMPLIANCE_VERIFIED"
    )

    private const val DEV_TEST_VENDOR_ID = "ven_dev_test_8093432712"

    enum class SkipReason(val code: String) {
        NO_ACTIVE_SESSION("no_active_session"),
        RECIPIENT_MISMATCH("recipient_mismatch"),
        INITIAL_SNAPSHOT_REPLAY("initial_snapshot_replay"),
        ALREADY_READ_OR_DISMISSED("already_read_or_dismissed"),
        ALREADY_SEEN("already_seen"),
        OLDER_THAN_CUTOFF("older_than_cutoff"),
        EXPIRED_TTL("expired_ttl"),
        ROLE_MISMATCH("role_mismatch"),
        INBOX_ONLY_TYPE("inbox_only_type"),
        DUPLICATE_KEY("duplicate_key"),
        UNCHANGED_ORDER_STATUS("unchanged_order_status")
    }

    data class LiveNotificationAlert(
        val notificationId: String,
        val orderId: String,
        val orderStatus: String,
        val collapseKey: String,
        val osNotificationTag: String,
        val osNotificationId: Int,
        val title: String,
        val body: String,
        val type: String,
        val expiresAtMillis: Long,
        val timeoutAfterMillis: Long,
        val targetRole: String = ""
    )

    sealed interface PopupDecision {
        data class Show(val alert: LiveNotificationAlert) : PopupDecision
        data class Skip(val reason: SkipReason, val collapseKey: String) : PopupDecision
    }

    fun isOrderStatusNotification(type: String, orderStatus: String = ""): Boolean {
        val candidate = orderStatus.ifBlank { type }.trim().uppercase()
        return candidate in ORDER_STATUS_TYPES
    }

    fun isUrgentAcceptanceAlert(type: String, targetRole: String = ""): Boolean {
        val normalizedType = type.trim().uppercase()
        val normalizedRole = targetRole.trim().uppercase()
        if (normalizedRole.isNotEmpty() && normalizedRole !in setOf("VENDOR", "PARTNER")) {
            return false
        }
        if (normalizedType in URGENT_ACCEPTANCE_TYPES) return true
        return normalizedRole in setOf("VENDOR", "PARTNER") && normalizedType == "PLACED"
    }

    fun extractOrderStatus(notif: AppNotification): String {
        val explicit = notif.orderStatus.trim().uppercase()
        if (explicit.isNotBlank()) return explicit
        val normalizedType = notif.type.trim().uppercase()
        return when (normalizedType) {
            "ORDER_CANCELLED" -> "CANCELLED"
            in ORDER_STATUS_TYPES -> normalizedType
            else -> ""
        }
    }

    fun computeCollapseKey(notif: AppNotification): String {
        if (notif.collapseKey.isNotBlank()) return notif.collapseKey.trim()
        val status = extractOrderStatus(notif)
        return when {
            notif.orderId.isNotBlank() && status.isNotBlank() ->
                "order_${notif.orderId.trim()}_${status}"
            notif.orderId.isNotBlank() ->
                "order_${notif.orderId.trim()}_${notif.type.trim().uppercase().ifBlank { "UPDATE" }}"
            else ->
                "notif_${notif.id.ifBlank { notif.title.hashCode().toString() }}"
        }
    }

    fun computeDefaultTtlMillis(type: String, orderStatus: String = ""): Long {
        return if (isOrderStatusNotification(type, orderStatus)) {
            TRANSIENT_ORDER_ALERT_TTL_MILLIS
        } else {
            GENERAL_ALERT_TTL_MILLIS
        }
    }

    /**
     * Deterministic OS tray tag & ID per order so Android replaces stale status banners
     * for the same order instead of stacking multiple old banners.
     */
    fun osNotificationTagFor(orderId: String, collapseKey: String): String {
        return if (orderId.isNotBlank()) "order_${orderId.trim()}" else collapseKey
    }

    fun osNotificationIdFor(orderId: String, collapseKey: String): Int {
        val slotKey = if (orderId.isNotBlank()) "order_slot_${orderId.trim()}" else collapseKey
        return slotKey.hashCode()
    }

    fun evaluatePopupCandidate(
        notif: AppNotification,
        activeUid: String,
        activeRole: String,
        isInitialSnapshot: Boolean,
        cutoffMillis: Long,
        seenNotificationIds: Set<String>,
        seenCollapseKeys: Set<String>,
        cachedOrderStatuses: Map<String, String>,
        nowMillis: Long = System.currentTimeMillis()
    ): PopupDecision {
        val collapseKey = computeCollapseKey(notif)

        if (activeUid.isBlank()) {
            logDecision(false, notif.id, collapseKey, SkipReason.NO_ACTIVE_SESSION.code)
            return PopupDecision.Skip(SkipReason.NO_ACTIVE_SESSION, collapseKey)
        }
        if (notif.recipientAuthUid.isNotBlank() && notif.recipientAuthUid != activeUid) {
            logDecision(false, notif.id, collapseKey, SkipReason.RECIPIENT_MISMATCH.code)
            return PopupDecision.Skip(SkipReason.RECIPIENT_MISMATCH, collapseKey)
        }
        if (isInitialSnapshot) {
            logDecision(false, notif.id, collapseKey, SkipReason.INITIAL_SNAPSHOT_REPLAY.code)
            return PopupDecision.Skip(SkipReason.INITIAL_SNAPSHOT_REPLAY, collapseKey)
        }
        if (notif.read || notif.dismissed) {
            logDecision(false, notif.id, collapseKey, SkipReason.ALREADY_READ_OR_DISMISSED.code)
            return PopupDecision.Skip(SkipReason.ALREADY_READ_OR_DISMISSED, collapseKey)
        }
        if (notif.id.isNotBlank() && notif.id in seenNotificationIds) {
            logDecision(false, notif.id, collapseKey, SkipReason.ALREADY_SEEN.code)
            return PopupDecision.Skip(SkipReason.ALREADY_SEEN, collapseKey)
        }

        val normalizedType = notif.type.trim().uppercase()
        val effectiveTargetRole = notif.targetRole.trim().uppercase().ifBlank {
            if (normalizedType in VENDOR_GOVERNANCE_TYPES) "VENDOR" else ""
        }
        if (effectiveTargetRole.isNotBlank() && activeRole.isNotBlank() &&
            !effectiveTargetRole.equals(activeRole, ignoreCase = true)
        ) {
            logDecision(false, notif.id, collapseKey, SkipReason.ROLE_MISMATCH.code)
            return PopupDecision.Skip(SkipReason.ROLE_MISMATCH, collapseKey)
        }

        if (normalizedType in INBOX_ONLY_NOTIFICATION_TYPES ||
            (notif.orderId.trim() == DEV_TEST_VENDOR_ID && normalizedType in VENDOR_GOVERNANCE_TYPES)
        ) {
            logDecision(false, notif.id, collapseKey, SkipReason.INBOX_ONLY_TYPE.code)
            return PopupDecision.Skip(SkipReason.INBOX_ONLY_TYPE, collapseKey)
        }

        val createdAtMillis = notif.createdAt?.toDate()?.time ?: 0L
        if (createdAtMillis <= 0L || createdAtMillis <= cutoffMillis) {
            logDecision(false, notif.id, collapseKey, SkipReason.OLDER_THAN_CUTOFF.code)
            return PopupDecision.Skip(SkipReason.OLDER_THAN_CUTOFF, collapseKey)
        }

        val ageMillis = (nowMillis - createdAtMillis).coerceAtLeast(0L)
        if (ageMillis > RETENTION_WINDOW_MILLIS) {
            logDecision(false, notif.id, collapseKey, SkipReason.EXPIRED_TTL.code)
            return PopupDecision.Skip(SkipReason.EXPIRED_TTL, collapseKey)
        }
        if (notif.expiresAtMillis > 0L && nowMillis > notif.expiresAtMillis) {
            logDecision(false, notif.id, collapseKey, SkipReason.EXPIRED_TTL.code)
            return PopupDecision.Skip(SkipReason.EXPIRED_TTL, collapseKey)
        }

        if (collapseKey in seenCollapseKeys) {
            logDecision(false, notif.id, collapseKey, SkipReason.DUPLICATE_KEY.code)
            return PopupDecision.Skip(SkipReason.DUPLICATE_KEY, collapseKey)
        }

        val effectiveOrderStatus = extractOrderStatus(notif)
        if (notif.orderId.isNotBlank() && effectiveOrderStatus.isNotBlank()) {
            val previousStatus = cachedOrderStatuses[notif.orderId]?.trim()?.uppercase().orEmpty()
            if (previousStatus == effectiveOrderStatus) {
                logDecision(false, notif.id, collapseKey, SkipReason.UNCHANGED_ORDER_STATUS.code)
                return PopupDecision.Skip(SkipReason.UNCHANGED_ORDER_STATUS, collapseKey)
            }
        }

        val effectiveExpiresAt = if (notif.expiresAtMillis > 0L) {
            notif.expiresAtMillis
        } else {
            createdAtMillis + computeDefaultTtlMillis(notif.type, effectiveOrderStatus)
        }
        val remainingTtl = (effectiveExpiresAt - nowMillis)
            .coerceIn(60_000L, RETENTION_WINDOW_MILLIS)

        val alert = LiveNotificationAlert(
            notificationId = notif.id,
            orderId = notif.orderId.trim(),
            orderStatus = effectiveOrderStatus,
            collapseKey = collapseKey,
            osNotificationTag = osNotificationTagFor(notif.orderId, collapseKey),
            osNotificationId = osNotificationIdFor(notif.orderId, collapseKey),
            title = notif.title,
            body = notif.body,
            type = notif.type,
            expiresAtMillis = effectiveExpiresAt,
            timeoutAfterMillis = remainingTtl,
            targetRole = effectiveTargetRole
        )
        logDecision(true, notif.id, collapseKey, "live_new_event")
        return PopupDecision.Show(alert)
    }

    /**
     * Debug-only diagnostic guard (strictly no-op in release/production builds).
     */
    fun logDecision(shown: Boolean, notificationId: String, collapseKey: String, reason: String) {
        if (!BuildConfig.DEBUG) return
        val verb = if (shown) "SHOWN" else "SKIPPED"
        runCatching {
            Log.d(TAG, "$verb reason=$reason id=$notificationId key=$collapseKey")
        }
    }
}
