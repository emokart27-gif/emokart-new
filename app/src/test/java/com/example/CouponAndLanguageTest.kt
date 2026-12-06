package com.example

import com.example.model.CouponCalculator
import com.example.model.CouponOffer
import com.example.util.AppStrings
import com.example.util.IndianLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CouponAndLanguageTest {

    @Test
    fun percentageCouponAppliesMaxDiscountCapAndPinTargeting() {
        val coupon = CouponOffer(
            id = "cpn_1",
            code = "MUMBAI25",
            title = "Mumbai 25% Off",
            discountType = "PERCENTAGE",
            discountValue = 25.0,
            maxDiscountAmount = 80.0,
            minOrderAmount = 200.0,
            targetLocationType = "PIN_CODES",
            targetPinCodes = listOf("400001", "400002"),
            active = true
        )

        val valid = CouponCalculator.evaluate(
            coupon = coupon,
            subtotal = 500.0,
            deliveryFee = 35.0,
            pinCode = "400001",
            locality = "Fort, Mumbai",
            primaryCategory = "FOOD"
        )
        assertTrue(valid.applicable)
        assertEquals(80.0, valid.discountAmount, 0.01)

        val wrongPin = CouponCalculator.evaluate(
            coupon = coupon,
            subtotal = 500.0,
            deliveryFee = 35.0,
            pinCode = "751001",
            locality = "Bhubaneswar",
            primaryCategory = "FOOD"
        )
        assertFalse(wrongPin.applicable)
    }

    @Test
    fun flatAndFreeDeliveryCouponsEvaluateCityAreaAndMinimumOrder() {
        val cityFlat = CouponOffer(
            id = "cpn_2",
            code = "BBSR50",
            title = "Bhubaneswar Flat 50",
            discountType = "FLAT",
            discountValue = 50.0,
            minOrderAmount = 199.0,
            targetLocationType = "CITY_AREA",
            targetLocationNames = listOf("Bhubaneswar", "Cuttack"),
            active = true
        )

        val tooLow = CouponCalculator.evaluate(
            coupon = cityFlat,
            subtotal = 150.0,
            deliveryFee = 30.0,
            pinCode = "751001",
            locality = "Saheed Nagar, Bhubaneswar",
            primaryCategory = "FOOD"
        )
        assertFalse(tooLow.applicable)

        val matchedCity = CouponCalculator.evaluate(
            coupon = cityFlat,
            subtotal = 250.0,
            deliveryFee = 30.0,
            pinCode = "751001",
            locality = "Saheed Nagar, Bhubaneswar",
            primaryCategory = "FOOD"
        )
        assertTrue(matchedCity.applicable)
        assertEquals(50.0, matchedCity.discountAmount, 0.01)

        val freeDel = CouponOffer(
            id = "cpn_3",
            code = "FREEDEL",
            title = "Free Delivery",
            discountType = "FREE_DELIVERY",
            minOrderAmount = 100.0,
            targetLocationType = "ALL",
            active = true
        )
        val freeRes = CouponCalculator.evaluate(
            coupon = freeDel,
            subtotal = 220.0,
            deliveryFee = 45.0,
            pinCode = "400001",
            locality = "Mumbai",
            primaryCategory = "GROCERY"
        )
        assertTrue(freeRes.applicable)
        assertTrue(freeRes.freeDeliveryApplied)
        assertEquals(45.0, freeRes.discountAmount, 0.01)
    }

    @Test
    fun expiredAndExhaustedCouponsAreRejected() {
        val now = 1_700_000_000_000L
        val expired = CouponOffer(
            id = "cpn_exp",
            code = "OLD20",
            title = "Expired",
            discountType = "FLAT",
            discountValue = 20.0,
            validUntilMillis = now - 10_000L,
            active = true
        )
        assertFalse(
            CouponCalculator.evaluate(expired, 300.0, 20.0, "400001", "Mumbai", "FOOD", now).applicable
        )

        val exhausted = CouponOffer(
            id = "cpn_max",
            code = "MAXED",
            title = "Maxed",
            discountType = "FLAT",
            discountValue = 20.0,
            usageLimit = 5,
            usedCount = 5,
            active = true
        )
        assertFalse(
            CouponCalculator.evaluate(exhausted, 300.0, 20.0, "400001", "Mumbai", "FOOD", now).applicable
        )
    }

    @Test
    fun allElevenIndianLanguagesProvideNonBlankLocalizedStrings() {
        assertEquals(11, IndianLanguage.entries.size)
        IndianLanguage.entries.forEach { lang ->
            val s = AppStrings.forCode(lang.code)
            assertEquals(lang, s.language)
            assertTrue("Explore blank for ${lang.code}", s.explore.isNotBlank())
            assertTrue("Banner headline blank for ${lang.code}", s.bannerHeadline.isNotBlank())
            assertFalse("Banner headline must not mention PIN", s.bannerHeadline.contains("PIN", ignoreCase = true))
            assertFalse("Banner headline must not mention Food", s.bannerHeadline.contains("Food", ignoreCase = true))
            assertTrue("SOS title blank for ${lang.code}", s.sosTitle.isNotBlank())
        }
    }
}
