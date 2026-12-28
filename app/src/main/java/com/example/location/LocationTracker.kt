package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedLocation(
    val latitude: Double,
    val longitude: Double,
    val pinCode: String,
    val locality: String,
    val fullAddress: String
)

data class AddressSuggestion(
    val title: String,
    val subtitle: String,
    val fullAddress: String,
    val pinCode: String,
    val locality: String,
    val latitude: Double,
    val longitude: Double,
    val placeId: String? = null
)

data class ParsedPlaceDetails(
    val latitude: Double,
    val longitude: Double,
    val pinCode: String,
    val locality: String,
    val fullAddress: String,
    val district: String = "",
    val state: String = ""
)

/**
 * Pure, unit-testable Indian address & 6-digit PIN parser for Google Places,
 * Google Geocoding API, OpenStreetMap Nominatim, and India Post responses.
 */
object LocationAddressParser {
    // Matches standalone 6-digit Indian PIN codes (first digit 1..8, never part of a 10-digit phone number)
    private val INDIAN_PIN_REGEX = Regex("""(?<!\d)([1-8][0-9]{5})(?!\d)""")
    private val PLUS_CODE_PREFIX_REGEX = Regex("""^[23456789CFGHJMPQRVWX]{4,8}\+[23456789CFGHJMPQRVWX]{2,4},?\s*""")

    fun isValidIndianPin(pin: String?): Boolean {
        val clean = pin?.trim().orEmpty()
        return clean.length == 6 && clean.all(Char::isDigit) && clean[0] in '1'..'8'
    }

    /**
     * Extracts a 6-digit Indian PIN code from free-form address text.
     * Prefers the LAST match in the string because Indian addresses place PIN codes at the end
     * (after city/state), whereas numbers at the start are often plot/house/survey numbers.
     */
    fun extractIndianPinCode(text: String?): String {
        if (text.isNullOrBlank()) return ""
        val matches = INDIAN_PIN_REGEX.findAll(text).map { it.groupValues[1] }.toList()
        return matches.lastOrNull().orEmpty()
    }

    fun isPlusCodeOnly(text: String?): Boolean {
        val t = text?.trim().orEmpty()
        if (t.isBlank()) return true
        return PLUS_CODE_PREFIX_REGEX.containsMatchIn(t) && t.count { it == ',' } <= 1
    }

    fun buildFullAddress(
        placeName: String?,
        formattedAddress: String?,
        verifiedPin: String = ""
    ): String {
        val cleanName = placeName?.trim().orEmpty()
        val cleanFormatted = formattedAddress?.trim().orEmpty()
        var combined = when {
            cleanFormatted.isBlank() -> cleanName
            cleanName.isBlank() -> cleanFormatted
            cleanFormatted.contains(cleanName, ignoreCase = true) -> cleanFormatted
            isValidIndianPin(cleanName) -> cleanFormatted
            else -> "$cleanName, $cleanFormatted"
        }
        val cleanPin = verifiedPin.trim()
        if (isValidIndianPin(cleanPin) && combined.isNotBlank() && !combined.contains(cleanPin)) {
            combined = "$combined - $cleanPin"
        }
        return combined.trim()
    }

    private fun extractComponentTypes(comp: JSONObject): Set<String> {
        val arr = comp.optJSONArray("types") ?: return emptySet()
        val set = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val t = arr.optString(i)
            if (t.isNotBlank()) set.add(t)
        }
        return set
    }

    fun parseAddressComponents(
        comps: JSONArray?,
        formattedAddress: String,
        placeName: String = "",
        fallbackLocality: String = ""
    ): Triple<String, String, Pair<String, String>> {
        var pin = ""
        var sublocality2 = ""
        var sublocality1 = ""
        var sublocality = ""
        var neighborhood = ""
        var locality = ""
        var district = ""
        var state = ""

        if (comps != null) {
            for (i in 0 until comps.length()) {
                val c = comps.optJSONObject(i) ?: continue
                val types = extractComponentTypes(c)
                val longName = c.optString("long_name").trim()
                if (longName.isBlank()) continue
                when {
                    "postal_code" in types -> {
                        val candidate = extractIndianPinCode(longName)
                        if (isValidIndianPin(candidate)) pin = candidate
                    }
                    "sublocality_level_2" in types && sublocality2.isBlank() -> sublocality2 = longName
                    "sublocality_level_1" in types && sublocality1.isBlank() -> sublocality1 = longName
                    "sublocality" in types && sublocality.isBlank() -> sublocality = longName
                    "neighborhood" in types && neighborhood.isBlank() -> neighborhood = longName
                    "locality" in types && locality.isBlank() -> locality = longName
                    "administrative_area_level_3" in types && district.isBlank() -> district = longName
                    "administrative_area_level_2" in types && district.isBlank() -> district = longName
                    "administrative_area_level_1" in types && state.isBlank() -> state = longName
                }
            }
        }

        if (!isValidIndianPin(pin)) {
            pin = extractIndianPinCode(formattedAddress)
        }

        val areaPart = listOf(sublocality1, sublocality, sublocality2, neighborhood)
            .firstOrNull { it.isNotBlank() }
            .orEmpty()
        val cityPart = locality.ifBlank { district }
        val builtLocality = listOf(areaPart, cityPart)
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .joinToString(", ")
            .ifBlank {
                listOf(placeName, district, state)
                    .filter { it.isNotBlank() && !isValidIndianPin(it) }
                    .distinctBy { it.lowercase(Locale.ROOT) }
                    .take(2)
                    .joinToString(", ")
            }
            .ifBlank { fallbackLocality }

        return Triple(pin, builtLocality, district to state)
    }

    fun parseGooglePlaceDetailsJson(
        jsonText: String,
        fallbackFullAddress: String,
        fallbackLocality: String
    ): ParsedPlaceDetails? {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        if (root.optString("status") != "OK") return null
        val res = root.optJSONObject("result") ?: return null
        val locObj = res.optJSONObject("geometry")?.optJSONObject("location") ?: return null
        val lat = locObj.optDouble("lat", Double.NaN)
        val lng = locObj.optDouble("lng", Double.NaN)
        if (lat.isNaN() || lng.isNaN()) return null

        val name = res.optString("name").trim()
        val formatted = res.optString("formatted_address").trim()
        val bestRawFormatted = when {
            formatted.isNotBlank() && fallbackFullAddress.length > formatted.length + 12 &&
                formatted.count { it == ',' } <= 2 -> fallbackFullAddress
            formatted.isNotBlank() -> formatted
            else -> fallbackFullAddress
        }
        val (pin, parsedLocality, region) = parseAddressComponents(
            comps = res.optJSONArray("address_components"),
            formattedAddress = bestRawFormatted,
            placeName = name,
            fallbackLocality = fallbackLocality
        )
        val fullAddress = buildFullAddress(
            placeName = name,
            formattedAddress = bestRawFormatted,
            verifiedPin = pin
        )
        return ParsedPlaceDetails(
            latitude = lat,
            longitude = lng,
            pinCode = pin,
            locality = parsedLocality,
            fullAddress = fullAddress,
            district = region.first,
            state = region.second
        )
    }

    fun parseGoogleReverseGeocodeJson(jsonText: String): ParsedPlaceDetails? {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        if (root.optString("status") != "OK") return null
        val results = root.optJSONArray("results") ?: return null
        if (results.length() == 0) return null

        var bestPin = ""
        var bestAddress = ""
        var bestLocality = ""
        var bestDistrict = ""
        var bestState = ""
        var bestLat = Double.NaN
        var bestLng = Double.NaN

        for (i in 0 until results.length()) {
            val item = results.optJSONObject(i) ?: continue
            val formatted = item.optString("formatted_address").trim()
            val locObj = item.optJSONObject("geometry")?.optJSONObject("location")
            if (bestLat.isNaN() && locObj != null) {
                bestLat = locObj.optDouble("lat", Double.NaN)
                bestLng = locObj.optDouble("lng", Double.NaN)
            }
            val (pin, locality, region) = parseAddressComponents(
                comps = item.optJSONArray("address_components"),
                formattedAddress = formatted
            )
            if (!isValidIndianPin(bestPin) && isValidIndianPin(pin)) {
                bestPin = pin
            }
            if (bestAddress.isBlank() || (isPlusCodeOnly(bestAddress) && formatted.isNotBlank() && !isPlusCodeOnly(formatted))) {
                if (formatted.isNotBlank()) bestAddress = formatted
            }
            if (bestLocality.isBlank() && locality.isNotBlank()) bestLocality = locality
            if (bestDistrict.isBlank() && region.first.isNotBlank()) bestDistrict = region.first
            if (bestState.isBlank() && region.second.isNotBlank()) bestState = region.second
        }

        if (bestLat.isNaN() || bestLng.isNaN()) return null
        return ParsedPlaceDetails(
            latitude = bestLat,
            longitude = bestLng,
            pinCode = bestPin,
            locality = bestLocality,
            fullAddress = buildFullAddress(null, bestAddress, bestPin),
            district = bestDistrict,
            state = bestState
        )
    }

    fun parseNominatimSearchJson(jsonText: String): List<AddressSuggestion> {
        val arr = runCatching { JSONArray(jsonText) }.getOrNull() ?: return emptyList()
        val out = mutableListOf<AddressSuggestion>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val lat = item.optString("lat").toDoubleOrNull() ?: continue
            val lng = item.optString("lon").toDoubleOrNull() ?: continue
            val displayName = item.optString("display_name").trim()
            val name = item.optString("name").trim()
            val addr = item.optJSONObject("address")
            val rawPostcode = addr?.optString("postcode").orEmpty()
            val pin = extractIndianPinCode(rawPostcode).ifBlank { extractIndianPinCode(displayName) }

            val subArea = listOf(
                addr?.optString("neighbourhood").orEmpty(),
                addr?.optString("suburb").orEmpty(),
                addr?.optString("residential").orEmpty(),
                addr?.optString("village").orEmpty(),
                addr?.optString("hamlet").orEmpty()
            ).firstOrNull { it.isNotBlank() }.orEmpty()

            val city = listOf(
                addr?.optString("city").orEmpty(),
                addr?.optString("town").orEmpty(),
                addr?.optString("municipality").orEmpty(),
                addr?.optString("city_district").orEmpty(),
                addr?.optString("state_district").orEmpty(),
                addr?.optString("county").orEmpty()
            ).firstOrNull { it.isNotBlank() }.orEmpty()

            val state = addr?.optString("state").orEmpty()
            val locality = listOf(subArea, city)
                .filter { it.isNotBlank() }
                .distinctBy { it.lowercase(Locale.ROOT) }
                .joinToString(", ")
                .ifBlank { listOf(name, state).filter { it.isNotBlank() }.joinToString(", ") }

            val fullAddr = buildFullAddress(
                placeName = name.takeIf { it.isNotBlank() && !displayName.contains(it, ignoreCase = true) },
                formattedAddress = displayName,
                verifiedPin = pin
            )
            if (fullAddr.isBlank()) continue

            val title = name.ifBlank { subArea.ifBlank { city.ifBlank { fullAddr.substringBefore(",") } } }
            out += AddressSuggestion(
                title = title,
                subtitle = fullAddr,
                fullAddress = fullAddr,
                pinCode = pin,
                locality = locality.ifBlank { title },
                latitude = lat,
                longitude = lng
            )
        }
        return out
    }

    fun parseNominatimReverseJson(jsonText: String, lat: Double, lng: Double): ParsedPlaceDetails? {
        val item = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        if (item.has("error")) return null
        val displayName = item.optString("display_name").trim()
        val name = item.optString("name").trim()
        val addr = item.optJSONObject("address")
        val pin = extractIndianPinCode(addr?.optString("postcode")).ifBlank { extractIndianPinCode(displayName) }

        val subArea = listOf(
            addr?.optString("neighbourhood").orEmpty(),
            addr?.optString("suburb").orEmpty(),
            addr?.optString("residential").orEmpty(),
            addr?.optString("village").orEmpty(),
            addr?.optString("hamlet").orEmpty()
        ).firstOrNull { it.isNotBlank() }.orEmpty()

        val city = listOf(
            addr?.optString("city").orEmpty(),
            addr?.optString("town").orEmpty(),
            addr?.optString("city_district").orEmpty(),
            addr?.optString("state_district").orEmpty(),
            addr?.optString("county").orEmpty()
        ).firstOrNull { it.isNotBlank() }.orEmpty()

        val district = addr?.optString("state_district").orEmpty().ifBlank { addr?.optString("county").orEmpty() }
        val state = addr?.optString("state").orEmpty()
        val locality = listOf(subArea, city)
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .joinToString(", ")
            .ifBlank { listOf(district, state).filter { it.isNotBlank() }.joinToString(", ") }

        val fullAddr = buildFullAddress(
            placeName = name.takeIf { it.isNotBlank() && !displayName.contains(it, ignoreCase = true) },
            formattedAddress = displayName,
            verifiedPin = pin
        )
        return ParsedPlaceDetails(
            latitude = lat,
            longitude = lng,
            pinCode = pin,
            locality = locality,
            fullAddress = fullAddr,
            district = district,
            state = state
        )
    }

    fun parseIndiaPostSearchJson(
        jsonText: String,
        preferredDistrict: String? = null,
        preferredState: String? = null
    ): String {
        val root = runCatching { JSONArray(jsonText) }.getOrNull() ?: return ""
        if (root.length() == 0) return ""
        val first = root.optJSONObject(0) ?: return ""
        if (first.optString("Status") != "Success") return ""
        val offices = first.optJSONArray("PostOffice") ?: return ""
        if (offices.length() == 0) return ""

        val distClean = preferredDistrict?.trim().orEmpty()
        val stateClean = preferredState?.trim().orEmpty()
        var stateFallbackPin = ""
        var firstValidPin = ""

        for (i in 0 until offices.length()) {
            val po = offices.optJSONObject(i) ?: continue
            val pin = extractIndianPinCode(po.optString("Pincode"))
            if (!isValidIndianPin(pin)) continue
            if (firstValidPin.isBlank()) firstValidPin = pin

            val poDist = po.optString("District").trim()
            val poState = po.optString("State").trim()
            val distMatch = distClean.isNotBlank() && (
                poDist.equals(distClean, ignoreCase = true) ||
                    poDist.contains(distClean, ignoreCase = true) ||
                    distClean.contains(poDist, ignoreCase = true)
                )
            val stateMatch = stateClean.isNotBlank() && (
                poState.equals(stateClean, ignoreCase = true) ||
                    poState.contains(stateClean, ignoreCase = true) ||
                    stateClean.contains(poState, ignoreCase = true)
                )

            if (distMatch && (stateClean.isBlank() || stateMatch)) {
                return pin
            }
            if (stateMatch && stateFallbackPin.isBlank()) {
                stateFallbackPin = pin
            }
        }
        return stateFallbackPin.ifBlank {
            // Only use an unconstrained fallback if no region filter was provided
            if (distClean.isBlank() && stateClean.isBlank()) firstValidPin else ""
        }
    }
}

class LocationTracker(private val context: Context) {

    private val fusedClient: FusedLocationProviderClient =
        LocationServices.getFusedLocationProviderClient(context.applicationContext)

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isDeviceLocationEnabled(): Boolean {
        val lm = context.applicationContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            lm.isLocationEnabled
        } else {
            @Suppress("DEPRECATION")
            lm.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }
    }

    fun buildLocationSettingsIntent(): Intent =
        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentCoordinates(): Result<Pair<Double, Double>> = runCatching {
        if (!hasLocationPermission()) {
            throw SecurityException("Location permission not granted")
        }
        val current = suspendCancellableCoroutine<android.location.Location?> { cont ->
            val cts = CancellationTokenSource()
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
            cont.invokeOnCancellation { cts.cancel() }
        }
        if (current != null) {
            return@runCatching current.latitude to current.longitude
        }
        val last = suspendCancellableCoroutine<android.location.Location?> { cont ->
            fusedClient.lastLocation
                .addOnSuccessListener { loc -> cont.resume(loc) }
                .addOnFailureListener { cont.resume(null) }
        } ?: throw IllegalStateException("Unable to detect GPS coordinates. Enable device GPS or enter PIN code manually.")
        last.latitude to last.longitude
    }

    suspend fun detectCurrentLocation(): Result<DetectedLocation> = runCatching {
        val (lat, lng) = getCurrentCoordinates().getOrThrow()
        reverseGeocode(lat, lng)
    }

    @SuppressLint("MissingPermission")
    fun observeLiveLocationUpdates(intervalMs: Long = 8000L): Flow<DetectedLocation> = callbackFlow {
        if (!hasLocationPermission()) {
            close(SecurityException("Location permission not granted"))
            return@callbackFlow
        }
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
            .setMinUpdateIntervalMillis(intervalMs / 2)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                launch {
                    try {
                        val detected = reverseGeocode(loc.latitude, loc.longitude)
                        trySend(detected)
                    } catch (_: Exception) {
                    }
                }
            }
        }
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        awaitClose { fusedClient.removeLocationUpdates(callback) }
    }

    suspend fun lookupLocationFromPin(pinCode: String): Result<DetectedLocation> = withContext(Dispatchers.IO) {
        runCatching {
            val cleanPin = pinCode.trim()
            require(LocationAddressParser.isValidIndianPin(cleanPin)) {
                "Invalid 6-digit Indian PIN code"
            }

            // 1. India Post public PIN directory for accurate Indian area, district & state
            var postalLocality: String? = null
            var postalFull: String? = null
            var postalDistrict = ""
            var postalState = ""
            try {
                val jsonText = httpGet("https://api.postalpincode.in/pincode/$cleanPin")
                val root = JSONArray(jsonText)
                if (root.length() > 0) {
                    val obj = root.getJSONObject(0)
                    if (obj.optString("Status") == "Success") {
                        val offices = obj.optJSONArray("PostOffice")
                        if (offices != null && offices.length() > 0) {
                            val po = offices.getJSONObject(0)
                            val name = po.optString("Name").trim()
                            val block = po.optString("Block").trim().takeUnless { it.equals("NA", ignoreCase = true) }.orEmpty()
                            postalDistrict = po.optString("District").trim()
                            postalState = po.optString("State").trim()
                            postalLocality = listOf(name, postalDistrict)
                                .filter { it.isNotBlank() }
                                .distinctBy { it.lowercase(Locale.ROOT) }
                                .joinToString(", ")
                            postalFull = listOf(name, block, postalDistrict, postalState, cleanPin)
                                .filter { it.isNotBlank() }
                                .distinctBy { it.lowercase(Locale.ROOT) }
                                .joinToString(", ")
                        }
                    }
                }
            } catch (_: Exception) {
            }

            // 2. Android Google Geocoder for exact coordinates
            val geocodeQuery = listOf(postalLocality.orEmpty(), postalState, cleanPin, "India")
                .filter { it.isNotBlank() }
                .joinToString(", ")
            val geocoded = geocodeName(geocodeQuery, 3).firstOrNull {
                LocationAddressParser.extractIndianPinCode(it.postalCode).let { p -> p.isBlank() || p == cleanPin }
            } ?: geocodeName("$cleanPin, India", 1).firstOrNull()

            var lat = geocoded?.latitude ?: Double.NaN
            var lng = geocoded?.longitude ?: Double.NaN
            if (lat.isNaN() || lng.isNaN()) {
                val nomCoords = searchNominatim("$cleanPin, India").firstOrNull()
                if (nomCoords != null) {
                    lat = nomCoords.latitude
                    lng = nomCoords.longitude
                }
            }
            if (lat.isNaN() || lng.isNaN()) {
                val fallback = inferFallbackCoordsFromPin(cleanPin)
                lat = fallback.first
                lng = fallback.second
            }

            val geoLocality = listOfNotNull(
                geocoded?.subLocality,
                geocoded?.locality,
                geocoded?.adminArea
            ).filter { it.isNotBlank() }.distinct().joinToString(", ")

            val finalLocality = postalLocality?.takeIf { it.isNotBlank() }
                ?: geoLocality.takeIf { it.isNotBlank() }
                ?: inferFallbackLocalityFromPin(cleanPin)
            val finalAddress = postalFull?.takeIf { it.isNotBlank() }
                ?: geocoded?.getAddressLine(0)?.takeIf { it.isNotBlank() }?.let {
                    LocationAddressParser.buildFullAddress(null, it, cleanPin)
                }
                ?: "$finalLocality, India - $cleanPin"

            DetectedLocation(
                latitude = lat,
                longitude = lng,
                pinCode = cleanPin,
                locality = finalLocality,
                fullAddress = finalAddress
            )
        }
    }

    suspend fun searchAddressSuggestions(
        query: String,
        googleMapsApiKey: String
    ): List<AddressSuggestion> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 3) return@withContext emptyList()

        val results = mutableListOf<AddressSuggestion>()

        // 1. Google Places Autocomplete when Admin configured a Google Maps API Key
        if (googleMapsApiKey.isNotBlank()) {
            try {
                val encoded = Uri.encode(clean)
                val url =
                    "https://maps.googleapis.com/maps/api/place/autocomplete/json?input=$encoded&components=country:in&language=en&key=${Uri.encode(googleMapsApiKey)}"
                val json = JSONObject(httpGet(url))
                if (json.optString("status") == "OK") {
                    val preds = json.optJSONArray("predictions")
                    if (preds != null) {
                        for (i in 0 until minOf(preds.length(), 6)) {
                            val p = preds.getJSONObject(i)
                            val formatting = p.optJSONObject("structured_formatting")
                            val mainText = formatting?.optString("main_text").orEmpty()
                                .ifBlank { p.optString("description") }
                            val secondary = formatting?.optString("secondary_text").orEmpty()
                            val desc = p.optString("description").trim()
                            results += AddressSuggestion(
                                title = mainText,
                                subtitle = secondary.ifBlank { desc },
                                fullAddress = desc.ifBlank { listOf(mainText, secondary).filter { it.isNotBlank() }.joinToString(", ") },
                                pinCode = LocationAddressParser.extractIndianPinCode(desc),
                                locality = mainText,
                                latitude = 0.0,
                                longitude = 0.0,
                                placeId = p.optString("place_id")
                            )
                        }
                    }
                }
            } catch (_: Exception) {
            }
        }

        // 2. OpenStreetMap Nominatim + Android Geocoder fallback when Google Places key is absent or empty
        if (results.isEmpty()) {
            val nominatimResults = searchNominatim(clean)
            results += nominatimResults

            val addresses = geocodeName(
                if (clean.contains("india", ignoreCase = true)) clean else "$clean, India",
                5
            )
            addresses.forEach { addr ->
                val full = buildAddressFromAndroidAddress(addr)
                val rawPin = LocationAddressParser.extractIndianPinCode(addr.postalCode)
                    .ifBlank { LocationAddressParser.extractIndianPinCode(full) }
                val loc = listOfNotNull(addr.subLocality, addr.locality, addr.subAdminArea, addr.adminArea)
                    .filter { it.isNotBlank() && !LocationAddressParser.isValidIndianPin(it) }
                    .distinctBy { it.lowercase(Locale.ROOT) }
                    .take(2)
                    .joinToString(", ")
                    .ifBlank { full.substringBefore(",") }
                val title = addr.featureName?.takeIf {
                    it.isNotBlank() && !LocationAddressParser.isValidIndianPin(it) && !LocationAddressParser.isPlusCodeOnly(it)
                } ?: loc.ifBlank { full }

                if (full.isNotBlank()) {
                    results += AddressSuggestion(
                        title = title,
                        subtitle = full,
                        fullAddress = LocationAddressParser.buildFullAddress(null, full, rawPin),
                        pinCode = rawPin,
                        locality = loc.ifBlank { title },
                        latitude = addr.latitude,
                        longitude = addr.longitude
                    )
                }
            }
        }

        // Prefer results with verified 6-digit PIN and richer full address; deduplicate cleanly
        results
            .distinctBy { it.fullAddress.lowercase(Locale.ROOT).replace(Regex("""\s+"""), " ").trim() }
            .take(6)
    }

    suspend fun resolveSuggestion(
        suggestion: AddressSuggestion,
        googleMapsApiKey: String
    ): DetectedLocation = withContext(Dispatchers.IO) {
        var lat = suggestion.latitude
        var lng = suggestion.longitude
        var pin = LocationAddressParser.extractIndianPinCode(suggestion.pinCode)
            .ifBlank { LocationAddressParser.extractIndianPinCode(suggestion.fullAddress) }
        var fullAddress = suggestion.fullAddress.trim()
        var locality = suggestion.locality.trim()
        var district = ""
        var state = ""

        // Stage 1: Google Place Details (includes `name` + `formatted_address` + `address_components`)
        if (!suggestion.placeId.isNullOrBlank() && googleMapsApiKey.isNotBlank()) {
            try {
                val url =
                    "https://maps.googleapis.com/maps/api/place/details/json?place_id=${Uri.encode(suggestion.placeId)}&fields=name,formatted_address,geometry,address_components&language=en&key=${Uri.encode(googleMapsApiKey)}"
                val parsed = LocationAddressParser.parseGooglePlaceDetailsJson(
                    jsonText = httpGet(url),
                    fallbackFullAddress = suggestion.fullAddress,
                    fallbackLocality = suggestion.locality
                )
                if (parsed != null) {
                    lat = parsed.latitude
                    lng = parsed.longitude
                    if (LocationAddressParser.isValidIndianPin(parsed.pinCode)) pin = parsed.pinCode
                    if (parsed.fullAddress.isNotBlank()) fullAddress = parsed.fullAddress
                    if (parsed.locality.isNotBlank()) locality = parsed.locality
                    district = parsed.district
                    state = parsed.state
                }
            } catch (_: Exception) {
            }
        }

        // Stage 2: If coordinates are still missing (0.0, 0.0), geocode the full suggestion text
        if (lat == 0.0 && lng == 0.0) {
            val geocodeQuery = if (fullAddress.contains("india", ignoreCase = true)) fullAddress else "$fullAddress, India"
            val candidates = geocodeName(geocodeQuery, 5)
            val best = candidates.firstOrNull { LocationAddressParser.isValidIndianPin(it.postalCode) }
                ?: candidates.firstOrNull()
            if (best != null) {
                lat = best.latitude
                lng = best.longitude
                if (!LocationAddressParser.isValidIndianPin(pin)) {
                    pin = LocationAddressParser.extractIndianPinCode(best.postalCode)
                        .ifBlank { LocationAddressParser.extractIndianPinCode(best.getAddressLine(0)) }
                }
                val geoFull = buildAddressFromAndroidAddress(best)
                if (geoFull.length > fullAddress.length) fullAddress = geoFull
                if (district.isBlank()) district = best.subAdminArea.orEmpty().ifBlank { best.locality.orEmpty() }
                if (state.isBlank()) state = best.adminArea.orEmpty()
            }
            if (lat == 0.0 && lng == 0.0) {
                val nom = searchNominatim(fullAddress).firstOrNull()
                if (nom != null) {
                    lat = nom.latitude
                    lng = nom.longitude
                    if (!LocationAddressParser.isValidIndianPin(pin) && LocationAddressParser.isValidIndianPin(nom.pinCode)) {
                        pin = nom.pinCode
                    }
                    if (nom.fullAddress.length > fullAddress.length) fullAddress = nom.fullAddress
                }
            }
        }

        // Stage 3: Authoritative Reverse Geocode when PIN is missing (NEVER fabricate "400001"!)
        val hasCoords = !(lat == 0.0 && lng == 0.0)
        if (hasCoords && !LocationAddressParser.isValidIndianPin(pin)) {
            // 3a. Google Geocoding API reverse-geocode scanning ALL returned results
            if (googleMapsApiKey.isNotBlank()) {
                try {
                    val revUrl =
                        "https://maps.googleapis.com/maps/api/geocode/json?latlng=$lat,$lng&language=en&key=${Uri.encode(googleMapsApiKey)}"
                    val rev = LocationAddressParser.parseGoogleReverseGeocodeJson(httpGet(revUrl))
                    if (rev != null) {
                        if (LocationAddressParser.isValidIndianPin(rev.pinCode)) pin = rev.pinCode
                        if (rev.locality.isNotBlank() && locality.isBlank()) locality = rev.locality
                        if (rev.district.isNotBlank() && district.isBlank()) district = rev.district
                        if (rev.state.isNotBlank() && state.isBlank()) state = rev.state
                        if (rev.fullAddress.length > fullAddress.length && !LocationAddressParser.isPlusCodeOnly(rev.fullAddress)) {
                            fullAddress = rev.fullAddress
                        }
                    }
                } catch (_: Exception) {
                }
            }

            // 3b. Android Geocoder reverse-geocode scanning up to 5 results
            if (!LocationAddressParser.isValidIndianPin(pin)) {
                val revAddrs = reverseGeocodeRaw(lat, lng, 5)
                for (a in revAddrs) {
                    val cand = LocationAddressParser.extractIndianPinCode(a.postalCode)
                        .ifBlank { LocationAddressParser.extractIndianPinCode(a.getAddressLine(0)) }
                    if (LocationAddressParser.isValidIndianPin(cand)) {
                        pin = cand
                        if (district.isBlank()) district = a.subAdminArea.orEmpty().ifBlank { a.locality.orEmpty() }
                        if (state.isBlank()) state = a.adminArea.orEmpty()
                        break
                    }
                }
            }

            // 3c. OpenStreetMap Nominatim reverse-geocode (free, high Indian postal accuracy)
            if (!LocationAddressParser.isValidIndianPin(pin)) {
                val nomRev = reverseGeocodeNominatim(lat, lng)
                if (nomRev != null) {
                    if (LocationAddressParser.isValidIndianPin(nomRev.pinCode)) pin = nomRev.pinCode
                    if (nomRev.district.isNotBlank() && district.isBlank()) district = nomRev.district
                    if (nomRev.state.isNotBlank() && state.isBlank()) state = nomRev.state
                    if (nomRev.locality.isNotBlank() && locality.isBlank()) locality = nomRev.locality
                    if (fullAddress.count { it == ',' } < 2 && nomRev.fullAddress.length > fullAddress.length) {
                        fullAddress = nomRev.fullAddress
                    }
                }
            }
        }

        // Stage 4: India Post Office directory lookup by locality/area name if PIN is still missing
        if (!LocationAddressParser.isValidIndianPin(pin)) {
            val lookupTerms = listOf(
                suggestion.title,
                locality.substringBefore(",").trim(),
                district
            ).map { it.trim() }.filter { it.length >= 3 && !LocationAddressParser.isValidIndianPin(it) }.distinct()

            for (term in lookupTerms) {
                try {
                    val postJson = httpGet("https://api.postalpincode.in/postoffice/${Uri.encode(term)}")
                    val matchedPin = LocationAddressParser.parseIndiaPostSearchJson(
                        jsonText = postJson,
                        preferredDistrict = district,
                        preferredState = state
                    )
                    if (LocationAddressParser.isValidIndianPin(matchedPin)) {
                        pin = matchedPin
                        break
                    }
                } catch (_: Exception) {
                }
            }
        }

        // If we have a valid PIN and still no coordinates, resolve coordinates from PIN
        if (lat == 0.0 && lng == 0.0 && LocationAddressParser.isValidIndianPin(pin)) {
            val coords = inferFallbackCoordsFromPin(pin)
            lat = coords.first
            lng = coords.second
        }

        val finalFullAddress = LocationAddressParser.buildFullAddress(
            placeName = null,
            formattedAddress = fullAddress.ifBlank { suggestion.fullAddress },
            verifiedPin = pin
        )
        val finalLocality = locality
            .ifBlank { suggestion.title }
            .ifBlank { if (LocationAddressParser.isValidIndianPin(pin)) "PIN $pin" else "Selected Location" }

        DetectedLocation(
            latitude = lat,
            longitude = lng,
            pinCode = if (LocationAddressParser.isValidIndianPin(pin)) pin else "",
            locality = finalLocality,
            fullAddress = finalFullAddress
        )
    }

    suspend fun reverseGeocode(lat: Double, lng: Double): DetectedLocation = withContext(Dispatchers.IO) {
        val addresses = reverseGeocodeRaw(lat, lng, 5)
        var pinCode = ""
        var locality = ""
        var fullAddress = ""
        var district = ""
        var state = ""

        for (addr in addresses) {
            if (!LocationAddressParser.isValidIndianPin(pinCode)) {
                val cand = LocationAddressParser.extractIndianPinCode(addr.postalCode)
                    .ifBlank { LocationAddressParser.extractIndianPinCode(addr.getAddressLine(0)) }
                if (LocationAddressParser.isValidIndianPin(cand)) pinCode = cand
            }
            if (fullAddress.isBlank() || LocationAddressParser.isPlusCodeOnly(fullAddress)) {
                val candidateFull = buildAddressFromAndroidAddress(addr)
                if (candidateFull.isNotBlank() && !LocationAddressParser.isPlusCodeOnly(candidateFull)) {
                    fullAddress = candidateFull
                }
            }
            if (locality.isBlank()) {
                locality = listOfNotNull(addr.subLocality, addr.locality, addr.subAdminArea, addr.adminArea)
                    .filter { it.isNotBlank() && !LocationAddressParser.isValidIndianPin(it) }
                    .distinctBy { it.lowercase(Locale.ROOT) }
                    .take(2)
                    .joinToString(", ")
            }
            if (district.isBlank()) district = addr.subAdminArea.orEmpty().ifBlank { addr.locality.orEmpty() }
            if (state.isBlank()) state = addr.adminArea.orEmpty()
        }

        // Fallback to Nominatim reverse geocode when Android Geocoder misses PIN or full address
        if (!LocationAddressParser.isValidIndianPin(pinCode) || fullAddress.isBlank()) {
            val nom = reverseGeocodeNominatim(lat, lng)
            if (nom != null) {
                if (!LocationAddressParser.isValidIndianPin(pinCode) && LocationAddressParser.isValidIndianPin(nom.pinCode)) {
                    pinCode = nom.pinCode
                }
                if (fullAddress.isBlank() && nom.fullAddress.isNotBlank()) fullAddress = nom.fullAddress
                if (locality.isBlank() && nom.locality.isNotBlank()) locality = nom.locality
                if (district.isBlank() && nom.district.isNotBlank()) district = nom.district
                if (state.isBlank() && nom.state.isNotBlank()) state = nom.state
            }
        }

        // Last authoritative attempt via India Post if locality is known
        if (!LocationAddressParser.isValidIndianPin(pinCode) && locality.isNotBlank()) {
            val term = locality.substringBefore(",").trim()
            if (term.length >= 3) {
                runCatching {
                    val json = httpGet("https://api.postalpincode.in/postoffice/${Uri.encode(term)}")
                    val matched = LocationAddressParser.parseIndiaPostSearchJson(json, district, state)
                    if (LocationAddressParser.isValidIndianPin(matched)) pinCode = matched
                }
            }
        }

        val finalLocality = locality.ifBlank {
            if (LocationAddressParser.isValidIndianPin(pinCode)) "GPS Area ($pinCode)" else "Detected GPS Location"
        }
        val finalAddress = LocationAddressParser.buildFullAddress(
            placeName = null,
            formattedAddress = fullAddress.ifBlank { finalLocality },
            verifiedPin = pinCode
        )

        DetectedLocation(
            latitude = lat,
            longitude = lng,
            pinCode = if (LocationAddressParser.isValidIndianPin(pinCode)) pinCode else "",
            locality = finalLocality,
            fullAddress = finalAddress
        )
    }

    private fun buildAddressFromAndroidAddress(addr: Address): String {
        val lineCount = addr.maxAddressLineIndex + 1
        if (lineCount > 0) {
            val joinedLines = (0 until lineCount)
                .mapNotNull { idx -> addr.getAddressLine(idx)?.trim()?.takeIf { it.isNotBlank() } }
                .distinctBy { it.lowercase(Locale.ROOT) }
                .joinToString(", ")
            if (joinedLines.isNotBlank()) return joinedLines
        }
        return listOfNotNull(
            addr.premises,
            addr.subThoroughfare,
            addr.thoroughfare,
            addr.featureName,
            addr.subLocality,
            addr.locality,
            addr.subAdminArea,
            addr.adminArea,
            addr.postalCode,
            addr.countryName
        ).map { it.trim() }
            .filter { it.isNotBlank() }
            .distinctBy { it.lowercase(Locale.ROOT) }
            .joinToString(", ")
    }

    private fun searchNominatim(query: String): List<AddressSuggestion> {
        return try {
            val url =
                "https://nominatim.openstreetmap.org/search?q=${Uri.encode(query)}&format=jsonv2&addressdetails=1&countrycodes=in&limit=6"
            LocationAddressParser.parseNominatimSearchJson(httpGet(url))
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun reverseGeocodeNominatim(lat: Double, lng: Double): ParsedPlaceDetails? {
        return try {
            val url =
                "https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=$lat&lon=$lng&addressdetails=1&zoom=18"
            LocationAddressParser.parseNominatimReverseJson(httpGet(url), lat, lng)
        } catch (_: Exception) {
            null
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeRaw(lat: Double, lng: Double, maxResults: Int): List<Address> {
        if (!Geocoder.isPresent()) return emptyList()
        val geocoder = Geocoder(context.applicationContext, Locale.Builder().setLanguage("en").setRegion("IN").build())
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                kotlinx.coroutines.withTimeoutOrNull(4500L) {
                    suspendCancellableCoroutine { cont ->
                        try {
                            geocoder.getFromLocation(
                                lat,
                                lng,
                                maxResults,
                                object : Geocoder.GeocodeListener {
                                    override fun onGeocode(addresses: MutableList<Address>) {
                                        if (cont.isActive) cont.resume(addresses)
                                    }

                                    override fun onError(errorMessage: String?) {
                                        if (cont.isActive) cont.resume(emptyList())
                                    }
                                }
                            )
                        } catch (_: Throwable) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    }
                } ?: emptyList()
            } else {
                geocoder.getFromLocation(lat, lng, maxResults) ?: emptyList()
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun geocodeName(locationName: String, maxResults: Int): List<Address> {
        if (!Geocoder.isPresent()) return emptyList()
        val geocoder = Geocoder(context.applicationContext, Locale.Builder().setLanguage("en").setRegion("IN").build())
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                kotlinx.coroutines.withTimeoutOrNull(4500L) {
                    suspendCancellableCoroutine { cont ->
                        try {
                            geocoder.getFromLocationName(
                                locationName,
                                maxResults,
                                object : Geocoder.GeocodeListener {
                                    override fun onGeocode(addresses: MutableList<Address>) {
                                        if (cont.isActive) cont.resume(addresses)
                                    }

                                    override fun onError(errorMessage: String?) {
                                        if (cont.isActive) cont.resume(emptyList())
                                    }
                                }
                            )
                        } catch (_: Throwable) {
                            if (cont.isActive) cont.resume(emptyList())
                        }
                    }
                } ?: emptyList()
            } else {
                geocoder.getFromLocationName(locationName, maxResults) ?: emptyList()
            }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5500
            readTimeout = 5500
            setRequestProperty("User-Agent", "EmoKartIndia/1.0 (Android Location Service)")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("Accept-Language", "en-IN,en;q=0.9")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun inferFallbackCoordsFromPin(pin: String): Pair<Double, Double> {
        return when {
            pin.startsWith("11") -> 28.6328 to 77.2197
            pin.startsWith("40") -> 18.9388 to 72.8354
            pin.startsWith("56") -> 12.9716 to 77.5946
            pin.startsWith("60") -> 13.0827 to 80.2707
            pin.startsWith("70") -> 22.5726 to 88.3639
            pin.startsWith("75") -> 20.2961 to 85.8245
            pin.startsWith("50") -> 17.3850 to 78.4867
            pin.startsWith("41") -> 18.5204 to 73.8567
            pin.startsWith("38") -> 23.0225 to 72.5714
            else -> 20.5937 to 78.9629
        }
    }

    private fun inferFallbackLocalityFromPin(pin: String): String {
        return when {
            pin == "400001" -> "Fort, Mumbai"
            pin == "110001" -> "Connaught Place, New Delhi"
            pin == "560001" -> "MG Road, Bengaluru"
            pin == "751001" -> "Bhubaneswar"
            pin.startsWith("11") -> "New Delhi ($pin)"
            pin.startsWith("40") -> "Mumbai ($pin)"
            pin.startsWith("56") -> "Bengaluru ($pin)"
            pin.startsWith("60") -> "Chennai ($pin)"
            pin.startsWith("70") -> "Kolkata ($pin)"
            pin.startsWith("75") -> "Odisha ($pin)"
            pin.startsWith("50") -> "Hyderabad ($pin)"
            pin.startsWith("41") -> "Pune ($pin)"
            else -> "India PIN $pin"
        }
    }
}
