package com.example

import com.example.data.DemoAdminStore
import com.example.model.CommissionEngineSettings
import com.example.model.CouponCalculator
import com.example.model.CouponOffer
import com.example.model.DeliverySettings
import com.example.model.OrderFinancialCalculator
import com.example.model.Vendor
import com.example.model.VendorDeliveryPinUtils
import com.example.util.AppStrings
import com.example.util.IndianLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationOffersAndMultiPinTest {

    @Test
    fun customerSeesOnlyOffersMatchingTheirLocation() {
        val now = 1_750_000_000_000L
        val mumbaiPinOffer = CouponOffer(
            id = "c1",
            code = "MUM50",
            title = "Mumbai PIN Deal",
            discountType = "FLAT",
            discountValue = 50.0,
            targetLocationType = "PIN_CODES",
            targetPinCodes = listOf("400001", "400002"),
            active = true
        )
        val bbsrAreaOffer = CouponOffer(
            id = "c2",
            code = "BBSR20",
            title = "Bhubaneswar Area Deal",
            discountType = "PERCENTAGE",
            discountValue = 20.0,
            targetLocationType = "CITY_AREA",
            targetLocationNames = listOf("Bhubaneswar"),
            active = true
        )
        val unconfiguredPinOffer = CouponOffer(
            id = "c3",
            code = "EMPTYPIN",
            title = "Broken PIN Coupon",
            discountType = "FLAT",
            discountValue = 30.0,
            targetLocationType = "PIN_CODES",
            targetPinCodes = emptyList(),
            active = true
        )
        val expiredOffer = CouponOffer(
            id = "c4",
            code = "OLD10",
            title = "Expired",
            discountType = "FLAT",
            discountValue = 10.0,
            targetLocationType = "PIN_CODES",
            targetPinCodes = listOf("400001"),
            validUntilMillis = now - 60_000L,
            active = true
        )

        val allCoupons = listOf(mumbaiPinOffer, bbsrAreaOffer, unconfiguredPinOffer, expiredOffer)

        // Customer in Mumbai 400001 sees ONLY MUM50 (not Bhubaneswar, not unconfigured, not expired)
        val mumbaiEligible = CouponCalculator.filterEligibleForLocation(
            coupons = allCoupons,
            pinCode = "400001",
            locality = "Fort",
            fullAddress = "Fort, Mumbai, Maharashtra 400001",
            nowMillis = now
        )
        assertEquals(listOf("MUM50"), mumbaiEligible.map { it.code })

        // Customer in Patia, Bhubaneswar 751024 matches CITY_AREA via fullAddress
        val bbsrEligible = CouponCalculator.filterEligibleForLocation(
            coupons = allCoupons,
            pinCode = "751024",
            locality = "Patia",
            fullAddress = "Patia, Bhubaneswar, Odisha 751024",
            nowMillis = now
        )
        assertEquals(listOf("BBSR20"), bbsrEligible.map { it.code })

        // Customer in Delhi 110001 sees ZERO offers -> UI shows "No Active Offers At Your Location"
        val delhiEligible = CouponCalculator.filterEligibleForLocation(
            coupons = allCoupons,
            pinCode = "110001",
            locality = "Connaught Place",
            fullAddress = "Connaught Place, New Delhi 110001",
            nowMillis = now
        )
        assertTrue(delhiEligible.isEmpty())

        // Evaluating a non-matching coupon explains it is not active at the customer's location
        val eval = CouponCalculator.evaluate(
            coupon = mumbaiPinOffer,
            subtotal = 300.0,
            deliveryFee = 25.0,
            pinCode = "110001",
            locality = "New Delhi",
            nowMillis = now
        )
        assertFalse(eval.applicable)
        assertTrue(eval.reason.contains("No Active Offers At Your Location", ignoreCase = true))

        // AppStrings exposes the exact requested empty-state message
        assertEquals(
            "No Active Offers At Your Location",
            AppStrings.forCode(IndianLanguage.ENGLISH.code).noOffersAtLocation
        )
    }

    @Test
    fun allLocationsOfferRequiresKnownCustomerLocation() {
        val globalOffer = CouponOffer(
            id = "g1",
            code = "WELCOME20",
            title = "Welcome Offer",
            discountType = "PERCENTAGE",
            discountValue = 20.0,
            targetLocationType = "ALL",
            active = true
        )
        assertFalse(CouponCalculator.isApplicableToLocation(globalOffer, "", "", ""))
        assertTrue(CouponCalculator.isApplicableToLocation(globalOffer, "751001", "Bhubaneswar", ""))
    }

    @Test
    fun vendorMultiPinParsingMergingRemovalAndHighCapacityWorkCleanly() {
        val parsed = VendorDeliveryPinUtils.extractValidPins("751002, 751003 751004; 12345, abcdef, 751002")
        assertEquals(listOf("751002", "751003", "751004"), parsed)

        val merged = VendorDeliveryPinUtils.mergeDeliveryPins("751001", parsed)
        assertEquals(listOf("751001", "751002", "751003", "751004"), merged)

        // Removing an extra PIN works, while primary PIN stays protected
        val afterRemoveExtra = VendorDeliveryPinUtils.removeDeliveryPin("751001", merged, "751003")
        assertEquals(listOf("751001", "751002", "751004"), afterRemoveExtra)

        val afterTryRemovePrimary = VendorDeliveryPinUtils.removeDeliveryPin("751001", afterRemoveExtra, "751001")
        assertEquals(listOf("751001", "751002", "751004"), afterTryRemovePrimary)

        // Supports > 25 delivery PIN codes (up to 100)
        val fortyPins = (751001..751040).map { it.toString() }
        val mergedForty = VendorDeliveryPinUtils.mergeDeliveryPins("751001", fortyPins)
        assertEquals(40, mergedForty.size)
    }

    @Test
    fun vendorMultiPinDeliveryEnablesStoreDiscoveryCheckoutAndProductSync() {
        val vendor = Vendor(
            id = "v_multi",
            shopName = "Aaharee Kitchen",
            pinCode = "751001",
            servicePinCodes = listOf("751001", "751002", "751024", "752050"),
            deliveryRadiusKm = 8.0,
            approved = true,
            active = true
        )

        assertTrue(vendor.deliversToPin("751001"))
        assertTrue(vendor.deliversToPin("751024"))
        assertTrue(vendor.deliversToPin("752050"))
        assertFalse(vendor.deliversToPin("110001"))

        // Explicit multi-PIN delivery zone is serviceable at checkout even if distance > 8 km
        val servicedBreakdown = OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = "FOOD",
            subtotal = 250.0,
            distanceKmRaw = 18.5,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = DeliverySettings(deliveryRadiusKm = 8.0),
            engine = CommissionEngineSettings(),
            deliveryPinCode = "752050"
        )
        assertTrue(servicedBreakdown.withinRadius)

        // Non-serviced PIN beyond radius remains blocked
        val unservicedBreakdown = OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = "FOOD",
            subtotal = 250.0,
            distanceKmRaw = 18.5,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = DeliverySettings(deliveryRadiusKm = 8.0),
            engine = CommissionEngineSettings(),
            deliveryPinCode = "110001"
        )
        assertFalse(unservicedBreakdown.withinRadius)

        // Updating a vendor's delivery PINs in DemoAdminStore syncs all of that vendor's products
        val store = DemoAdminStore()
        val firstVendor = store.vendors.value.first()
        val newPins = listOf(firstVendor.pinCode, "751010", "751020", "751030")
        store.updateVendor(
            vendorId = firstVendor.id,
            transform = { it.copy(servicePinCodes = newPins) },
            logType = "VENDOR_UPDATED",
            logSummary = "Added multi-PIN delivery zones"
        )
        val vendorProducts = store.products.value.filter { it.vendorId == firstVendor.id }
        assertTrue(vendorProducts.isNotEmpty())
        vendorProducts.forEach { prod ->
            assertEquals(newPins, prod.pinCodes)
        }
    }
}
