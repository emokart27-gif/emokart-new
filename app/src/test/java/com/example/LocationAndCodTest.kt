package com.example

import com.example.location.LocationAddressParser
import com.example.model.DeliverySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationAndCodTest {

    @Test
    fun extractIndianPinCodePrefersTrailingPinAndIgnoresPhonesAndInvalidPrefixes() {
        // Should pick trailing PIN (751024), NOT leading 6-digit plot number (123456)
        assertEquals(
            "751024",
            LocationAddressParser.extractIndianPinCode("Plot 123456, Patia, Bhubaneswar, Odisha 751024, India")
        )
        // Should ignore 10-digit Indian phone numbers and leading-zero numbers
        assertEquals(
            "",
            LocationAddressParser.extractIndianPinCode("Call 9876543210 or 012345 near Main Road")
        )
        assertEquals(
            "560034",
            LocationAddressParser.extractIndianPinCode("Call 8093432712, Koramangala 4th Block, Bengaluru 560034")
        )
        assertFalse(LocationAddressParser.isValidIndianPin("000001"))
        assertFalse(LocationAddressParser.isValidIndianPin("912345"))
        assertFalse(LocationAddressParser.isValidIndianPin("40001"))
        assertTrue(LocationAddressParser.isValidIndianPin("400001"))
        assertTrue(LocationAddressParser.isValidIndianPin("751024"))
    }

    @Test
    fun buildFullAddressPreservesPlaceNameFullStreetAndVerifiedPin() {
        // Combines landmark name + formatted address without losing either
        assertEquals(
            "KIIT Square, Patia, Bhubaneswar, Odisha 751024, India",
            LocationAddressParser.buildFullAddress(
                placeName = "KIIT Square",
                formattedAddress = "Patia, Bhubaneswar, Odisha 751024, India",
                verifiedPin = "751024"
            )
        )
        // Appends verified PIN if formatted_address omitted it
        assertEquals(
            "Saheed Nagar Market, Saheed Nagar, Bhubaneswar, Odisha, India - 751007",
            LocationAddressParser.buildFullAddress(
                placeName = "Saheed Nagar Market",
                formattedAddress = "Saheed Nagar, Bhubaneswar, Odisha, India",
                verifiedPin = "751007"
            )
        )
        // Does NOT duplicate placeName when already inside formattedAddress
        assertEquals(
            "Salt Lake Sector V, Bidhannagar, West Bengal 700091, India",
            LocationAddressParser.buildFullAddress(
                placeName = "Salt Lake Sector V",
                formattedAddress = "Salt Lake Sector V, Bidhannagar, West Bengal 700091, India",
                verifiedPin = "700091"
            )
        )
        // Never appends invalid/blank PIN (never fabricates 400001)
        assertEquals(
            "Saheed Nagar, Bhubaneswar, Odisha, India",
            LocationAddressParser.buildFullAddress(
                placeName = "",
                formattedAddress = "Saheed Nagar, Bhubaneswar, Odisha, India",
                verifiedPin = ""
            )
        )
    }

    @Test
    fun isPlusCodeOnlyDetectsRawPlusCodesWithoutFullStreetAddress() {
        assertTrue(LocationAddressParser.isPlusCodeOnly("7RRG+6H Bhubaneswar, Odisha"))
        assertFalse(LocationAddressParser.isPlusCodeOnly("Janpath Road, Saheed Nagar, Bhubaneswar, Odisha 751007, India"))
        assertFalse(LocationAddressParser.isPlusCodeOnly("7RRG+6H, Janpath Road, Saheed Nagar, Bhubaneswar, Odisha"))
    }

    @Test
    fun deliverySettingsCodToggleGatesPaymentMethodsCorrectly() {
        // Default DeliverySettings has COD enabled
        assertTrue(DeliverySettings().codEnabled)

        // UPI on + COD on
        assertEquals("UPI", DeliverySettings.resolveDefaultPaymentMethod(upiEnabled = true, codEnabled = true))
        assertTrue(DeliverySettings.isPaymentMethodAllowed("COD", upiEnabled = true, codEnabled = true))
        assertTrue(DeliverySettings.isPaymentMethodAllowed("UPI", upiEnabled = true, codEnabled = true))
        assertTrue(DeliverySettings.isPaymentMethodAllowed("ONLINE", upiEnabled = true, codEnabled = true))

        // UPI on + COD off -> COD blocked, default UPI
        assertEquals("UPI", DeliverySettings.resolveDefaultPaymentMethod(upiEnabled = true, codEnabled = false))
        assertFalse(DeliverySettings.isPaymentMethodAllowed("COD", upiEnabled = true, codEnabled = false))
        assertTrue(DeliverySettings.isPaymentMethodAllowed("UPI", upiEnabled = true, codEnabled = false))
        assertTrue(DeliverySettings.isPaymentMethodAllowed("ONLINE", upiEnabled = true, codEnabled = false))

        // UPI off + COD on -> default COD
        assertEquals("COD", DeliverySettings.resolveDefaultPaymentMethod(upiEnabled = false, codEnabled = true))
        assertTrue(DeliverySettings.isPaymentMethodAllowed("COD", upiEnabled = false, codEnabled = true))
        assertFalse(DeliverySettings.isPaymentMethodAllowed("UPI", upiEnabled = false, codEnabled = true))

        // UPI off + COD off -> default ONLINE, both UPI and COD blocked
        assertEquals("ONLINE", DeliverySettings.resolveDefaultPaymentMethod(upiEnabled = false, codEnabled = false))
        assertFalse(DeliverySettings.isPaymentMethodAllowed("COD", upiEnabled = false, codEnabled = false))
        assertFalse(DeliverySettings.isPaymentMethodAllowed("UPI", upiEnabled = false, codEnabled = false))
        assertTrue(DeliverySettings.isPaymentMethodAllowed("ONLINE", upiEnabled = false, codEnabled = false))
    }
}
