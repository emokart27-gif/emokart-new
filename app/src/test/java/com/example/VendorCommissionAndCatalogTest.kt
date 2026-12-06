package com.example

import com.example.model.CatalogCategory
import com.example.model.CatalogSubCategory
import com.example.model.CatalogValidationUtils
import com.example.model.CommissionEngineSettings
import com.example.model.DeliverySettings
import com.example.model.OrderFinancialCalculator
import com.example.model.Vendor
import com.example.model.VendorCommissionCalculator
import com.example.model.VendorCommissionConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VendorCommissionAndCatalogTest {

    private val globalPercentageCfg = VendorCommissionConfig(
        commissionModel = "PERCENTAGE",
        defaultCommissionPercent = 15.0,
        defaultFlatFeePerOrder = 0.0,
        calculationBase = "SUBTOTAL",
        payoutCycle = "WEEKLY",
        minPayoutThreshold = 200.0
    )

    private val baseEngine = CommissionEngineSettings(
        excludePackagingFromCommission = true,
        gstOnCommissionPercent = 18.0,
        tcsPercent = 1.0,
        vendorTdsPercent = 1.0
    )

    @Test
    fun percentageModelOnSubtotalCalculatesExpectedCommissionAndNet() {
        val vendor = Vendor(id = "v1", useGlobalCommission = true, commissionRate = 12.0)
        val rule = VendorCommissionCalculator.resolveRule(vendor, globalPercentageCfg, nowMillis = 1_700_000_000_000L)
        assertFalse(rule.isCustomOverride)
        assertEquals("PERCENTAGE", rule.model)
        assertEquals(15.0, rule.commissionPercent, 0.001)

        val res = VendorCommissionCalculator.calculate(
            vendor = vendor,
            globalConfig = globalPercentageCfg,
            subtotal = 500.0,
            packagingFee = 20.0,
            deliveryFee = 30.0,
            platformFee = 5.0,
            promoVendorShare = 0.0,
            refundAmount = 0.0,
            engine = baseEngine,
            nowMillis = 1_700_000_000_000L
        )
        // Commission = 15% of 500 = 75.0
        assertEquals(75.0, res.totalCommission, 0.01)
        // GST = 18% of 75 = 13.5, TCS = 1% of 500 = 5.0, TDS = 1% of 500 = 5.0
        assertEquals(13.5, res.gstOnCommission, 0.01)
        assertEquals(5.0, res.tcsAmount, 0.01)
        assertEquals(5.0, res.vendorTdsAmount, 0.01)
        // Net = (500 + 20) - 75 - 13.5 - 5 - 5 = 421.5
        assertEquals(421.5, res.netVendorEarnings, 0.01)
    }

    @Test
    fun flatAndHybridCustomOverridesWithGrossOrderBaseAndRefunds() {
        val flatVendor = Vendor(
            id = "v_flat",
            useGlobalCommission = false,
            commissionModel = "FLAT",
            commissionRate = 0.0,
            flatCommissionFee = 35.0,
            calculationBase = "SUBTOTAL",
            payoutCycle = "DAILY",
            minPayoutThreshold = 100.0
        )
        val flatRule = VendorCommissionCalculator.resolveRule(flatVendor, globalPercentageCfg)
        assertTrue(flatRule.isCustomOverride)
        assertEquals("FLAT", flatRule.model)
        val flatRes = VendorCommissionCalculator.calculate(
            vendor = flatVendor,
            globalConfig = globalPercentageCfg,
            subtotal = 400.0,
            packagingFee = 10.0,
            deliveryFee = 25.0,
            platformFee = 5.0,
            promoVendorShare = 0.0,
            refundAmount = 50.0,
            engine = baseEngine
        )
        assertEquals(35.0, flatRes.totalCommission, 0.01)
        // GST = 6.3, TCS = 4.0, TDS = 4.0, Refund = 50.0 => Net = 410 - 35 - 6.3 - 4 - 4 - 50 = 310.7
        assertEquals(310.7, flatRes.netVendorEarnings, 0.01)

        val hybridVendor = Vendor(
            id = "v_hybrid",
            useGlobalCommission = false,
            commissionModel = "HYBRID",
            commissionRate = 10.0,
            flatCommissionFee = 15.0,
            calculationBase = "GROSS_ORDER_VALUE",
            payoutCycle = "BI_WEEKLY",
            minPayoutThreshold = 300.0
        )
        val hybridRes = VendorCommissionCalculator.calculate(
            vendor = hybridVendor,
            globalConfig = globalPercentageCfg,
            subtotal = 500.0,
            packagingFee = 20.0,
            deliveryFee = 30.0,
            platformFee = 10.0,
            promoVendorShare = 0.0,
            refundAmount = 0.0,
            engine = baseEngine.copy(excludePackagingFromCommission = false)
        )
        // Gross base = 500 + 20 + 30 + 10 = 560 => 10% (56) + 15 flat = 71.0
        assertEquals(71.0, hybridRes.totalCommission, 0.01)
    }

    @Test
    fun effectiveDatesFallBackToGlobalOutsideWindowAndOrderFreezesSnapshot() {
        val scheduledVendor = Vendor(
            id = "v_sched",
            useGlobalCommission = false,
            commissionModel = "PERCENTAGE",
            commissionRate = 8.0,
            commissionEffectiveFromMillis = 2_000_000L,
            commissionEffectiveToMillis = 3_000_000L
        )
        // Before effective start -> falls back to global default (15%)
        val beforeRule = VendorCommissionCalculator.resolveRule(scheduledVendor, globalPercentageCfg, nowMillis = 1_500_000L)
        assertFalse(beforeRule.isCustomOverride)
        assertEquals(15.0, beforeRule.commissionPercent, 0.001)

        // Inside effective window -> uses custom override (8%)
        val activeRule = VendorCommissionCalculator.resolveRule(scheduledVendor, globalPercentageCfg, nowMillis = 2_500_000L)
        assertTrue(activeRule.isCustomOverride)
        assertEquals(8.0, activeRule.commissionPercent, 0.001)

        // After effective end -> falls back to global default (15%)
        val afterRule = VendorCommissionCalculator.resolveRule(scheduledVendor, globalPercentageCfg, nowMillis = 3_500_000L)
        assertFalse(afterRule.isCustomOverride)
        assertEquals(15.0, afterRule.commissionPercent, 0.001)

        // OrderFinancialCalculator freezes the vendor rule onto the order snapshot
        val breakdown = OrderFinancialCalculator.compute(
            vendor = scheduledVendor,
            primaryCategory = "FOOD",
            subtotal = 500.0,
            distanceKmRaw = 3.0,
            tipAmount = 20.0,
            discountAmount = 0.0,
            delivery = DeliverySettings(),
            engine = baseEngine,
            vendorCommissionConfig = globalPercentageCfg,
            nowMillis = 2_500_000L
        )
        assertTrue(breakdown.vendorUsedCustomOverride)
        assertEquals(8.0, breakdown.commissionPercent, 0.001)
        assertEquals(40.0, breakdown.commissionAmount, 0.01)
    }

    @Test
    fun catalogValidationUtilsSlugDuplicatesAndActiveParentFiltering() {
        assertEquals("south-indian-food", CatalogValidationUtils.toSlug("  South Indian & Food! "))
        assertEquals("SOUTH_INDIAN", CatalogValidationUtils.toCategoryCode("South Indian"))

        val categories = listOf(
            CatalogCategory(id = "c1", code = "FOOD", name = "Food", active = true),
            CatalogCategory(id = "c2", code = "GROCERY", name = "Grocery", active = false)
        )
        assertTrue(CatalogValidationUtils.hasDuplicateCategoryName(categories, "food"))
        assertFalse(CatalogValidationUtils.hasDuplicateCategoryName(categories, "food", excludeId = "c1"))
        assertFalse(CatalogValidationUtils.hasDuplicateCategoryName(categories, "Bakery"))

        val subs = listOf(
            CatalogSubCategory(id = "s1", categoryCode = "FOOD", name = "Biryani", active = true),
            CatalogSubCategory(id = "s2", categoryCode = "FOOD", name = "Disabled Dish", active = false),
            CatalogSubCategory(id = "s3", categoryCode = "GROCERY", name = "Atta & Rice", active = true)
        )
        assertTrue(CatalogValidationUtils.hasDuplicateSubCategoryName(subs, "FOOD", "biryani"))
        assertFalse(CatalogValidationUtils.hasDuplicateSubCategoryName(subs, "GROCERY", "biryani"))

        // Only s1 should remain visible: s2 is inactive, s3's parent category (GROCERY) is inactive
        val activeCategories = categories.filter { it.active }
        val activeVisibleSubs = CatalogValidationUtils.filterActiveSubCategories(activeCategories, subs)
        assertEquals(1, activeVisibleSubs.size)
        assertEquals("s1", activeVisibleSubs.first().id)
    }
}
