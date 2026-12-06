package com.example

import com.example.model.PartnerPayoutCalculator
import com.example.model.PartnerPayoutSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class PartnerPayoutCalculatorTest {

    @Test
    fun zeroDistanceAndWithinThreshold_paysOnlyBasePayMinusDeductions() {
        val settings = PartnerPayoutSettings(
            baseDeliveryAmount = 25.0,
            baseDistanceThresholdKm = 2.0,
            perKmRate = 10.0,
            incentivesEnabled = false,
            partnerCommissionEnabled = false,
            surgeEnabled = false,
            waitingPayEnabled = false,
            tipsPassThroughEnabled = true
        )

        val zeroKm = PartnerPayoutCalculator.calculate(settings, distanceKmRaw = 0.0)
        assertEquals(0.0, zeroKm.billableDistanceKm, 0.001)
        assertEquals(0.0, zeroKm.distancePay, 0.001)
        assertEquals(25.0, zeroKm.netPayout, 0.001)

        val withinThreshold = PartnerPayoutCalculator.calculate(settings, distanceKmRaw = 1.9)
        assertEquals(0.0, withinThreshold.billableDistanceKm, 0.001)
        assertEquals(0.0, withinThreshold.distancePay, 0.001)
        assertEquals(25.0, withinThreshold.netPayout, 0.001)
    }

    @Test
    fun billableDistanceWaitingGraceIncentivesAndPercentageCommission_roundsToTwoDecimals() {
        val settings = PartnerPayoutSettings(
            baseDeliveryAmount = 20.0,
            baseDistanceThresholdKm = 2.0,
            perKmRate = 8.33,
            incentivesEnabled = true,
            dailyTargetOrders = 5,
            dailyTargetBonus = 50.0,
            peakHourBonusEnabled = true,
            peakHourBonusAmount = 15.0,
            partnerCommissionEnabled = true,
            partnerCommissionType = "PERCENTAGE",
            partnerCommissionValue = 10.0,
            surgeEnabled = true,
            surgeMultiplier = 1.25,
            rainSurgeFlatBonus = 10.0,
            waitingPayEnabled = true,
            waitingGraceMinutes = 5,
            waitingChargePerMin = 2.0,
            tipsPassThroughEnabled = true,
            tipPassThroughPercent = 100.0
        )

        val breakdown = PartnerPayoutCalculator.calculate(
            settings = settings,
            distanceKmRaw = 5.333, // rounds to 5.33 -> billable = 3.33 km -> distPay = round2(3.33 * 8.33) = 27.74
            waitingMinutesRaw = 8, // 8 - 5 grace = 3 min -> 6.00
            tipAmountRaw = 30.0,   // 100% pass-through = 30.00
            completedOrdersCount = 4, // 5th order triggers milestone bonus = 50.00
            isPeakHour = true,     // peak bonus = 15.00
            riderTdsPercent = 1.0
        )

        assertEquals(3.33, breakdown.billableDistanceKm, 0.001)
        assertEquals(27.74, breakdown.distancePay, 0.001)
        assertEquals(65.0, breakdown.incentivePay, 0.001)
        // Surge = (20 + 27.74) * 0.25 + 10 = 11.935 + 10 = 21.94
        assertEquals(21.94, breakdown.surgePay, 0.001)
        assertEquals(3, breakdown.billableWaitingMinutes)
        assertEquals(6.0, breakdown.waitingPay, 0.001)
        assertEquals(30.0, breakdown.tipPay, 0.001)

        // Gross before tip = 20 + 27.74 + 65 + 21.94 + 6 = 140.68
        assertEquals(140.68, breakdown.grossBeforeTip, 0.001)
        // Commission = 10% of 140.68 = 14.07 (tips untouched)
        assertEquals(14.07, breakdown.commissionDeduction, 0.001)
        // After comm = 126.61, TDS 1% = 1.27
        assertEquals(1.27, breakdown.tdsDeduction, 0.001)
        // Net = 126.61 - 1.27 + 30.0 = 155.34
        assertEquals(155.34, breakdown.netPayout, 0.001)
    }

    @Test
    fun flatCommission_cappedAgainstGrossBeforeTipAndPreservesTips() {
        val settings = PartnerPayoutSettings(
            baseDeliveryAmount = 20.0,
            baseDistanceThresholdKm = 2.0,
            perKmRate = 8.0,
            incentivesEnabled = false,
            partnerCommissionEnabled = true,
            partnerCommissionType = "FLAT",
            partnerCommissionValue = 50.0, // exceeds 20.0 base pay
            waitingPayEnabled = false,
            surgeEnabled = false,
            tipsPassThroughEnabled = true,
            tipPassThroughPercent = 100.0
        )

        val breakdown = PartnerPayoutCalculator.calculate(
            settings = settings,
            distanceKmRaw = 1.0,
            tipAmountRaw = 40.0
        )
        assertEquals(20.0, breakdown.commissionDeduction, 0.001)
        assertEquals(40.0, breakdown.netPayout, 0.001)
    }

    @Test
    fun snapshotIsolation_ignoresSubsequentSettingsUpdates() {
        val originalSettings = PartnerPayoutSettings(
            baseDeliveryAmount = 22.0,
            baseDistanceThresholdKm = 2.0,
            perKmRate = 9.0,
            partnerCommissionEnabled = true,
            partnerCommissionType = "FLAT",
            partnerCommissionValue = 5.0
        )
        val snapshot = PartnerPayoutCalculator.snapshotFrom(
            settings = originalSettings,
            riderTdsPercent = 1.0,
            isPeakHour = false
        )

        // Admin later doubles rates globally; order uses its stored snapshot
        val updatedSettings = originalSettings.copy(baseDeliveryAmount = 50.0, perKmRate = 20.0)
        val fromSnapshot = PartnerPayoutCalculator.calculate(
            settings = snapshot.toSettings(),
            distanceKmRaw = 4.0,
            riderTdsPercent = snapshot.riderTdsPercent
        )
        val fromLive = PartnerPayoutCalculator.calculate(
            settings = updatedSettings,
            distanceKmRaw = 4.0,
            riderTdsPercent = 1.0
        )

        // Snapshot: 22 + (2 * 9) = 40 -> -5 flat = 35 -> -1% TDS (0.35) = 34.65
        assertEquals(34.65, fromSnapshot.netPayout, 0.001)
        // Live: 50 + (2 * 20) = 90 -> -5 flat = 85 -> -1% TDS (0.85) = 84.15
        assertEquals(84.15, fromLive.netPayout, 0.001)
    }
}
