package com.example

import com.example.data.DemoAdminStore
import com.example.model.AppReleaseConfig
import com.example.model.CancellationFeePolicy
import com.example.model.CommissionEngineSettings
import com.example.model.CustomerFilterConfig
import com.example.model.DeliverySettings
import com.example.model.GooglePayConfigSettings
import com.example.model.LegalSettings
import com.example.model.MapsConfigSettings
import com.example.model.OrderChatChannel
import com.example.model.PartnerPayoutSettings
import com.example.model.ReferEarnSettings
import com.example.model.VendorCommissionConfig
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminUserSyncAndPolicyTest {

    @Test
    fun allPlayReviewAdminMutationsMarkTheirSyncScopes() {
        val store = DemoAdminStore()
        store.clearEditedScopes()

        val firstAcc = store.accounts.value.first()
        store.updateAccount(firstAcc.id, approved = true, blocked = false, walletDelta = 25.0)
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS))

        store.clearEditedScopes()
        val firstWithdrawal = store.withdrawals.value.first()
        store.updateWithdrawal(firstWithdrawal.id, "APPROVED", "Settled", "UTR123", "BATCH1")
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_WITHDRAWALS))

        store.clearEditedScopes()
        val firstTicket = store.supportTickets.value.first()
        store.replySupportTicket(firstTicket.id, "Resolved promptly", resolved = true)
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_SUPPORT_TICKETS))

        store.clearEditedScopes()
        val firstOrder = store.orders.value.first()
        val partner = store.accounts.value.first { it.role == "PARTNER" }
        store.assignPartnerToOrder(firstOrder, partner)
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_ORDERS))

        store.clearEditedScopes()
        store.settlePartnerCod(partner, 100.0, "COD settled")
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_TRANSACTIONS))

        store.clearEditedScopes()
        store.recordAdjustment(firstAcc, "BONUS", 50.0, "CREDIT", "Loyalty bonus")
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_TRANSACTIONS))

        store.clearEditedScopes()
        val firstPaymentLog = store.paymentLogs.value.first()
        store.processDemoGatewayRefund(firstPaymentLog, 50.0, "Partial refund")
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_ORDERS))

        store.clearEditedScopes()
        val deliveredOrder = store.orders.value.first { it.status == "DELIVERED" }
        store.addDemoChatMessage(deliveredOrder, "Should be blocked", OrderChatChannel.CUSTOMER_VENDOR)
        assertFalse(store.isScopeEdited(DemoAdminStore.SCOPE_CHAT))
        val activeOrder = store.orders.value.first { OrderChatChannel.isOrderEligibleForFreeChat(it) }
        store.addDemoChatMessage(activeOrder, "Support check-in", OrderChatChannel.CUSTOMER_VENDOR)
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_CHAT))

        store.clearEditedScopes()
        store.waiveUserCancellationFee(firstAcc)
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS))

        store.clearEditedScopes()
        store.reEnableUserCod(firstAcc)
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS))

        store.clearEditedScopes()
        store.resetUserCancellationWarnings(firstAcc)
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS))

        store.clearEditedScopes()
        store.permanentlySuspendUser(firstAcc)
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_ACCOUNTS))

        store.clearEditedScopes()
        store.saveDeliverySettings(DeliverySettings(defaultPackagingCharge = 15.0))
        store.saveLegalSettings(LegalSettings())
        store.saveReferEarnSettings(ReferEarnSettings())
        store.saveMapsConfigSettings(MapsConfigSettings())
        store.saveCustomerFilterConfig(CustomerFilterConfig())
        store.saveGooglePayConfigSettings(GooglePayConfigSettings())
        store.saveCommissionEngineSettings(CommissionEngineSettings())
        store.savePartnerPayoutSettings(PartnerPayoutSettings())
        store.saveVendorCommissionConfig(VendorCommissionConfig(), "Test")
        store.saveCancellationFeePolicy(CancellationFeePolicy())
        store.saveAppReleaseConfig(AppReleaseConfig(latestVersionCode = 2))

        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_DELIVERY_SETTINGS))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_LEGAL))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_REFER_EARN))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_MAPS_CONFIG))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_CUSTOMER_FILTERS))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_GOOGLE_PAY))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_COMMISSION_ENGINE))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_PARTNER_PAYOUT))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_VENDOR_COMMISSION))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_CANCELLATION_POLICY))
        assertTrue(store.isScopeEdited(DemoAdminStore.SCOPE_APP_RELEASE))
    }

    @Test
    fun privacyPolicyContainsRequiredGooglePlayComplianceDisclosures() {
        val privacy = LegalSettings.DEFAULT_PRIVACY
        assertTrue(privacy.contains("Aaharee"))
        assertTrue(privacy.contains("foreground", ignoreCase = true))
        assertTrue(privacy.contains("Photo Picker", ignoreCase = true))
        assertTrue(privacy.contains("Delete Account", ignoreCase = true))
        assertTrue(privacy.contains("never sell personal data", ignoreCase = true))
        assertTrue(privacy.contains("emokart27@gmail.com"))
        assertFalse(privacy.contains("EmoKart Privacy"))
    }
}
