package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class CancellationLog(
    @DocumentId val id: String = "",
    val accountId: String = "",
    val userAuthUid: String = "",
    val orderId: String = "",
    val vendorName: String = "",
    val orderTotal: Double = 0.0,
    val orderStatusAtCancel: String = "pending",
    val reason: String = "",
    val cancellationFeeAmount: Double = 0.0,
    val suspiciousAlertSent: Boolean = false,
    val orderCreatedAt: Timestamp? = null,
    @ServerTimestamp val timestamp: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CancellationFeePolicy(
    val enabled: Boolean = true,
    val freeBeforeVendorAccept: Boolean = true,
    val afterAcceptPercent: Double = 10.0,
    val afterPreparingPercent: Double = 50.0,
    val afterReadyOrPickedUpPercent: Double = 100.0,
    val flatMinimumFee: Double = 20.0,
    val maxPenaltyCap: Double = 250.0,
    val notifyVendorOnSuspiciousCancel: Boolean = true,
    val notifyRiderOnSuspiciousCancel: Boolean = true
)

data class CancellationFeeEstimate(
    val stageCode: String,
    val stageLabel: String,
    val feePercent: Double,
    val feeAmount: Double,
    val isFree: Boolean,
    val explanation: String
)

data class CancellationAbuseDecision(
    val cancellationCount24h: Int,
    val rapidPlaceAndCancelCount15m: Int,
    val triggeredBy24hThreshold: Boolean,
    val triggeredBy15mRapidThreshold: Boolean,
    val abuseTriggered: Boolean,
    val newBlockedUntilMillis: Long?,
    val newCodDisabled: Boolean,
    val newIsFlagged: Boolean,
    val triggerSummary: String
)

data class OrderPlacementGuardResult(
    val allowed: Boolean,
    val blockedByPermanentSuspension: Boolean = false,
    val blockedByCooldown: Boolean = false,
    val blockedByCodRestriction: Boolean = false,
    val unblockFormattedTime: String? = null,
    val message: String = ""
)

data class OrderCancellationOutcome(
    val orderId: String,
    val decision: CancellationAbuseDecision,
    val feeEstimate: CancellationFeeEstimate = CancellationFeeEstimate(
        stageCode = "pending",
        stageLabel = "Before Vendor Acceptance",
        feePercent = 0.0,
        feeAmount = 0.0,
        isFree = true,
        explanation = "Free cancellation before store accepts your order."
    ),
    val vendorAlerted: Boolean = false,
    val riderAlerted: Boolean = false
)

/**
 * Pure, deterministic anti-abuse and stage-based cancellation fee evaluator.
 * All timestamps passed in production MUST originate from Firestore server timestamps
 * so local device clock changes cannot bypass cooldown windows.
 */
object CancellationAbuseEngine {
    const val WINDOW_24H_MS: Long = 24L * 60L * 60L * 1000L
    const val WINDOW_15M_MS: Long = 15L * 60L * 1000L
    const val BLOCK_DURATION_24H_MS: Long = 24L * 60L * 60L * 1000L
    const val MAX_CANCELS_24H: Int = 3
    const val MAX_RAPID_PLACE_AND_CANCEL_15M: Int = 2

    val quickCancelReasons: List<String> = listOf(
        "Ordered by mistake",
        "Changed my mind",
        "Delivery taking too long",
        "Found a better option",
        "Wrong delivery address"
    )

    private fun round2(value: Double): Double = kotlin.math.round(value * 100.0) / 100.0

    fun normalizeOrderStatusAtCancel(rawStatus: String): String = when (rawStatus.trim().uppercase(Locale.US)) {
        "PLACED", "PAYMENT_PENDING", "PENDING" -> "pending"
        "ACCEPTED" -> "accepted"
        "PREPARING" -> "preparing"
        "READY_FOR_PICKUP", "DRIVER_ASSIGNED", "REACHED_SHOP", "PICKED_UP" -> "ready_for_pickup"
        "OUT_FOR_DELIVERY" -> "out_for_delivery"
        else -> rawStatus.trim().lowercase(Locale.US).ifBlank { "pending" }
    }

    fun calculateCancellationFee(
        rawStatus: String,
        orderSubtotal: Double,
        orderTotal: Double,
        policy: CancellationFeePolicy = CancellationFeePolicy()
    ): CancellationFeeEstimate {
        val stage = normalizeOrderStatusAtCancel(rawStatus)
        val baseAmount = (if (orderSubtotal > 0.0) orderSubtotal else orderTotal).coerceAtLeast(0.0)
        val maxChargeable = orderTotal.coerceAtLeast(baseAmount).coerceAtLeast(0.0)

        if (!policy.enabled || maxChargeable <= 0.0) {
            return CancellationFeeEstimate(
                stageCode = stage,
                stageLabel = stageDisplayName(stage),
                feePercent = 0.0,
                feeAmount = 0.0,
                isFree = true,
                explanation = "No cancellation fee applies."
            )
        }

        val (pct, label, reason) = when (stage) {
            "pending" -> {
                if (policy.freeBeforeVendorAccept) {
                    Triple(0.0, "Before Vendor Acceptance", "Free cancellation before the store accepts your order.")
                } else {
                    val p = policy.afterAcceptPercent.coerceIn(0.0, 100.0)
                    Triple(p, "Order Placed", "A cancellation fee applies to prevent order spam.")
                }
            }
            "accepted" -> {
                val p = policy.afterAcceptPercent.coerceIn(0.0, 100.0)
                Triple(p, "After Vendor Accepted", "The store has already accepted your order; a partial cancellation fee applies.")
            }
            "preparing" -> {
                val p = policy.afterPreparingPercent.coerceIn(0.0, 100.0)
                Triple(p, "Cooking / Preparing Started", "Food preparation has started; a stage penalty covers kitchen costs.")
            }
            else -> {
                val p = policy.afterReadyOrPickedUpPercent.coerceIn(0.0, 100.0)
                Triple(p, "Ready / Dispatched", "Order is packed or out with a rider; full stage cancellation penalty applies.")
            }
        }

        if (pct <= 0.0) {
            return CancellationFeeEstimate(
                stageCode = stage,
                stageLabel = label,
                feePercent = 0.0,
                feeAmount = 0.0,
                isFree = true,
                explanation = reason
            )
        }

        val rawPercentFee = baseAmount * (pct / 100.0)
        val withMin = maxOf(rawPercentFee, policy.flatMinimumFee.coerceAtLeast(0.0))
        val cap = policy.maxPenaltyCap.coerceAtLeast(0.0)
        val capped = if (cap > 0.0) minOf(withMin, cap) else withMin
        val finalFee = round2(minOf(capped, maxChargeable).coerceAtLeast(0.0))

        return CancellationFeeEstimate(
            stageCode = stage,
            stageLabel = label,
            feePercent = round2(pct),
            feeAmount = finalFee,
            isFree = finalFee <= 0.0,
            explanation = reason
        )
    }

    fun stageDisplayName(stageCode: String): String = when (stageCode) {
        "pending" -> "Before Vendor Acceptance"
        "accepted" -> "After Vendor Accepted"
        "preparing" -> "Cooking / Preparing Started"
        "ready_for_pickup" -> "Ready / Rider Assigned"
        "out_for_delivery" -> "Out for Delivery"
        else -> stageCode.replace("_", " ").replaceFirstChar { it.uppercaseChar() }
    }

    fun isSuspiciousCancellation(
        decision: CancellationAbuseDecision,
        stageCode: String
    ): Boolean {
        if (decision.abuseTriggered) return true
        if (decision.cancellationCount24h >= 2) return true
        if (decision.rapidPlaceAndCancelCount15m >= 1 && stageCode in listOf("accepted", "preparing", "ready_for_pickup", "out_for_delivery")) {
            return true
        }
        return false
    }

    fun formatUnlockTime(millis: Long): String {
        val sdf = SimpleDateFormat("dd MMM, hh:mm a", Locale.US)
        return sdf.format(Date(millis))
    }

    fun evaluate(
        logs: List<CancellationLog>,
        serverNowMillis: Long,
        existingBlockedUntilMillis: Long? = null,
        existingCodDisabled: Boolean = false,
        existingIsFlagged: Boolean = false
    ): CancellationAbuseDecision {
        val cutoff24h = serverNowMillis - WINDOW_24H_MS
        val cutoff15m = serverNowMillis - WINDOW_15M_MS
        val futureSkewAllowanceMs = 60_000L

        val logsWithin24h = logs.filter { log ->
            val tsMs = log.timestamp?.toDate()?.time ?: serverNowMillis
            tsMs in cutoff24h..(serverNowMillis + futureSkewAllowanceMs)
        }

        val rapidLogsWithin15m = logs.filter { log ->
            val cancelMs = log.timestamp?.toDate()?.time ?: serverNowMillis
            if (cancelMs < cutoff15m || cancelMs > serverNowMillis + futureSkewAllowanceMs) {
                return@filter false
            }
            val createdMs = log.orderCreatedAt?.toDate()?.time
            if (createdMs == null) {
                true
            } else {
                val placeToCancelMs = (cancelMs - createdMs).coerceAtLeast(0L)
                createdMs >= cutoff15m - WINDOW_15M_MS && placeToCancelMs <= WINDOW_15M_MS
            }
        }

        val count24h = logsWithin24h.size
        val rapid15mCount = rapidLogsWithin15m.size
        val triggeredBy24h = count24h >= MAX_CANCELS_24H
        val triggeredBy15m = rapid15mCount >= MAX_RAPID_PLACE_AND_CANCEL_15M
        val abuseTriggered = triggeredBy24h || triggeredBy15m

        val proposedBlockUntil = if (abuseTriggered) {
            maxOf(existingBlockedUntilMillis ?: 0L, serverNowMillis + BLOCK_DURATION_24H_MS)
        } else {
            existingBlockedUntilMillis?.takeIf { it > serverNowMillis }
        }

        val newCodDisabled = existingCodDisabled || abuseTriggered
        val newIsFlagged = existingIsFlagged || abuseTriggered

        val summary = when {
            triggeredBy24h && triggeredBy15m ->
                "Flagged: $count24h cancellations in 24h & $rapid15mCount rapid place-and-cancel orders in 15 min. Ordering paused 24h & COD disabled."
            triggeredBy24h ->
                "Flagged: $count24h cancellations in 24h (limit $MAX_CANCELS_24H). Ordering paused 24h & COD disabled."
            triggeredBy15m ->
                "Flagged: $rapid15mCount orders placed & cancelled within 15 min. Ordering paused 24h & COD disabled."
            else ->
                "Cancellation recorded ($count24h/$MAX_CANCELS_24H in 24h)."
        }

        return CancellationAbuseDecision(
            cancellationCount24h = count24h,
            rapidPlaceAndCancelCount15m = rapid15mCount,
            triggeredBy24hThreshold = triggeredBy24h,
            triggeredBy15mRapidThreshold = triggeredBy15m,
            abuseTriggered = abuseTriggered,
            newBlockedUntilMillis = proposedBlockUntil,
            newCodDisabled = newCodDisabled,
            newIsFlagged = newIsFlagged,
            triggerSummary = summary
        )
    }

    fun canPlaceOrder(
        account: Account,
        paymentMethod: String,
        globalCodEnabled: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): OrderPlacementGuardResult {
        if (account.blocked) {
            return OrderPlacementGuardResult(
                allowed = false,
                blockedByPermanentSuspension = true,
                message = "Your account is suspended by Admin and cannot place orders. Contact Support for assistance."
            )
        }

        val blockedUntilMs = account.blockedUntil?.toDate()?.time
        if (blockedUntilMs != null && blockedUntilMs > nowMillis) {
            val unlockStr = formatUnlockTime(blockedUntilMs)
            return OrderPlacementGuardResult(
                allowed = false,
                blockedByCooldown = true,
                unblockFormattedTime = unlockStr,
                message = "Ordering is temporarily paused until $unlockStr due to repeated cancellations. Please try again after the cooldown or contact Support."
            )
        }

        if (paymentMethod.trim().equals("COD", ignoreCase = true)) {
            if (account.codDisabled) {
                return OrderPlacementGuardResult(
                    allowed = false,
                    blockedByCodRestriction = true,
                    message = "Cash on Delivery is disabled for your account due to repeated cancellations. Please pay online (UPI / Card / NetBanking)."
                )
            }
            if (!globalCodEnabled) {
                return OrderPlacementGuardResult(
                    allowed = false,
                    blockedByCodRestriction = true,
                    message = "Cash on Delivery (COD) is currently disabled by Admin. Please choose UPI or Online payment."
                )
            }
        }

        return OrderPlacementGuardResult(allowed = true)
    }
}
