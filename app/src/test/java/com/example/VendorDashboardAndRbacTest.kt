package com.example

import com.example.model.Order
import com.example.model.Vendor
import com.example.model.VendorDashboardMetricsCalculator
import com.example.model.VendorOrderStateMachine
import com.example.model.WithdrawalRequest
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class VendorDashboardAndRbacTest {

    @Test
    fun vendorLifecycleStatusDerivesLegacyAndExplicitStatusesAccurately() {
        val legacyPending = Vendor(approved = false, blocked = false, vendorStatus = "")
        assertEquals("PENDING_APPROVAL", legacyPending.effectiveLifecycleStatus())

        val legacyActive = Vendor(approved = true, blocked = false, vendorStatus = "")
        assertEquals("ACTIVE", legacyActive.effectiveLifecycleStatus())

        val legacySuspended = Vendor(approved = true, blocked = true, vendorStatus = "")
        assertEquals("SUSPENDED", legacySuspended.effectiveLifecycleStatus())

        val explicitRejected = Vendor(approved = false, blocked = true, vendorStatus = "REJECTED")
        assertEquals("REJECTED", explicitRejected.effectiveLifecycleStatus())
    }

    @Test
    fun vendorStoreAvailabilityRespectsAdminOverridesPauseAndSuspension() {
        val activeVendor = Vendor(
            approved = true,
            active = true,
            blocked = false,
            vendorStatus = "ACTIVE",
            adminStatusOverride = "NONE",
            ordersPaused = false
        )
        assertTrue(activeVendor.isEffectivelyOpen())
        assertFalse(activeVendor.isAdminOverrideLocked())
        assertEquals("Open & Accepting Orders", activeVendor.storeAvailabilityLabel())

        // Rush-hour pause closes storefront to new orders
        val pausedVendor = activeVendor.copy(ordersPaused = true, pauseReason = "Rush hour")
        assertFalse(pausedVendor.isEffectivelyOpen())
        assertEquals("Orders Paused (Rush Hour)", pausedVendor.storeAvailabilityLabel())

        // Admin FORCE_CLOSED locks vendor and keeps store closed even if active == true
        val forceClosed = activeVendor.copy(adminStatusOverride = "FORCE_CLOSED", active = true)
        assertTrue(forceClosed.isAdminOverrideLocked())
        assertFalse(forceClosed.isEffectivelyOpen())
        assertEquals("Force Closed (Admin Override)", forceClosed.storeAvailabilityLabel())

        // Admin FORCE_OPEN keeps approved, non-suspended store open even if active == false
        val forceOpen = activeVendor.copy(adminStatusOverride = "FORCE_OPEN", active = false)
        assertTrue(forceOpen.isAdminOverrideLocked())
        assertTrue(forceOpen.isEffectivelyOpen())
        assertEquals("Force Open (Admin Override)", forceOpen.storeAvailabilityLabel())

        // Suspended vendor is never effectively open, even if FORCE_OPEN was left set
        val suspended = forceOpen.copy(vendorStatus = "SUSPENDED", blocked = true)
        assertFalse(suspended.isEffectivelyOpen())
        assertEquals("Suspended by Admin", suspended.storeAvailabilityLabel())
    }

    @Test
    fun vendorOrderStateMachineEnforcesControlledTransitionsAndBlocksDeliverOrRefund() {
        assertEquals("ACCEPTED", VendorOrderStateMachine.primaryVendorNextState("PLACED"))
        assertEquals("PREPARING", VendorOrderStateMachine.primaryVendorNextState("ACCEPTED"))
        assertEquals("READY_FOR_PICKUP", VendorOrderStateMachine.primaryVendorNextState("PREPARING"))
        assertNull(VendorOrderStateMachine.primaryVendorNextState("READY_FOR_PICKUP"))
        assertNull(VendorOrderStateMachine.primaryVendorNextState("DELIVERED"))

        assertTrue(VendorOrderStateMachine.canVendorTransition("PLACED", "ACCEPTED"))
        assertTrue(VendorOrderStateMachine.canVendorTransition("ACCEPTED", "PREPARING"))
        assertTrue(VendorOrderStateMachine.canVendorTransition("PREPARING", "READY_FOR_PICKUP"))
        assertTrue(VendorOrderStateMachine.canVendorTransition("READY_FOR_PICKUP", "CANCELLED"))

        // Vendor cannot jump to DELIVERED, PICKED_UP, or REFUNDED
        assertFalse(VendorOrderStateMachine.canVendorTransition("READY_FOR_PICKUP", "PICKED_UP"))
        assertFalse(VendorOrderStateMachine.canVendorTransition("READY_FOR_PICKUP", "DELIVERED"))
        assertFalse(VendorOrderStateMachine.canVendorTransition("PREPARING", "REFUNDED"))
        assertFalse(VendorOrderStateMachine.canVendorTransition("DELIVERED", "CANCELLED"))

        // Admin refund check
        assertTrue(VendorOrderStateMachine.canAdminRefund("DELIVERED"))
        assertTrue(VendorOrderStateMachine.canAdminRefund("PREPARING"))
        assertFalse(VendorOrderStateMachine.canAdminRefund("REFUNDED"))
    }

    @Test
    fun dashboardMetricsAndStatementCsvCalculateKpisPendingSettlementAndAvgPrepTime() {
        val nowMillis = 1_750_000_000_000L
        val todayTs = Timestamp(Date(nowMillis - 60_000L))
        val yesterdayTs = Timestamp(Date(nowMillis - 26L * 60 * 60 * 1000L))

        val vendor = Vendor(
            id = "v_1",
            shopName = "Spice, Garden",
            rating = 4.65,
            ratingCount = 42,
            defaultPrepTimeMinutes = 20
        )
        val orders = listOf(
            Order(
                id = "ord_1",
                customerName = "Aarav, K",
                subtotal = 400.0,
                packagingFee = 20.0,
                commissionPercent = 15.0,
                commissionAmount = 60.0,
                gstAmount = 10.8,
                tcsAmount = 4.0,
                vendorTdsAmount = 4.0,
                vendorNetAmount = 341.2,
                prepTimeMinutes = 14,
                status = "DELIVERED",
                createdAt = todayTs
            ),
            Order(
                id = "ord_2",
                customerName = "Diya",
                subtotal = 300.0,
                packagingFee = 10.0,
                commissionPercent = 15.0,
                commissionAmount = 45.0,
                gstAmount = 8.1,
                tcsAmount = 3.0,
                vendorTdsAmount = 3.0,
                vendorNetAmount = 250.9,
                acceptedAtMillis = nowMillis - 18L * 60_000L,
                readyAtMillis = nowMillis - 2L * 60_000L, // 16 mins
                status = "PREPARING",
                createdAt = todayTs
            ),
            Order(
                id = "ord_3",
                customerName = "Kabir",
                subtotal = 500.0,
                packagingFee = 0.0,
                commissionPercent = 15.0,
                commissionAmount = 75.0,
                gstAmount = 13.5,
                tcsAmount = 5.0,
                vendorTdsAmount = 5.0,
                vendorNetAmount = 401.5,
                status = "DELIVERED",
                createdAt = yesterdayTs
            ),
            Order(
                id = "ord_4",
                customerName = "Cancelled User",
                subtotal = 250.0,
                vendorNetAmount = 0.0,
                status = "CANCELLED",
                createdAt = todayTs
            )
        )
        val withdrawals = listOf(
            WithdrawalRequest(
                id = "wd_1",
                amount = 300.0,
                upiOrBank = "spice@upi",
                status = "PAID",
                settlementCycle = "WEEKLY",
                payoutReference = "UTR12345"
            ),
            WithdrawalRequest(
                id = "wd_2",
                amount = 100.0,
                upiOrBank = "spice@upi",
                status = "REJECTED"
            )
        )

        val metrics = VendorDashboardMetricsCalculator.compute(
            vendor = vendor,
            orders = orders,
            withdrawals = withdrawals,
            nowMillis = nowMillis
        )

        assertEquals(2, metrics.todayOrdersCount)
        assertEquals(1, metrics.activeQueueCount)
        assertEquals(2, metrics.totalDeliveredOrders)
        assertEquals(730.0, metrics.todayGrossSales, 0.01) // (400+20) + (300+10)
        assertEquals(920.0, metrics.totalGrossSales, 0.01) // (400+20) + (500+0)
        assertEquals(135.0, metrics.totalCommissionDeducted, 0.01) // 60 + 75
        assertEquals(42.3, metrics.totalTaxesDeducted, 0.01) // (10.8+4+4) + (13.5+5+5)
        assertEquals(742.7, metrics.totalNetPayout, 0.01) // 341.2 + 401.5
        assertEquals(442.7, metrics.pendingSettlementAmount, 0.01) // 742.7 - 300.0 (REJECTED ignored)
        assertEquals(15, metrics.avgPrepTimeMinutes) // avg(14, 16)
        assertEquals(4.65, metrics.customerRating, 0.01)
        assertEquals(42, metrics.ratingCount)

        val csv = VendorDashboardMetricsCalculator.buildVendorStatementCsv(vendor, orders, withdrawals)
        assertTrue(csv.contains("EmoKart Vendor Payout Statement,Spice  Garden"))
        assertTrue(csv.contains("ord_1,DELIVERED,Aarav  K,400.0,20.0,15.0,60.0,18.8,0.0,341.2"))
        assertTrue(csv.contains("ord_3,DELIVERED,Kabir,500.0,0.0,15.0,75.0,23.5,0.0,401.5"))
        assertFalse(csv.contains("ord_2,PREPARING"))
        assertTrue(csv.contains("wd_1,PAID,WEEKLY,300.0,spice@upi,UTR12345"))
    }
}
