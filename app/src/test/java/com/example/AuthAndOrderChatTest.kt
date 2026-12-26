package com.example

import com.example.model.Order
import com.example.model.OrderChatChannel
import com.example.util.FormatUtils
import com.example.util.PasswordHasher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthAndOrderChatTest {

    @Test
    fun customerCanChatWithVendorPartnerAndAdminOnly() {
        val channels = OrderChatChannel.allowedChannelsForRole("CUSTOMER")
        assertEquals(
            listOf(
                OrderChatChannel.CUSTOMER_VENDOR,
                OrderChatChannel.CUSTOMER_PARTNER,
                OrderChatChannel.CUSTOMER_ADMIN
            ),
            channels
        )
        assertFalse(OrderChatChannel.VENDOR_ADMIN.allowsRole("CUSTOMER"))
        assertFalse(OrderChatChannel.PARTNER_ADMIN.allowsRole("CUSTOMER"))
    }

    @Test
    fun vendorCanChatWithCustomerAndAdminOnlyNotPartner() {
        val channels = OrderChatChannel.allowedChannelsForRole("VENDOR")
        assertEquals(
            listOf(OrderChatChannel.CUSTOMER_VENDOR, OrderChatChannel.VENDOR_ADMIN),
            channels
        )
        assertFalse(OrderChatChannel.CUSTOMER_PARTNER.allowsRole("VENDOR"))
        assertFalse(OrderChatChannel.PARTNER_ADMIN.allowsRole("VENDOR"))
        assertFalse(OrderChatChannel.CUSTOMER_ADMIN.allowsRole("VENDOR"))
    }

    @Test
    fun partnerCanChatWithCustomerAndAdminOnlyNotVendor() {
        val channels = OrderChatChannel.allowedChannelsForRole("PARTNER")
        assertEquals(
            listOf(OrderChatChannel.CUSTOMER_PARTNER, OrderChatChannel.PARTNER_ADMIN),
            channels
        )
        assertFalse(OrderChatChannel.CUSTOMER_VENDOR.allowsRole("PARTNER"))
        assertFalse(OrderChatChannel.VENDOR_ADMIN.allowsRole("PARTNER"))
        assertFalse(OrderChatChannel.CUSTOMER_ADMIN.allowsRole("PARTNER"))
    }

    @Test
    fun adminCanChatWithCustomerVendorAndPartner() {
        val channels = OrderChatChannel.allowedChannelsForRole("ADMIN")
        assertEquals(
            listOf(
                OrderChatChannel.CUSTOMER_ADMIN,
                OrderChatChannel.VENDOR_ADMIN,
                OrderChatChannel.PARTNER_ADMIN
            ),
            channels
        )
    }

    @Test
    fun liveChatAllowedOnlyForActiveOrders() {
        // Before order / missing id / blank status / pending payment -> NOT eligible
        assertFalse(OrderChatChannel.isOrderEligibleForFreeChat(null))
        assertFalse(OrderChatChannel.isOrderEligibleForFreeChat(Order(id = "", status = "PLACED")))
        assertFalse(OrderChatChannel.isOrderEligibleForFreeChat(Order(id = "ord_1", status = "")))
        assertFalse(OrderChatChannel.isOrderEligibleForFreeChat(Order(id = "ord_1", status = "PAYMENT_PENDING")))

        // Active order lifecycle statuses -> ELIGIBLE
        val activeStatuses = listOf(
            "PLACED",
            "ACCEPTED",
            "PREPARING",
            "READY_FOR_PICKUP",
            "DRIVER_ASSIGNED",
            "REACHED_SHOP",
            "PICKED_UP",
            "OUT_FOR_DELIVERY"
        )
        activeStatuses.forEach { status ->
            assertTrue("Expected $status to allow live chat", OrderChatChannel.isOrderEligibleForFreeChat(Order(id = "ord_1", status = status)))
        }

        // Cancelled & Completed / Refunded orders -> NOT eligible
        assertFalse(OrderChatChannel.isOrderEligibleForFreeChat(Order(id = "ord_1", status = "CANCELLED")))
        assertFalse(OrderChatChannel.isOrderEligibleForFreeChat(Order(id = "ord_1", status = "DELIVERED")))
        assertFalse(OrderChatChannel.isOrderEligibleForFreeChat(Order(id = "ord_1", status = "COMPLETED")))
        assertFalse(OrderChatChannel.isOrderEligibleForFreeChat(Order(id = "ord_1", status = "REFUNDED")))

        assertTrue(OrderChatChannel.ineligibleReasonFor(Order(id = "ord_1", status = "CANCELLED")).contains("cancelled", ignoreCase = true))
        assertTrue(OrderChatChannel.ineligibleReasonFor(Order(id = "ord_1", status = "DELIVERED")).contains("completed", ignoreCase = true))
    }

    @Test
    fun indianWhatsAppValidationAndNormalization() {
        assertTrue(FormatUtils.isValidIndianWhatsApp("8093432712"))
        assertTrue(FormatUtils.isValidIndianWhatsApp("+91 98765 43210"))
        assertTrue(FormatUtils.isValidIndianWhatsApp("09876543210"))
        assertTrue(FormatUtils.isValidIndianWhatsApp("919876543210"))
        assertEquals("9876543210", FormatUtils.normalizeIndianWhatsApp("+91-98765-43210"))
        assertEquals("+91 9876543210", FormatUtils.formatIndianWhatsAppDisplay("9876543210"))

        assertFalse(FormatUtils.isValidIndianWhatsApp(""))
        assertFalse(FormatUtils.isValidIndianWhatsApp("1234567890")) // must start with 6-9
        assertFalse(FormatUtils.isValidIndianWhatsApp("5123456789"))
        assertFalse(FormatUtils.isValidIndianWhatsApp("987654321"))  // 9 digits
        assertFalse(FormatUtils.isValidIndianWhatsApp("98765432109")) // 11 digits
    }

    @Test
    fun developerTestBypassWorksStrictlyForUserAndNeverForAdmin() {
        assertTrue(PasswordHasher.verifyDeveloperBypassCredentials("8093432712", "34567890"))
        assertTrue(PasswordHasher.verifyDeveloperBypassCredentials(" 8093432712 ", " 34567890 "))
        assertTrue(PasswordHasher.verifyDeveloperBypassCredentials("+91 8093432712", "34567890"))
        assertFalse(PasswordHasher.verifyDeveloperBypassCredentials("8093432712", "wrongpass"))
        assertFalse(PasswordHasher.verifyDeveloperBypassCredentials("9999999999", "34567890"))
        assertTrue(PasswordHasher.isDeveloperBypassUserId("8093432712"))
        assertTrue(PasswordHasher.isDeveloperBypassUserId("+918093432712"))

        assertEquals("acc_dev_test_8093432712", PasswordHasher.devBypassAccountId("CUSTOMER"))
        assertEquals("acc_dev_test_8093432712_vendor", PasswordHasher.devBypassAccountId("VENDOR"))
        assertEquals("acc_dev_test_8093432712_partner", PasswordHasher.devBypassAccountId("PARTNER"))

        // Developer bypass credentials must NEVER authenticate as live production Admin
        assertFalse(PasswordHasher.verifyDefaultAdminCredentials("8093432712", "34567890"))
    }

    @Test
    fun demoAdminCredentialsBypassGoogleAndSeedSampleData() {
        assertTrue(PasswordHasher.verifyDemoAdminCredentials("8093432712", "34567890"))
        assertTrue(PasswordHasher.verifyDemoAdminCredentials(" 8093432712 ", " 34567890 "))
        assertTrue(PasswordHasher.verifyDemoAdminCredentials("+91 8093432712", "34567890"))
        assertFalse(PasswordHasher.verifyDemoAdminCredentials("8093432712", "wrongpass"))
        assertFalse(PasswordHasher.verifyDemoAdminCredentials("EmoKart@Admin", "34567890"))

        val store = com.example.data.DemoAdminStore()
        assertTrue(store.accounts.value.isNotEmpty())
        assertTrue(store.vendors.value.isNotEmpty())
        assertTrue(store.products.value.isNotEmpty())
        assertTrue(store.orders.value.isNotEmpty())
        assertTrue(store.coupons.value.isNotEmpty())
        assertTrue(store.categories.value.isNotEmpty())
        assertTrue(store.withdrawals.value.isNotEmpty())

        val initialCoupons = store.coupons.value.size
        store.saveCoupon(
            existingId = null,
            code = "PLAYTEST50",
            title = "Play Review Demo Offer",
            description = "Flat ₹50 off",
            discountType = "FLAT",
            discountValue = 50.0,
            maxDiscountAmount = 50.0,
            minOrderAmount = 199.0,
            locationScope = "ALL",
            targetPinCodes = emptyList(),
            targetCityAreas = emptyList(),
            applicableCategoryCode = null,
            usageLimit = 100,
            expiresAtMillis = 0L,
            active = true,
            badgeText = "DEMO"
        )
        assertEquals(initialCoupons + 1, store.coupons.value.size)
        assertTrue(store.coupons.value.any { it.code == "PLAYTEST50" })
    }
}
