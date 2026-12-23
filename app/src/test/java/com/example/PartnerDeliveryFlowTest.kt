package com.example

import com.example.model.Order
import com.example.model.PartnerPresence
import com.example.util.PartnerPickupMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PartnerDeliveryFlowTest {

    @Test
    fun `missing GPS coordinates return null distance and match same PIN pickups`() {
        assertFalse(PartnerPickupMatcher.hasValidCoordinates(0.0, 0.0))
        assertNull(PartnerPickupMatcher.pickupDistanceKm(0.0, 0.0, 20.2961, 85.8245))

        val order = Order(
            id = "ord_pin_1",
            partnerAuthUid = "",
            status = "READY_FOR_PICKUP",
            pinCode = "751001",
            vendorLat = 20.2961,
            vendorLng = 85.8245
        )

        assertTrue(
            PartnerPickupMatcher.isOrderEligibleForPartnerPickup(
                order = order,
                partnerAuthUid = "partner_1",
                partnerLat = 0.0,
                partnerLng = 0.0,
                partnerPinCode = "751001",
                preferredZonePin = "751001",
                dispatchRadiusKm = 5.0,
                sessionDeclinedIds = emptySet()
            )
        )

        val label = PartnerPickupMatcher.formatPickupDistanceLabel(
            partnerLat = 0.0,
            partnerLng = 0.0,
            vendorLat = 20.2961,
            vendorLng = 85.8245,
            orderPinCode = "751001",
            partnerPinCode = "751001"
        )
        assertEquals("Same PIN (751001)", label)
    }

    @Test
    fun `pre-shop arrival statuses include ACCEPTED and READY_FOR_PICKUP and REFUNDED is terminal`() {
        assertTrue(PartnerPickupMatcher.isPreShopArrivalStatus("DRIVER_ASSIGNED"))
        assertTrue(PartnerPickupMatcher.isPreShopArrivalStatus("PLACED"))
        assertTrue(PartnerPickupMatcher.isPreShopArrivalStatus("ACCEPTED"))
        assertTrue(PartnerPickupMatcher.isPreShopArrivalStatus("PREPARING"))
        assertTrue(PartnerPickupMatcher.isPreShopArrivalStatus("READY_FOR_PICKUP"))
        assertFalse(PartnerPickupMatcher.isPreShopArrivalStatus("REACHED_SHOP"))

        assertFalse(PartnerPickupMatcher.isActivePartnerDelivery(Order(id = "o1", status = "DELIVERED")))
        assertFalse(PartnerPickupMatcher.isActivePartnerDelivery(Order(id = "o2", status = "CANCELLED")))
        assertFalse(PartnerPickupMatcher.isActivePartnerDelivery(Order(id = "o3", status = "REFUNDED")))
        assertTrue(PartnerPickupMatcher.isActivePartnerDelivery(Order(id = "o4", status = "OUT_FOR_DELIVERY")))
    }

    @Test
    fun `dispatch candidate matcher selects online approved same-PIN partner and enforces COD float limit`() {
        val order = Order(
            id = "ord_cod_1",
            pinCode = "751001",
            paymentMethod = "COD",
            vendorLat = 20.2961,
            vendorLng = 85.8245
        )

        val eligibleRider = PartnerPresence(
            accountId = "acc_p1",
            authUid = "uid_p1",
            pinCode = "751001",
            preferredZonePin = "751001",
            latitude = 0.0,
            longitude = 0.0,
            online = true,
            approved = true,
            blocked = false,
            codFloatBalance = 500.0
        )

        val overCodLimitRider = eligibleRider.copy(
            accountId = "acc_p2",
            authUid = "uid_p2",
            codFloatBalance = 2500.0
        )

        assertTrue(
            PartnerPickupMatcher.isPartnerCandidateForDispatch(
                presence = eligibleRider,
                order = order,
                excludedUids = emptySet(),
                dispatchRadiusKm = 5.0,
                codLimitAmount = 2000.0
            )
        )
        assertFalse(
            PartnerPickupMatcher.isPartnerCandidateForDispatch(
                presence = overCodLimitRider,
                order = order,
                excludedUids = emptySet(),
                dispatchRadiusKm = 5.0,
                codLimitAmount = 2000.0
            )
        )
    }

    @Test
    fun `declined orders are excluded from partner pickup list`() {
        val order = Order(
            id = "ord_dec_1",
            partnerAuthUid = "",
            status = "PLACED",
            pinCode = "751001",
            declinedPartnerUids = listOf("uid_p1")
        )
        assertFalse(
            PartnerPickupMatcher.isOrderEligibleForPartnerPickup(
                order = order,
                partnerAuthUid = "uid_p1",
                partnerLat = 20.2961,
                partnerLng = 85.8245,
                partnerPinCode = "751001",
                preferredZonePin = "751001",
                dispatchRadiusKm = 5.0,
                sessionDeclinedIds = emptySet()
            )
        )
    }
}
