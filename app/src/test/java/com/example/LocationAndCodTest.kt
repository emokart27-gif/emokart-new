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

    @Test
    fun adminPlatformFeeAppliesToCustomerOrderTotalAndCanBeWaived() {
        val vendor = com.example.model.Vendor(id = "v1", packagingFee = 10.0)
        val engine = com.example.model.CommissionEngineSettings()

        val customFeeBreakdown = com.example.model.OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = "FOOD",
            subtotal = 300.0,
            distanceKmRaw = 2.0,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = DeliverySettings(freeDeliveryAmount = 250.0, platformFee = 12.5),
            engine = engine
        )
        assertEquals(12.5, customFeeBreakdown.platformFee, 0.001)
        assertEquals(322.5, customFeeBreakdown.totalAmount, 0.001)

        val waivedBreakdown = com.example.model.OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = "FOOD",
            subtotal = 300.0,
            distanceKmRaw = 2.0,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = DeliverySettings(freeDeliveryAmount = 250.0, platformFee = 0.0),
            engine = engine
        )
        assertEquals(0.0, waivedBreakdown.platformFee, 0.001)
        assertEquals(310.0, waivedBreakdown.totalAmount, 0.001)
    }

    @Test
    fun adminOrderGstAppliesToCustomerTotalAndFormatsBillMetadata() {
        val vendor = com.example.model.Vendor(id = "v1", packagingFee = 20.0)
        val engine = com.example.model.CommissionEngineSettings()

        // 5% GST on (subtotal 300 + packaging 20) = ₹16.00; free delivery + platformFee ₹5 -> total = 341.00
        val gst5 = com.example.model.OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = "FOOD",
            subtotal = 300.0,
            distanceKmRaw = 2.0,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = DeliverySettings(freeDeliveryAmount = 250.0, platformFee = 5.0, orderGstPercent = 5.0),
            engine = engine
        )
        assertEquals(5.0, gst5.orderGstPercent, 0.001)
        assertEquals(16.0, gst5.orderGstAmount, 0.001)
        assertEquals(341.0, gst5.totalAmount, 0.001)

        // Clamped to max 28% and min 0%
        val clampedHigh = com.example.model.OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = "FOOD",
            subtotal = 100.0,
            distanceKmRaw = 1.0,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = DeliverySettings(freeDeliveryAmount = 50.0, platformFee = 0.0, orderGstPercent = 50.0),
            engine = engine
        )
        assertEquals(28.0, clampedHigh.orderGstPercent, 0.001)
        assertEquals(33.6, clampedHigh.orderGstAmount, 0.001)

        val clampedNeg = com.example.model.OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = "FOOD",
            subtotal = 100.0,
            distanceKmRaw = 1.0,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = DeliverySettings(freeDeliveryAmount = 50.0, platformFee = 0.0, orderGstPercent = -5.0),
            engine = engine
        )
        assertEquals(0.0, clampedNeg.orderGstPercent, 0.001)
        assertEquals(0.0, clampedNeg.orderGstAmount, 0.001)

        // PDF Bill naming & formatting helpers
        val sampleOrder = com.example.model.Order(id = "ord_99ab12cd")
        assertEquals("INV-99AB12CD", com.example.util.OrderBillPdfGenerator.invoiceNumber(sampleOrder))
        assertEquals("Aaharee_Online_Bill_AB12CD.pdf", com.example.util.OrderBillPdfGenerator.suggestedFileName(sampleOrder))
        assertEquals("5", com.example.util.OrderBillPdfGenerator.formatPercent(5.0))
        assertEquals("2.5", com.example.util.OrderBillPdfGenerator.formatPercent(2.5))
    }

    @Test
    fun packagingChargesUseVendorOverrideOrAdminDefaultAndIncludeInCustomerTotal() {
        val engine = com.example.model.CommissionEngineSettings(gstOnCommissionPercent = 18.0)

        // 1. Vendor has packagingFee = 0, Admin sets defaultPackagingCharge = 15 -> ₹15 applied
        val vendorDefault = com.example.model.Vendor(id = "v_def", packagingFee = 0.0)
        val deliveryWithAdminDefault = DeliverySettings(
            freeDeliveryAmount = 100.0,
            platformFee = 5.0,
            defaultPackagingCharge = 15.0,
            orderGstPercent = 0.0
        )
        val withAdminDefault = com.example.model.OrderFinancialCalculator.compute(
            vendor = vendorDefault,
            primaryCategory = "FOOD",
            subtotal = 200.0,
            distanceKmRaw = 1.0,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = deliveryWithAdminDefault,
            engine = engine
        )
        assertEquals(15.0, withAdminDefault.packagingFee, 0.001)
        assertEquals(220.0, withAdminDefault.totalAmount, 0.001)

        // 2. Vendor sets custom packagingFee = 25 -> ₹25 overrides Admin default ₹15
        val vendorCustom = com.example.model.Vendor(id = "v_custom", packagingFee = 25.0)
        val withVendorOverride = com.example.model.OrderFinancialCalculator.compute(
            vendor = vendorCustom,
            primaryCategory = "FOOD",
            subtotal = 200.0,
            distanceKmRaw = 1.0,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = deliveryWithAdminDefault,
            engine = engine
        )
        assertEquals(25.0, withVendorOverride.packagingFee, 0.001)
        assertEquals(230.0, withVendorOverride.totalAmount, 0.001)
    }

    @Test
    fun cancellationAbuseEngineEnforces24hAnd15mRulesAndCheckoutGuards() {
        val nowMs = 1_760_000_000_000L
        val minMs = 60_000L
        val hrMs = 60L * minMs
        fun ts(ms: Long) = com.google.firebase.Timestamp(java.util.Date(ms))

        // 1. Two non-rapid cancellations spread hours apart (< 3 in 24h) -> NOT flagged
        val twoSpreadLogs = listOf(
            com.example.model.CancellationLog(
                id = "c1", orderId = "o1",
                orderCreatedAt = ts(nowMs - 8 * hrMs),
                timestamp = ts(nowMs - 7 * hrMs)
            ),
            com.example.model.CancellationLog(
                id = "c2", orderId = "o2",
                orderCreatedAt = ts(nowMs - 2 * hrMs),
                timestamp = ts(nowMs - 1 * hrMs)
            )
        )
        val okDecision = com.example.model.CancellationAbuseEngine.evaluate(
            logs = twoSpreadLogs,
            serverNowMillis = nowMs
        )
        assertFalse(okDecision.abuseTriggered)
        assertFalse(okDecision.newIsFlagged)
        assertFalse(okDecision.newCodDisabled)
        assertEquals(2, okDecision.cancellationCount24h)

        // 2. Third cancellation within 24h -> triggers 24h block + isFlagged + codDisabled
        val three24hLogs = twoSpreadLogs + com.example.model.CancellationLog(
            id = "c3", orderId = "o3",
            orderCreatedAt = ts(nowMs - 30 * minMs),
            timestamp = ts(nowMs)
        )
        val decision24h = com.example.model.CancellationAbuseEngine.evaluate(
            logs = three24hLogs,
            serverNowMillis = nowMs
        )
        assertTrue(decision24h.abuseTriggered)
        assertTrue(decision24h.triggeredBy24hThreshold)
        assertTrue(decision24h.newIsFlagged)
        assertTrue(decision24h.newCodDisabled)
        assertEquals(3, decision24h.cancellationCount24h)
        assertEquals(nowMs + 24 * hrMs, decision24h.newBlockedUntilMillis)

        // 3. Two orders placed AND cancelled within 15 minutes -> triggers 24h block + COD lock
        val rapid15mLogs = listOf(
            com.example.model.CancellationLog(
                id = "r1", orderId = "or1",
                orderCreatedAt = ts(nowMs - 10 * minMs),
                timestamp = ts(nowMs - 6 * minMs)
            ),
            com.example.model.CancellationLog(
                id = "r2", orderId = "or2",
                orderCreatedAt = ts(nowMs - 4 * minMs),
                timestamp = ts(nowMs)
            )
        )
        val decisionRapid = com.example.model.CancellationAbuseEngine.evaluate(
            logs = rapid15mLogs,
            serverNowMillis = nowMs
        )
        assertTrue(decisionRapid.abuseTriggered)
        assertTrue(decisionRapid.triggeredBy15mRapidThreshold)
        assertTrue(decisionRapid.newIsFlagged)
        assertTrue(decisionRapid.newCodDisabled)
        assertEquals(2, decisionRapid.rapidPlaceAndCancelCount15m)
        assertEquals(nowMs + 24 * hrMs, decisionRapid.newBlockedUntilMillis)

        // 4. Old cancellations (>24h ago) do not count toward the 24h limit
        val staleLogs = listOf(
            com.example.model.CancellationLog(id = "s1", orderId = "os1", timestamp = ts(nowMs - 30 * hrMs)),
            com.example.model.CancellationLog(id = "s2", orderId = "os2", timestamp = ts(nowMs - 26 * hrMs)),
            com.example.model.CancellationLog(id = "s3", orderId = "os3", timestamp = ts(nowMs))
        )
        val staleDecision = com.example.model.CancellationAbuseEngine.evaluate(staleLogs, nowMs)
        assertFalse(staleDecision.abuseTriggered)
        assertEquals(1, staleDecision.cancellationCount24h)

        // 5. Checkout guard enforcement: cooldown block, COD restriction, expired cooldown, suspension
        val blockedAcc = com.example.model.Account(
            id = "a1",
            blocked = false,
            blockedUntil = ts(nowMs + 12 * hrMs),
            codDisabled = true,
            isFlagged = true
        )
        val cooldownGuard = com.example.model.CancellationAbuseEngine.canPlaceOrder(
            account = blockedAcc,
            paymentMethod = "UPI",
            globalCodEnabled = true,
            nowMillis = nowMs
        )
        assertFalse(cooldownGuard.allowed)
        assertTrue(cooldownGuard.blockedByCooldown)

        val codLockedAcc = blockedAcc.copy(blockedUntil = ts(nowMs - 1 * hrMs))
        val codGuard = com.example.model.CancellationAbuseEngine.canPlaceOrder(
            account = codLockedAcc,
            paymentMethod = "COD",
            globalCodEnabled = true,
            nowMillis = nowMs
        )
        assertFalse(codGuard.allowed)
        assertTrue(codGuard.blockedByCodRestriction)

        val onlineAfterCooldown = com.example.model.CancellationAbuseEngine.canPlaceOrder(
            account = codLockedAcc,
            paymentMethod = "UPI",
            globalCodEnabled = true,
            nowMillis = nowMs
        )
        assertTrue(onlineAfterCooldown.allowed)

        val suspendedGuard = com.example.model.CancellationAbuseEngine.canPlaceOrder(
            account = codLockedAcc.copy(blocked = true),
            paymentMethod = "UPI",
            globalCodEnabled = true,
            nowMillis = nowMs
        )
        assertFalse(suspendedGuard.allowed)
        assertTrue(suspendedGuard.blockedByPermanentSuspension)
    }

    @Test
    fun stageBasedCancellationFees_andCheckoutPendingFeeDue_computeAccurately() {
        val policy = com.example.model.CancellationFeePolicy(
            enabled = true,
            freeBeforeVendorAccept = true,
            afterAcceptPercent = 10.0,
            afterPreparingPercent = 50.0,
            afterReadyOrPickedUpPercent = 100.0,
            flatMinimumFee = 20.0,
            maxPenaltyCap = 250.0
        )

        // 1. Free before vendor acceptance
        val placed = com.example.model.CancellationAbuseEngine.calculateCancellationFee(
            rawStatus = "PLACED",
            orderSubtotal = 300.0,
            orderTotal = 340.0,
            policy = policy
        )
        assertTrue(placed.isFree)
        assertEquals(0.0, placed.feeAmount, 0.01)

        // 2. After acceptance: 10% of ₹150 = ₹15, raised to minimum ₹20
        val acceptedLow = com.example.model.CancellationAbuseEngine.calculateCancellationFee(
            rawStatus = "ACCEPTED",
            orderSubtotal = 150.0,
            orderTotal = 180.0,
            policy = policy
        )
        assertFalse(acceptedLow.isFree)
        assertEquals(20.0, acceptedLow.feeAmount, 0.01)

        // 3. After cooking starts: 50% of ₹300 = ₹150; 50% of ₹800 = ₹400 capped at ₹250
        val prepMid = com.example.model.CancellationAbuseEngine.calculateCancellationFee(
            rawStatus = "PREPARING",
            orderSubtotal = 300.0,
            orderTotal = 340.0,
            policy = policy
        )
        assertEquals(150.0, prepMid.feeAmount, 0.01)

        val prepCapped = com.example.model.CancellationAbuseEngine.calculateCancellationFee(
            rawStatus = "PREPARING",
            orderSubtotal = 800.0,
            orderTotal = 860.0,
            policy = policy
        )
        assertEquals(250.0, prepCapped.feeAmount, 0.01)

        // 4. Policy disabled -> ₹0 at any stage
        val disabled = com.example.model.CancellationAbuseEngine.calculateCancellationFee(
            rawStatus = "OUT_FOR_DELIVERY",
            orderSubtotal = 500.0,
            orderTotal = 540.0,
            policy = policy.copy(enabled = false)
        )
        assertTrue(disabled.isFree)
        assertEquals(0.0, disabled.feeAmount, 0.01)

        // 5. Checkout OrderFinancialCalculator transparently adds pendingCancellationFeeDue to Grand Total
        val vendor = com.example.model.Vendor(id = "v1", shopName = "Spice", category = "FOOD", commissionRate = 15.0)
        val delivery = DeliverySettings(
            baseDeliveryCharge = 25.0,
            perKmCharge = 0.0,
            freeDeliveryAmount = 500.0,
            platformFee = 5.0,
            orderGstPercent = 5.0
        )
        val withoutDue = com.example.model.OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = "FOOD",
            subtotal = 200.0,
            distanceKmRaw = 2.0,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = delivery,
            engine = com.example.model.CommissionEngineSettings(),
            pendingCancellationFeeDue = 0.0
        )
        val withDue = com.example.model.OrderFinancialCalculator.compute(
            vendor = vendor,
            primaryCategory = "FOOD",
            subtotal = 200.0,
            distanceKmRaw = 2.0,
            tipAmount = 0.0,
            discountAmount = 0.0,
            delivery = delivery,
            engine = com.example.model.CommissionEngineSettings(),
            pendingCancellationFeeDue = 85.0
        )
        assertEquals(85.0, withDue.pendingCancellationFeeDue, 0.01)
        assertEquals(withoutDue.totalAmount + 85.0, withDue.totalAmount, 0.01)
    }
}
