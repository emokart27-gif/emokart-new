package com.example.notifications

import com.example.model.AppNotification
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class NotificationPopupGuardTest {

    private val baseNow = 1_750_000_000_000L
    private val baseCutoff = baseNow - 60_000L

    private fun sampleNotification(
        id: String = "notif_101",
        orderId: String = "ord_55",
        type: String = "PREPARING",
        orderStatus: String = "PREPARING",
        targetRole: String = "CUSTOMER",
        read: Boolean = false,
        dismissed: Boolean = false,
        collapseKey: String = "",
        createdAtMillis: Long = baseNow - 5_000L,
        expiresAtMillis: Long = 0L
    ): AppNotification = AppNotification(
        id = id,
        recipientAuthUid = "cust_uid_1",
        orderId = orderId,
        title = "Order Preparing",
        body = "Kitchen is preparing your order",
        type = type,
        read = read,
        dismissed = dismissed,
        collapseKey = collapseKey,
        targetRole = targetRole,
        orderStatus = orderStatus,
        expiresAtMillis = expiresAtMillis,
        createdAt = Timestamp(Date(createdAtMillis))
    )

    @Test
    fun initialSnapshotIsAlwaysSkippedToPreventHistoricalReplay() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = true,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertTrue(decision is NotificationPopupGuard.PopupDecision.Skip)
        assertEquals(
            NotificationPopupGuard.SkipReason.INITIAL_SNAPSHOT_REPLAY,
            (decision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun alreadySeenNotificationIsSkipped() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(id = "notif_seen_1"),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = setOf("notif_seen_1"),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertEquals(
            NotificationPopupGuard.SkipReason.ALREADY_SEEN,
            (decision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun readOrDismissedNotificationIsSkipped() {
        val readDecision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(read = true),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertEquals(
            NotificationPopupGuard.SkipReason.ALREADY_READ_OR_DISMISSED,
            (readDecision as NotificationPopupGuard.PopupDecision.Skip).reason
        )

        val dismissedDecision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(dismissed = true),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertEquals(
            NotificationPopupGuard.SkipReason.ALREADY_READ_OR_DISMISSED,
            (dismissedDecision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun olderThanCutoffNotificationIsSkipped() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(createdAtMillis = baseCutoff - 1_000L),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertEquals(
            NotificationPopupGuard.SkipReason.OLDER_THAN_CUTOFF,
            (decision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun expiredTtlAndRetentionWindowAreSkipped() {
        val expiredShortTtl = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(
                createdAtMillis = baseNow - 5_000L,
                expiresAtMillis = baseNow - 1_000L
            ),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertEquals(
            NotificationPopupGuard.SkipReason.EXPIRED_TTL,
            (expiredShortTtl as NotificationPopupGuard.PopupDecision.Skip).reason
        )

        val oldCutoff = baseNow - (30L * 60L * 60L * 1000L)
        val expiredRetention = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(
                createdAtMillis = baseNow - (25L * 60L * 60L * 1000L)
            ),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = oldCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertEquals(
            NotificationPopupGuard.SkipReason.EXPIRED_TTL,
            (expiredRetention as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun roleMismatchIsSkipped() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(targetRole = "VENDOR"),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertEquals(
            NotificationPopupGuard.SkipReason.ROLE_MISMATCH,
            (decision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun duplicateCollapseKeyIsSkipped() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(id = "notif_dup_2", orderId = "ord_55", orderStatus = "PREPARING"),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = setOf("order_ord_55_PREPARING"),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertEquals(
            NotificationPopupGuard.SkipReason.DUPLICATE_KEY,
            (decision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun unchangedOrderStatusIsSkipped() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(orderId = "ord_55", orderStatus = "PREPARING"),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = mapOf("ord_55" to "PREPARING"),
            nowMillis = baseNow
        )
        assertEquals(
            NotificationPopupGuard.SkipReason.UNCHANGED_ORDER_STATUS,
            (decision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun livePostCutoffStatusAdvanceShowsWithDeterministicOrderSlot() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(
                id = "notif_live_200",
                orderId = "ord_55",
                type = "OUT_FOR_DELIVERY",
                orderStatus = "OUT_FOR_DELIVERY"
            ),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = setOf("notif_101"),
            seenCollapseKeys = setOf("order_ord_55_PREPARING"),
            cachedOrderStatuses = mapOf("ord_55" to "PREPARING"),
            nowMillis = baseNow
        )
        assertTrue(decision is NotificationPopupGuard.PopupDecision.Show)
        val alert = (decision as NotificationPopupGuard.PopupDecision.Show).alert
        assertEquals("order_ord_55_OUT_FOR_DELIVERY", alert.collapseKey)
        assertEquals("order_ord_55", alert.osNotificationTag)
        assertEquals(
            NotificationPopupGuard.osNotificationIdFor("ord_55", "order_ord_55_PREPARING"),
            alert.osNotificationId
        )
        assertTrue(alert.timeoutAfterMillis in 60_000L..NotificationPopupGuard.TRANSIENT_ORDER_ALERT_TTL_MILLIS)
    }

    @Test
    fun storeOverrideGovernanceNotificationNeverPopsUpInOsTray() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(
                id = "notif_override_1",
                orderId = "ven_dev_test_8093432712",
                type = "STORE_OVERRIDE_CHANGED",
                orderStatus = "",
                targetRole = "VENDOR"
            ).copy(
                recipientAuthUid = "usr_dev_test_8093432712_vendor",
                title = "Store Update: Developer Test Store",
                body = "Set store status override for Developer Test Store to FORCE_OPEN"
            ),
            activeUid = "usr_dev_test_8093432712_vendor",
            activeRole = "VENDOR",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertTrue(decision is NotificationPopupGuard.PopupDecision.Skip)
        assertEquals(
            NotificationPopupGuard.SkipReason.INBOX_ONLY_TYPE,
            (decision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun legacyVendorGovernanceNotificationWithBlankRoleIsBlockedForCustomerOrAdmin() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(
                id = "notif_legacy_gov",
                orderId = "ven_real_store_1",
                type = "VENDOR_APPROVED",
                orderStatus = "",
                targetRole = ""
            ),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertTrue(decision is NotificationPopupGuard.PopupDecision.Skip)
        assertEquals(
            NotificationPopupGuard.SkipReason.ROLE_MISMATCH,
            (decision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun recipientUidMismatchIsSkipped() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(
                id = "notif_other_uid",
                type = "OUT_FOR_DELIVERY",
                orderStatus = "OUT_FOR_DELIVERY"
            ).copy(recipientAuthUid = "someone_else_uid"),
            activeUid = "cust_uid_1",
            activeRole = "CUSTOMER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertTrue(decision is NotificationPopupGuard.PopupDecision.Skip)
        assertEquals(
            NotificationPopupGuard.SkipReason.RECIPIENT_MISMATCH,
            (decision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun developerTestStoreGovernanceUpdatesAreSuppressedFromOsTray() {
        val decision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(
                id = "notif_dev_store_approved",
                orderId = "ven_dev_test_8093432712",
                type = "VENDOR_APPROVED",
                orderStatus = "",
                targetRole = "VENDOR"
            ).copy(recipientAuthUid = "usr_dev_test_8093432712_vendor"),
            activeUid = "usr_dev_test_8093432712_vendor",
            activeRole = "VENDOR",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertTrue(decision is NotificationPopupGuard.PopupDecision.Skip)
        assertEquals(
            NotificationPopupGuard.SkipReason.INBOX_ONLY_TYPE,
            (decision as NotificationPopupGuard.PopupDecision.Skip).reason
        )
    }

    @Test
    fun vendorNewOrderAndPartnerOrderOfferRouteToUrgentRingChannel() {
        val vendorDecision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(
                id = "notif_vendor_new_order",
                orderId = "ord_901",
                type = "NEW_ORDER",
                orderStatus = "PLACED",
                targetRole = "VENDOR"
            ).copy(recipientAuthUid = "vendor_uid_1"),
            activeUid = "vendor_uid_1",
            activeRole = "VENDOR",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertTrue(vendorDecision is NotificationPopupGuard.PopupDecision.Show)
        val vendorAlert = (vendorDecision as NotificationPopupGuard.PopupDecision.Show).alert
        assertEquals("VENDOR", vendorAlert.targetRole)
        assertTrue(NotificationPopupGuard.isUrgentAcceptanceAlert(vendorAlert.type, vendorAlert.targetRole))

        val partnerDecision = NotificationPopupGuard.evaluatePopupCandidate(
            notif = sampleNotification(
                id = "notif_partner_offer",
                orderId = "ord_901",
                type = "ORDER_OFFER",
                orderStatus = "READY",
                targetRole = "PARTNER"
            ).copy(recipientAuthUid = "partner_uid_1"),
            activeUid = "partner_uid_1",
            activeRole = "PARTNER",
            isInitialSnapshot = false,
            cutoffMillis = baseCutoff,
            seenNotificationIds = emptySet(),
            seenCollapseKeys = emptySet(),
            cachedOrderStatuses = emptyMap(),
            nowMillis = baseNow
        )
        assertTrue(partnerDecision is NotificationPopupGuard.PopupDecision.Show)
        val partnerAlert = (partnerDecision as NotificationPopupGuard.PopupDecision.Show).alert
        assertEquals("PARTNER", partnerAlert.targetRole)
        assertTrue(NotificationPopupGuard.isUrgentAcceptanceAlert(partnerAlert.type, partnerAlert.targetRole))

        // Customer status notifications and non-acceptance updates must not trigger urgent ring
        assertTrue(!NotificationPopupGuard.isUrgentAcceptanceAlert("NEW_ORDER", "CUSTOMER"))
        assertTrue(!NotificationPopupGuard.isUrgentAcceptanceAlert("PREPARING", "VENDOR"))
        assertTrue(!NotificationPopupGuard.isUrgentAcceptanceAlert("DELIVERED", "PARTNER"))
    }
}
