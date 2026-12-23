package com.example.util

import com.example.model.Order
import com.example.model.PartnerPresence
import kotlin.math.round

/**
 * Pure, deterministic matching & lifecycle helpers for the Delivery Partner flow.
 * Handles missing/uninitialized GPS coordinates gracefully by falling back to 6-digit PIN code
 * matching so Delivery Partners always see valid nearby pickups and auto-dispatch never silently
 * drops same-PIN riders before their first GPS fix.
 */
object PartnerPickupMatcher {

    val AVAILABLE_PICKUP_STATUSES: Set<String> = setOf(
        "PLACED",
        "ACCEPTED",
        "PREPARING",
        "READY_FOR_PICKUP"
    )

    val PRE_SHOP_ARRIVAL_STATUSES: Set<String> = setOf(
        "DRIVER_ASSIGNED",
        "PLACED",
        "ACCEPTED",
        "PREPARING",
        "READY_FOR_PICKUP"
    )

    val TERMINAL_ORDER_STATUSES: Set<String> = setOf(
        "DELIVERED",
        "CANCELLED",
        "REFUNDED"
    )

    val ACTIVE_GPS_SYNC_STATUSES: Set<String> = setOf(
        "PLACED",
        "ACCEPTED",
        "PREPARING",
        "READY_FOR_PICKUP",
        "DRIVER_ASSIGNED",
        "REACHED_SHOP",
        "PICKED_UP",
        "OUT_FOR_DELIVERY"
    )

    fun hasValidCoordinates(lat: Double, lng: Double): Boolean {
        if (lat.isNaN() || lng.isNaN() || lat.isInfinite() || lng.isInfinite()) return false
        if (lat == 0.0 && lng == 0.0) return false
        return lat in -90.0..90.0 && lng in -180.0..180.0
    }

    fun pickupDistanceKm(
        partnerLat: Double,
        partnerLng: Double,
        vendorLat: Double,
        vendorLng: Double
    ): Double? {
        if (!hasValidCoordinates(partnerLat, partnerLng) || !hasValidCoordinates(vendorLat, vendorLng)) {
            return null
        }
        val raw = GeoUtils.haversineKm(partnerLat, partnerLng, vendorLat, vendorLng)
        return round(raw * 10.0) / 10.0
    }

    fun formatPickupDistanceLabel(
        partnerLat: Double,
        partnerLng: Double,
        vendorLat: Double,
        vendorLng: Double,
        orderPinCode: String,
        partnerPinCode: String,
        preferredZonePin: String? = null
    ): String {
        val dist = pickupDistanceKm(partnerLat, partnerLng, vendorLat, vendorLng)
        if (dist != null) return "$dist km away"
        val cleanOrderPin = orderPinCode.trim()
        val samePin = cleanOrderPin.isNotBlank() && (
            cleanOrderPin == partnerPinCode.trim() ||
                cleanOrderPin == preferredZonePin?.trim().orEmpty()
            )
        return if (samePin) "Same PIN ($cleanOrderPin)" else "PIN ${cleanOrderPin.ifBlank { "Nearby" }}"
    }

    fun isActivePartnerDelivery(order: Order): Boolean {
        val status = order.status.trim().uppercase()
        return status.isNotBlank() && status !in TERMINAL_ORDER_STATUSES
    }

    fun isPreShopArrivalStatus(status: String): Boolean {
        return status.trim().uppercase() in PRE_SHOP_ARRIVAL_STATUSES
    }

    fun isOrderEligibleForPartnerPickup(
        order: Order,
        partnerAuthUid: String,
        partnerLat: Double,
        partnerLng: Double,
        partnerPinCode: String,
        preferredZonePin: String?,
        dispatchRadiusKm: Double,
        sessionDeclinedIds: Set<String>
    ): Boolean {
        if (order.partnerAuthUid.isNotBlank()) return false
        val status = order.status.trim().uppercase()
        if (status !in AVAILABLE_PICKUP_STATUSES) return false

        val cleanUid = partnerAuthUid.trim()
        val notDeclined = order.id !in sessionDeclinedIds &&
            (cleanUid.isBlank() || cleanUid !in order.declinedPartnerUids)
        if (!notDeclined) return false

        if (cleanUid.isNotBlank() && order.offeredPartnerAuthUid == cleanUid) return true

        val cleanOrderPin = order.pinCode.trim()
        val cleanPartnerPin = partnerPinCode.trim()
        val cleanPrefPin = preferredZonePin?.trim().orEmpty()
        val matchesPin = cleanOrderPin.isNotBlank() && (
            (cleanPartnerPin.isNotBlank() && cleanOrderPin == cleanPartnerPin) ||
                (cleanPrefPin.isNotBlank() && cleanOrderPin == cleanPrefPin)
            )
        if (matchesPin) return true

        val dist = pickupDistanceKm(partnerLat, partnerLng, order.vendorLat, order.vendorLng)
        if (dist != null) {
            return dispatchRadiusKm <= 0.0 || dist <= dispatchRadiusKm
        }

        // If neither GPS nor a 6-digit rider PIN is set yet, allow open pickups so the queue isn't empty.
        return cleanPartnerPin.isBlank() && cleanPrefPin.isBlank()
    }

    fun isPartnerCandidateForDispatch(
        presence: PartnerPresence,
        order: Order,
        excludedUids: Set<String>,
        dispatchRadiusKm: Double,
        codLimitAmount: Double
    ): Boolean {
        if (!presence.online || !presence.approved || presence.blocked) return false
        if (presence.authUid.isBlank() || presence.authUid in excludedUids) return false
        if (order.paymentMethod == "COD" && codLimitAmount > 0.0 && presence.codFloatBalance >= codLimitAmount) {
            return false
        }

        val cleanOrderPin = order.pinCode.trim()
        val matchesPin = cleanOrderPin.isNotBlank() && (
            presence.pinCode.trim() == cleanOrderPin ||
                presence.preferredZonePin.trim() == cleanOrderPin
            )
        val dist = pickupDistanceKm(presence.latitude, presence.longitude, order.vendorLat, order.vendorLng)
        return when {
            dist != null -> dispatchRadiusKm <= 0.0 || dist <= dispatchRadiusKm || matchesPin
            else -> matchesPin
        }
    }

    fun dispatchSortDistanceKm(presence: PartnerPresence, order: Order): Double {
        return pickupDistanceKm(presence.latitude, presence.longitude, order.vendorLat, order.vendorLng)
            ?: if (order.pinCode.trim().isNotBlank() &&
                (presence.pinCode.trim() == order.pinCode.trim() ||
                    presence.preferredZonePin.trim() == order.pinCode.trim())
            ) 0.5 else Double.MAX_VALUE
    }
}
