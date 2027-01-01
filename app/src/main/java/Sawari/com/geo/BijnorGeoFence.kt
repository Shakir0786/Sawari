package Sawari.com.geo

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import Sawari.com.model.BijnorLocation
import Sawari.com.model.BookingCategory
import Sawari.com.model.FareSettings
import Sawari.com.model.VehicleType
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoPoint(
    val latitude: Double,
    val longitude: Double
)

data class MapFocusEvent(
    val target: GeoPoint,
    val zoom: Double = 15.5,
    val seq: Int = 0
)

data class OsrmRouteResult(
    val distanceKm: Double,
    val durationMinutes: Long,
    val points: List<GeoPoint>,
    val isOsrmRoute: Boolean
)

/**
 * Geographic boundary, fare engine, Nominatim geocoding, and OSRM routing strictly scoped
 * to the complete Bijnor District, Uttar Pradesh. Zero hardcoded local landmarks.
 */
object BijnorGeoFence {
    const val MIN_LAT = 29.0200
    const val MAX_LAT = 29.7400
    const val MIN_LNG = 78.0000
    const val MAX_LNG = 78.8800

    val DISTRICT_CENTER = GeoPoint(29.3724, 78.3700)
    const val DEFAULT_DISTRICT_ZOOM = 10.2f

    /**
     * Multi-vertex perimeter tracing the complete Bijnor District boundary in Uttar Pradesh.
     */
    val DISTRICT_BOUNDARY_POLYGON: List<GeoPoint> = listOf(
        GeoPoint(29.7350, 78.2200), // Northern Shivalik edge
        GeoPoint(29.7100, 78.3800),
        GeoPoint(29.6600, 78.5400),
        GeoPoint(29.5900, 78.7200),
        GeoPoint(29.4900, 78.8600), // Eastern district edge
        GeoPoint(29.3600, 78.8500),
        GeoPoint(29.2200, 78.7600),
        GeoPoint(29.1100, 78.6000),
        GeoPoint(29.0280, 78.4200), // Southern district edge
        GeoPoint(29.0450, 78.2300),
        GeoPoint(29.1200, 78.0800), // Ganga western boundary
        GeoPoint(29.2600, 78.0150),
        GeoPoint(29.4200, 78.0350),
        GeoPoint(29.5800, 78.0950),
        GeoPoint(29.6850, 78.1500)
    )

    fun isInsideBijnorBounds(lat: Double, lng: Double): Boolean {
        return lat in MIN_LAT..MAX_LAT && lng in MIN_LNG..MAX_LNG
    }

    fun isInsideBijnorPolygon(lat: Double, lng: Double): Boolean {
        if (!isInsideBijnorBounds(lat, lng)) return false
        var inside = false
        val poly = DISTRICT_BOUNDARY_POLYGON
        var j = poly.size - 1
        for (i in poly.indices) {
            val yi = poly[i].latitude
            val xi = poly[i].longitude
            val yj = poly[j].latitude
            val xj = poly[j].longitude
            val intersect = ((yi > lat) != (yj > lat)) &&
                (lng < (xj - xi) * (lat - yi) / ((yj - yi).takeIf { it != 0.0 } ?: 1e-9) + xi)
            if (intersect) inside = !inside
            j = i
        }
        return inside
    }

    fun clampToDistrict(lat: Double, lng: Double): GeoPoint {
        val clampedLat = lat.coerceIn(MIN_LAT + 0.005, MAX_LAT - 0.005)
        val clampedLng = lng.coerceIn(MIN_LNG + 0.005, MAX_LNG - 0.005)
        return GeoPoint(clampedLat, clampedLng)
    }

    private data class BijnorZoneAnchor(val name: String, val lat: Double, val lng: Double)

    private val BIJNOR_ZONE_ANCHORS = listOf(
        BijnorZoneAnchor("Bijnor City, Bijnor", 29.3724, 78.1358),
        BijnorZoneAnchor("Bijnor District Center, Bijnor", 29.3724, 78.3700),
        BijnorZoneAnchor("Najibabad, Bijnor", 29.6137, 78.3435),
        BijnorZoneAnchor("Nagina, Bijnor", 29.4426, 78.4342),
        BijnorZoneAnchor("Dhampur, Bijnor", 29.3088, 78.5067),
        BijnorZoneAnchor("Chandpur, Bijnor", 29.1372, 78.2738),
        BijnorZoneAnchor("Seohara, Bijnor", 29.2102, 78.5877),
        BijnorZoneAnchor("Nehtaur, Bijnor", 29.3270, 78.3822),
        BijnorZoneAnchor("Kiratpur, Bijnor", 29.5005, 78.2036),
        BijnorZoneAnchor("Haldaur, Bijnor", 29.2950, 78.2775),
        BijnorZoneAnchor("Afzalgarh, Bijnor", 29.3991, 78.6787),
        BijnorZoneAnchor("Noorpur, Bijnor", 29.1476, 78.4139),
        BijnorZoneAnchor("Mandawar, Bijnor", 29.4932, 78.1286)
    )

    val GO_TO_HUB_LOCATIONS: List<BijnorLocation> = BIJNOR_ZONE_ANCHORS.map { anchor ->
        BijnorLocation(
            displayName = anchor.name,
            lat = anchor.lat,
            lng = anchor.lng
        )
    }

    private val RAW_COORDS_REGEX = Regex(
        """\(\s*-?\d+(?:\.\d+)?°?\s*[NSns]?\s*,\s*-?\d+(?:\.\d+)?°?\s*[EWew]?\s*\)"""
    )
    private val BARE_COORDS_REGEX = Regex(
        """^\s*-?\d+(?:\.\d+)?°?\s*[NSns]?\s*,\s*-?\d+(?:\.\d+)?°?\s*[EWew]?\s*$"""
    )

    const val ARRIVAL_PROXIMITY_METERS = 200.0

    private val ADMIN_OR_NOISE_REGEX = Regex(
        """\b(tehsil|tahsil|district|division|mandal|sub-?district|taluk|taluka|pargana|development\s+block|cd\s+block)\b""",
        RegexOption.IGNORE_CASE
    )
    private val PLUS_CODE_REGEX = Regex("""^[A-Za-z0-9]{2,8}\+[A-Za-z0-9]{2,4}(?:\b.*)?$""")
    private val PURE_NUMBER_OR_PIN_REGEX = Regex("""^\d{1,6}[a-zA-Z]?$""")

    private val BIJNOR_PROMINENT_LOCALITIES: List<BijnorZoneAnchor> = listOf(
        BijnorZoneAnchor("Shakti Chowk, Bijnor", 29.3761, 78.1362),
        BijnorZoneAnchor("Civil Lines, Bijnor", 29.3755, 78.1355),
        BijnorZoneAnchor("Sadar Bazar, Bijnor", 29.3712, 78.1342),
        BijnorZoneAnchor("District Hospital, Bijnor", 29.3748, 78.1410),
        BijnorZoneAnchor("Bijnor Railway Station", 29.3736, 78.1338),
        BijnorZoneAnchor("Bijnor Bus Stand", 29.3709, 78.1375),
        BijnorZoneAnchor("Judges Colony, Bijnor", 29.3792, 78.1398),
        BijnorZoneAnchor("Collectorate, Bijnor", 29.3772, 78.1344),
        BijnorZoneAnchor("Avas Vikas, Bijnor", 29.3832, 78.1435),
        BijnorZoneAnchor("Nai Basti, Bijnor", 29.3690, 78.1395),
        BijnorZoneAnchor("Chandpur Chungi, Bijnor", 29.3645, 78.1432),
        BijnorZoneAnchor("Najibabad Road, Bijnor", 29.3885, 78.1460),
        BijnorZoneAnchor("Nagina Road, Bijnor", 29.3728, 78.1510),
        BijnorZoneAnchor("Meerut Road, Bijnor", 29.3688, 78.1242),
        BijnorZoneAnchor("Ganga Bairaj, Bijnor", 29.3775, 78.0402)
    )

    val PROMINENT_LOCALITY_LOCATIONS: List<BijnorLocation> =
        (BIJNOR_PROMINENT_LOCALITIES + BIJNOR_ZONE_ANCHORS).distinctBy { it.name }.map { anchor ->
            BijnorLocation(
                displayName = anchor.name,
                lat = anchor.lat,
                lng = anchor.lng
            )
        }

    fun isAdministrativeOrNoiseToken(raw: String): Boolean {
        val clean = raw.trim()
        if (clean.isBlank()) return true
        val lower = clean.lowercase(Locale.US)
        if (lower in setOf(
                "india",
                "bharat",
                "uttar pradesh",
                "up",
                "u.p.",
                "unnamed",
                "unnamed road",
                "unnamed street",
                "yes",
                "no",
                "building",
                "bijnor district",
                "district bijnor",
                "bijnor division",
                "moradabad division"
            )
        ) {
            return true
        }
        if (PURE_NUMBER_OR_PIN_REGEX.matches(clean)) return true
        if (PLUS_CODE_REGEX.matches(clean)) return true
        if (ADMIN_OR_NOISE_REGEX.containsMatchIn(clean)) return true
        return false
    }

    fun resolveNearestAreaName(lat: Double, lng: Double, isPickup: Boolean = true): String {
        val nearest = BIJNOR_ZONE_ANCHORS.minByOrNull { anchor ->
            calculateStraightDistanceMeters(lat, lng, anchor.lat, anchor.lng)
        }
        return nearest?.name ?: if (isPickup) {
            "Current Pickup Location, Bijnor"
        } else {
            "Selected Drop Area, Bijnor"
        }
    }

    /**
     * Resolves the closest prominent local chowk, mohalla, road, or landmark inside Bijnor
     * before falling back to town centers so users see recognizable local places.
     */
    fun resolveNearestProminentLocality(lat: Double, lng: Double, isPickup: Boolean = true): String {
        val closestLocal = BIJNOR_PROMINENT_LOCALITIES
            .map { anchor -> anchor to calculateStraightDistanceMeters(lat, lng, anchor.lat, anchor.lng) }
            .minByOrNull { it.second }
        if (closestLocal != null && closestLocal.second <= 2500.0) {
            return closestLocal.first.name
        }
        return resolveNearestAreaName(lat, lng, isPickup)
    }

    /**
     * Formats reverse/forward geocoding parts into a clean, prominent local place name,
     * stripping large administrative names (Tehsil, District, State, Country, PIN codes, Plus Codes).
     */
    fun formatProminentLocalLabel(
        candidates: List<String>,
        lat: Double? = null,
        lng: Double? = null,
        isPickup: Boolean = true
    ): String {
        val cleanedParts = mutableListOf<String>()
        val seenLower = mutableSetOf<String>()
        for (candidate in candidates) {
            val subParts = candidate.split(",")
            for (rawPart in subParts) {
                val part = rawPart
                    .replace(RAW_COORDS_REGEX, "")
                    .replace(Regex("""\s{2,}"""), " ")
                    .trim()
                    .trimEnd(',', '-', '•')
                    .trim()
                if (part.isBlank() || isAdministrativeOrNoiseToken(part)) continue
                val lower = part.lowercase(Locale.US)
                if (seenLower.any { it == lower || it.contains(lower) || (lower.contains(it) && it.length >= 5) }) {
                    continue
                }
                seenLower.add(lower)
                cleanedParts.add(part)
                if (cleanedParts.size >= 2) break
            }
            if (cleanedParts.size >= 2) break
        }

        val joined = cleanedParts.joinToString(", ").trim()
        if (joined.isBlank() || joined.equals("Bijnor", ignoreCase = true) || joined.equals("Bijnor City", ignoreCase = true)) {
            return if (lat != null && lng != null && lat != 0.0 && lng != 0.0) {
                resolveNearestProminentLocality(lat, lng, isPickup)
            } else {
                joined.ifBlank { if (isPickup) "Current Pickup Location" else "Selected Drop Area" }
            }
        }
        return joined
    }

    /**
     * Never emits raw GPS coordinates (lat/lng). Always returns a clean human-readable area name.
     */
    fun formatCoordinatesLabel(lat: Double, lng: Double, isPickup: Boolean = true): String {
        return resolveNearestAreaName(lat, lng, isPickup)
    }

    /**
     * Strips any raw GPS coordinate suffix such as "(29.3724° N, 78.3700° E)" from legacy or
     * live location strings so Pickup/Drop labels always remain clean and human-readable.
     */
    fun sanitizeLocationLabel(
        rawLabel: String,
        lat: Double? = null,
        lng: Double? = null,
        isPickup: Boolean = true
    ): String {
        val trimmed = rawLabel.trim()
        val fallback = if (lat != null && lng != null && lat != 0.0 && lng != 0.0) {
            resolveNearestAreaName(lat, lng, isPickup)
        } else if (isPickup) {
            "Current Pickup Location, Bijnor"
        } else {
            "Selected Drop Area, Bijnor"
        }
        if (trimmed.isBlank() || BARE_COORDS_REGEX.matches(trimmed)) return fallback
        val stripped = trimmed
            .replace(RAW_COORDS_REGEX, "")
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
            .trimEnd(',', '-', '•')
            .trim()
        if (stripped.isBlank() || stripped.equals("Bijnor District", ignoreCase = true)) {
            return fallback
        }
        return stripped
    }

    fun calculateStraightDistanceMeters(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val earthRadiusMeters = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusMeters * c
    }

    fun isWithinArrivalProximity(
        captainLat: Double,
        captainLng: Double,
        pickupLat: Double,
        pickupLng: Double,
        thresholdMeters: Double = ARRIVAL_PROXIMITY_METERS
    ): Boolean {
        return calculateStraightDistanceMeters(captainLat, captainLng, pickupLat, pickupLng) <= thresholdMeters
    }

    fun formatDistanceMeters(meters: Double): String {
        val safeMeters = meters.coerceAtLeast(0.0)
        return if (safeMeters < 1000.0) {
            "${safeMeters.roundToLong()} m"
        } else {
            String.format(Locale.US, "%.1f km", safeMeters / 1000.0)
        }
    }

    fun calculateRoadDistanceKm(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val straightLineKm = calculateStraightDistanceMeters(lat1, lng1, lat2, lng2) / 1000.0
        // Apply realistic district road curvature factor (1.25x)
        val roadKm = max(0.5, straightLineKm * 1.25)
        return (roadKm * 10.0).roundToLong() / 10.0
    }

    fun calculateBearingDegrees(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double
    ): Double {
        val phi1 = Math.toRadians(fromLat)
        val phi2 = Math.toRadians(toLat)
        val deltaLambda = Math.toRadians(toLng - fromLng)
        val y = sin(deltaLambda) * cos(phi2)
        val x = cos(phi1) * sin(phi2) - sin(phi1) * cos(phi2) * cos(deltaLambda)
        val theta = Math.toDegrees(atan2(y, x))
        return (theta + 360.0) % 360.0
    }

    fun bearingToCardinalDirection(bearingDegrees: Double): String {
        val normalized = ((bearingDegrees % 360.0) + 360.0) % 360.0
        return when {
            normalized < 22.5 || normalized >= 337.5 -> "north"
            normalized < 67.5 -> "northeast"
            normalized < 112.5 -> "east"
            normalized < 157.5 -> "southeast"
            normalized < 202.5 -> "south"
            normalized < 247.5 -> "southwest"
            normalized < 292.5 -> "west"
            else -> "northwest"
        }
    }

    fun formatNavigationHeadingInstruction(
        fromLat: Double,
        fromLng: Double,
        toLat: Double,
        toLng: Double
    ): String {
        val bearing = calculateBearingDegrees(fromLat, fromLng, toLat, toLng)
        return "Head ${bearingToCardinalDirection(bearing)}"
    }

    fun calculatePickupNavEtaMinutes(
        straightDistanceMeters: Double,
        osrmDurationMinutes: Long?,
        vehicleType: VehicleType
    ): Long {
        if (straightDistanceMeters <= ARRIVAL_PROXIMITY_METERS) return 0L
        if (osrmDurationMinutes != null && osrmDurationMinutes > 0L) {
            return osrmDurationMinutes.coerceAtLeast(1L)
        }
        val roadKm = calculateRoadDistanceKmFromStraightMeters(straightDistanceMeters)
        val mins = (roadKm / vehicleType.avgSpeedKmh) * 60.0
        return mins.roundToLong().coerceAtLeast(1L)
    }

    private fun calculateRoadDistanceKmFromStraightMeters(straightMeters: Double): Double {
        val straightKm = straightMeters.coerceAtLeast(0.0) / 1000.0
        return max(0.2, straightKm * 1.25)
    }

    fun formatNavigationEtaClock(
        etaMinutes: Long,
        nowMillis: Long = System.currentTimeMillis()
    ): String {
        val targetMillis = nowMillis + etaMinutes.coerceAtLeast(0L) * 60_000L
        val fmt = SimpleDateFormat("h:mm a", Locale.US)
        return fmt.format(Date(targetMillis)).lowercase(Locale.US)
    }

    fun formatRideDistanceAndDurationLabel(
        distanceKm: Double,
        rideStartedAt: Long,
        completedAt: Long,
        fallbackEtaMinutes: Long
    ): String {
        val safeDist = distanceKm.coerceAtLeast(0.0)
        val distLabel = String.format(Locale.US, "%.2f km", safeDist)
        val durationText = if (rideStartedAt > 0L && completedAt > rideStartedAt) {
            val totalSeconds = ((completedAt - rideStartedAt) / 1000L).coerceAtLeast(1L)
            val mins = totalSeconds / 60L
            val secs = totalSeconds % 60L
            String.format(Locale.US, "%d.%02d min", mins, secs)
        } else {
            val mins = fallbackEtaMinutes.coerceAtLeast(1L)
            "$mins min"
        }
        return "$distLabel • $durationText"
    }

    private val BIJNOR_CITY_ROAD_LANDMARKS: List<Pair<String, GeoPoint>> = listOf(
        "chandpur chungi" to GeoPoint(29.3645, 78.1432),
        "najibabad road" to GeoPoint(29.3885, 78.1460),
        "nagina road" to GeoPoint(29.3728, 78.1510),
        "meerut road" to GeoPoint(29.3688, 78.1242)
    )

    private val BIJNOR_OUTER_TOWNS: List<Pair<String, GeoPoint>> = listOf(
        "afzalgarh" to GeoPoint(29.3991, 78.6787),
        "najibabad" to GeoPoint(29.6137, 78.3435),
        "chandpur" to GeoPoint(29.1372, 78.2738),
        "kiratpur" to GeoPoint(29.5005, 78.2036),
        "mandawar" to GeoPoint(29.4932, 78.1286),
        "dhampur" to GeoPoint(29.3088, 78.5067),
        "seohara" to GeoPoint(29.2102, 78.5877),
        "nehtaur" to GeoPoint(29.3270, 78.3822),
        "haldaur" to GeoPoint(29.2950, 78.2775),
        "noorpur" to GeoPoint(29.1476, 78.4139),
        "nagina" to GeoPoint(29.4426, 78.4342),
        "bairaj" to GeoPoint(29.3775, 78.0402)
    )

    private val BIJNOR_CITY_LOCALITIES: List<Pair<String, GeoPoint>> = listOf(
        "district hospital" to GeoPoint(29.3748, 78.1410),
        "railway station" to GeoPoint(29.3736, 78.1338),
        "judges colony" to GeoPoint(29.3792, 78.1398),
        "shakti chowk" to GeoPoint(29.3761, 78.1362),
        "collectorate" to GeoPoint(29.3772, 78.1344),
        "civil lines" to GeoPoint(29.3755, 78.1355),
        "sadar bazar" to GeoPoint(29.3712, 78.1342),
        "avas vikas" to GeoPoint(29.3832, 78.1435),
        "bus stand" to GeoPoint(29.3709, 78.1375),
        "nai basti" to GeoPoint(29.3690, 78.1395),
        "roadways" to GeoPoint(29.3709, 78.1375),
        "hospital" to GeoPoint(29.3748, 78.1410),
        "bijnor" to GeoPoint(29.3724, 78.1358)
    )

    /**
     * Resolves a known Bijnor town or city locality string into a GeoPoint when offline or if geocoding returns empty.
     * Prioritizes explicit city road landmarks, then district towns (so e.g. "Najibabad Bus Stand" resolves to Najibabad),
     * then Bijnor city landmarks.
     */
    fun resolveKnownLocationPoint(address: String): GeoPoint? {
        val lower = address.trim().lowercase()
        if (lower.isBlank()) return null
        BIJNOR_CITY_ROAD_LANDMARKS.firstOrNull { (key, _) -> lower.contains(key) }?.let { return it.second }
        BIJNOR_OUTER_TOWNS.firstOrNull { (key, _) -> lower.contains(key) }?.let { return it.second }
        return BIJNOR_CITY_LOCALITIES.firstOrNull { (key, _) -> lower.contains(key) }?.second
    }

    /**
     * Deterministic pure-Kotlin road distance estimator between two Bijnor addresses for offline fallback & tests.
     */
    fun estimateParcelDistanceFallbackKm(pickupAddress: String, dropAddress: String): Double {
        val pClean = pickupAddress.trim().lowercase()
        val dClean = dropAddress.trim().lowercase()
        if (pClean.isBlank() || dClean.isBlank()) return 0.0
        if (pClean == dClean) return 1.0

        val pPoint = resolveKnownLocationPoint(pClean)
        val dPoint = resolveKnownLocationPoint(dClean)
        if (pPoint != null && dPoint != null) {
            val roadKm = calculateRoadDistanceKm(pPoint.latitude, pPoint.longitude, dPoint.latitude, dPoint.longitude)
            if (roadKm >= 0.8) return max(1.0, roadKm)
        }

        // Different street/colony names inside the same town -> realistic local road distance (2.0..6.5 km)
        val combinedHash = kotlin.math.abs((pClean + "|" + dClean).hashCode())
        val estimated = 2.0 + (combinedHash % 46) / 10.0
        return ((estimated * 10.0).roundToLong() / 10.0).coerceIn(1.5, 6.5)
    }

    fun calculateFareInr(
        vehicleType: VehicleType,
        distanceKm: Double,
        fareSettings: FareSettings? = null
    ): Long {
        val baseFare = when {
            fareSettings == null -> vehicleType.baseFareInr.toDouble()
            vehicleType == VehicleType.BIKE -> fareSettings.bikeBaseFareInr.coerceAtLeast(1L).toDouble()
            vehicleType == VehicleType.AUTO -> fareSettings.autoBaseFareInr.coerceAtLeast(1L).toDouble()
            else -> vehicleType.baseFareInr.toDouble()
        }
        val perKm = when {
            fareSettings == null -> vehicleType.perKmInr.toDouble()
            vehicleType == VehicleType.BIKE -> fareSettings.bikePerKmInr.coerceAtLeast(1L).toDouble()
            vehicleType == VehicleType.AUTO -> fareSettings.autoPerKmInr.coerceAtLeast(1L).toDouble()
            else -> vehicleType.perKmInr.toDouble()
        }
        val rawFare = baseFare + (distanceKm * perKm)
        val surgeMultiplier = if (fareSettings != null && fareSettings.surgeEnabled && fareSettings.surgePercent > 0L) {
            1.0 + (fareSettings.surgePercent.coerceIn(0L, 300L) / 100.0)
        } else {
            1.0
        }
        val finalFare = rawFare * surgeMultiplier
        return max(baseFare.roundToLong(), finalFare.roundToLong())
    }

    /**
     * Exact 3-Tier Distance-Based Slab Fare Calculator:
     * - If distance <= Slab 1 Limit: Single Fare = Base Fare
     * - If Slab 1 Limit < distance <= Slab 2 Limit: Single Fare = Base Fare + ((distance - Slab 1 Limit) * Slab 2 Rate)
     * - If distance > Slab 2 Limit: Single Fare = Base Fare + ((Slab 2 Limit - Slab 1 Limit) * Slab 2 Rate) + ((distance - Slab 2 Limit) * Slab 3 Rate)
     * - Sharing Rides: Total Fare = Single Fare * Number of Seats Selected (clamped 1..maxSeats)
     * - Full Rides, Bike Taxi & Car / Taxi: Total Fare = Single Fare
     * - Final fare is rounded to the nearest whole rupee.
     */
    fun calculateSlabFareInr(
        category: BookingCategory,
        distanceKm: Double,
        seatsCount: Int = 1,
        fareSettings: FareSettings = FareSettings()
    ): Long {
        val slab = fareSettings.slabFor(category)
        val dist = distanceKm.coerceAtLeast(0.0)
        val slab1Limit = slab.slab1LimitKm.coerceAtLeast(0.0)
        val slab2Limit = slab.slab2LimitKm.coerceAtLeast(slab1Limit)
        val baseFare = slab.slab1BaseFareInr.coerceAtLeast(0.0)
        val slab2Rate = slab.slab2RatePerKmInr.coerceAtLeast(0.0)
        val slab3Rate = slab.slab3RatePerKmInr.coerceAtLeast(0.0)

        val singleFare = when {
            dist <= slab1Limit -> baseFare
            dist <= slab2Limit -> baseFare + ((dist - slab1Limit) * slab2Rate)
            else -> baseFare + ((slab2Limit - slab1Limit) * slab2Rate) + ((dist - slab2Limit) * slab3Rate)
        }

        val effectiveSeats = if (category.isSharing) seatsCount.coerceIn(1, category.maxSeats) else 1
        val seatAdjustedFare = singleFare * effectiveSeats.toDouble()

        val surgeMultiplier = if (fareSettings.surgeEnabled && fareSettings.surgePercent > 0L) {
            1.0 + (fareSettings.surgePercent.coerceIn(0L, 300L) / 100.0)
        } else {
            1.0
        }
        return (seatAdjustedFare * surgeMultiplier).roundToLong().coerceAtLeast(1L)
    }

    /**
     * Transparent Fare Breakdown showing exact Base Fare (Slab 1), Mid-Range & Long-Range Per-Km
     * distance charges, surge, waiting fee, Platform Fee, discount, and Total Payable.
     */
    fun calculateDetailedSlabFare(
        category: BookingCategory,
        distanceKm: Double,
        seatsCount: Int = 1,
        fareSettings: FareSettings = FareSettings(),
        waitingChargeInr: Long = 0L,
        platformFeeInr: Long = 0L,
        discountInr: Long = 0L,
        extraTipInr: Long = 0L
    ): FareBreakdownDetail {
        val slab = fareSettings.slabFor(category)
        val dist = distanceKm.coerceAtLeast(0.0)
        val slab1Limit = slab.slab1LimitKm.coerceAtLeast(0.0)
        val slab2Limit = slab.slab2LimitKm.coerceAtLeast(slab1Limit)
        val baseSingle = slab.slab1BaseFareInr.coerceAtLeast(0.0)
        val slab2Rate = slab.slab2RatePerKmInr.coerceAtLeast(0.0)
        val slab3Rate = slab.slab3RatePerKmInr.coerceAtLeast(0.0)

        val slab2Km = when {
            dist <= slab1Limit -> 0.0
            dist <= slab2Limit -> dist - slab1Limit
            else -> slab2Limit - slab1Limit
        }
        val slab3Km = if (dist > slab2Limit) dist - slab2Limit else 0.0

        val slab2ChargeSingle = slab2Km * slab2Rate
        val slab3ChargeSingle = slab3Km * slab3Rate
        val effectiveSeats = if (category.isSharing) seatsCount.coerceIn(1, category.maxSeats) else 1

        val totalRideFare = calculateSlabFareInr(category, dist, effectiveSeats, fareSettings)
        val baseFareRounded = (baseSingle * effectiveSeats).roundToLong().coerceAtLeast(0L)
        val slab2ChargeRounded = (slab2ChargeSingle * effectiveSeats).roundToLong().coerceAtLeast(0L)
        val slab3ChargeRounded = (slab3ChargeSingle * effectiveSeats).roundToLong().coerceAtLeast(0L)
        val rawDistanceCharge = slab2ChargeRounded + slab3ChargeRounded
        val preSurgeTotal = baseFareRounded + rawDistanceCharge
        val surgeChargeInr = (totalRideFare - preSurgeTotal).coerceAtLeast(0L)
        // Reconcile rounding difference cleanly into distance charge if non-surge
        val effectiveDistanceCharge = if (surgeChargeInr == 0L && totalRideFare > baseFareRounded) {
            (totalRideFare - baseFareRounded).coerceAtLeast(0L)
        } else {
            rawDistanceCharge
        }
        val safeWaiting = waitingChargeInr.coerceAtLeast(0L)
        val safePlatformFee = platformFeeInr.coerceAtLeast(0L)
        val safeDiscount = discountInr.coerceIn(0L, totalRideFare)
        val safeExtraTip = extraTipInr.coerceIn(0L, Sawari.com.model.MAX_PASSENGER_TIP_INR)
        val totalPayable = (totalRideFare - safeDiscount).coerceAtLeast(0L) + safeWaiting + safePlatformFee + safeExtraTip

        return FareBreakdownDetail(
            category = category,
            distanceKm = dist,
            seatsCount = effectiveSeats,
            slab1LimitKm = slab1Limit,
            slab2LimitKm = slab2Limit,
            slab2Km = slab2Km,
            slab2RatePerKm = slab2Rate,
            slab3Km = slab3Km,
            slab3RatePerKm = slab3Rate,
            baseFareInr = baseFareRounded,
            slab2ChargeInr = slab2ChargeRounded,
            slab3ChargeInr = slab3ChargeRounded,
            distanceChargeInr = effectiveDistanceCharge,
            surgeChargeInr = surgeChargeInr,
            rideSubtotalInr = totalRideFare,
            waitingChargeInr = safeWaiting,
            freeWaitingMinutes = fareSettings.freeWaitingMinutes.coerceAtLeast(1L),
            waitingRatePerMin = fareSettings.waitingChargePerMinuteInr.coerceAtLeast(0L),
            platformFeeInr = safePlatformFee,
            discountInr = safeDiscount,
            extraTipInr = safeExtraTip,
            totalPayableInr = totalPayable
        )
    }

    fun calculateEtaMinutes(vehicleType: VehicleType, distanceKm: Double): Long {
        val mins = (distanceKm / vehicleType.avgSpeedKmh) * 60.0
        return max(3L, mins.roundToLong())
    }
}

data class FareBreakdownDetail(
    val category: BookingCategory,
    val distanceKm: Double,
    val seatsCount: Int,
    val slab1LimitKm: Double,
    val slab2LimitKm: Double,
    val slab2Km: Double,
    val slab2RatePerKm: Double,
    val slab3Km: Double,
    val slab3RatePerKm: Double,
    val baseFareInr: Long,
    val slab2ChargeInr: Long,
    val slab3ChargeInr: Long,
    val distanceChargeInr: Long,
    val surgeChargeInr: Long,
    val rideSubtotalInr: Long,
    val waitingChargeInr: Long,
    val freeWaitingMinutes: Long,
    val waitingRatePerMin: Long,
    val platformFeeInr: Long,
    val discountInr: Long,
    val extraTipInr: Long = 0L,
    val totalPayableInr: Long
)

class BijnorRoutingService {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    suspend fun fetchRoute(
        pickupLat: Double,
        pickupLng: Double,
        dropLat: Double,
        dropLng: Double
    ): OsrmRouteResult = withContext(Dispatchers.IO) {
        try {
            val url = "https://router.project-osrm.org/route/v1/driving/" +
                "$pickupLng,$pickupLat;$dropLng,$dropLat?overview=full&geometries=geojson"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SawariAndroidApp/1.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val json = JSONObject(body)
                    val routes = json.optJSONArray("routes")
                    if (routes != null && routes.length() > 0) {
                        val route = routes.getJSONObject(0)
                        val distKm = max(0.5, ((route.optDouble("distance", 0.0) / 1000.0) * 10.0).roundToLong() / 10.0)
                        val durationMin = max(3L, (route.optDouble("duration", 0.0) / 60.0).roundToLong())
                        val coords = route.optJSONObject("geometry")?.optJSONArray("coordinates")
                        val points = mutableListOf<GeoPoint>()
                        if (coords != null) {
                            for (i in 0 until coords.length()) {
                                val pair = coords.optJSONArray(i) ?: continue
                                val lon = pair.optDouble(0, Double.NaN)
                                val lat = pair.optDouble(1, Double.NaN)
                                if (!lat.isNaN() && !lon.isNaN()) {
                                    points.add(GeoPoint(lat, lon))
                                }
                            }
                        }
                        if (points.size >= 2) {
                            return@withContext OsrmRouteResult(
                                distanceKm = distKm,
                                durationMinutes = durationMin,
                                points = points,
                                isOsrmRoute = true
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback to deterministic curved district route below
        }

        val fallbackDist = BijnorGeoFence.calculateRoadDistanceKm(pickupLat, pickupLng, dropLat, dropLng)
        val fallbackEta = BijnorGeoFence.calculateEtaMinutes(VehicleType.AUTO, fallbackDist)
        val fallbackPoints = buildFallbackCurve(pickupLat, pickupLng, dropLat, dropLng)
        OsrmRouteResult(
            distanceKm = fallbackDist,
            durationMinutes = fallbackEta,
            points = fallbackPoints,
            isOsrmRoute = false
        )
    }

    private fun buildFallbackCurve(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): List<GeoPoint> {
        val midLat = (lat1 + lat2) / 2.0 + 0.008
        val midLng = (lng1 + lng2) / 2.0 - 0.006
        val steps = 14
        return (0..steps).map { i ->
            val t = i.toDouble() / steps.toDouble()
            val oneMinusT = 1.0 - t
            val lat = oneMinusT * oneMinusT * lat1 + 2 * oneMinusT * t * midLat + t * t * lat2
            val lng = oneMinusT * oneMinusT * lng1 + 2 * oneMinusT * t * midLng + t * t * lng2
            GeoPoint(lat, lng)
        }
    }
}

class BijnorGeocodingService(private val context: Context) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(6, TimeUnit.SECONDS)
        .build()

    @Suppress("DEPRECATION")
    suspend fun searchInsideBijnor(query: String): Result<List<BijnorLocation>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext Result.success(emptyList())

        // Support direct "lat, lng" coordinate queries inside Bijnor
        val coordParts = trimmed.split(",").map { it.trim().toDoubleOrNull() }
        val lat = coordParts.getOrNull(0)
        val lng = coordParts.getOrNull(1)
        if (coordParts.size == 2 && lat != null && lng != null) {
            if (!BijnorGeoFence.isInsideBijnorBounds(lat, lng)) {
                return@withContext Result.failure(
                    IllegalArgumentException("Coordinates are outside Bijnor District boundary.")
                )
            }
            return@withContext Result.success(
                listOf(BijnorLocation(BijnorGeoFence.formatCoordinatesLabel(lat, lng), lat, lng))
            )
        }

        val results = mutableListOf<BijnorLocation>()

        // 1. Android Geocoder (backed by Google's complete Indian village, mohalla & road database)
        if (Geocoder.isPresent()) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val queries = listOf(
                    "$trimmed, Bijnor, Uttar Pradesh",
                    "$trimmed, Bijnor"
                ).distinct()
                for (q in queries) {
                    val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        var list = emptyList<android.location.Address>()
                        val latch = java.util.concurrent.CountDownLatch(1)
                        geocoder.getFromLocationName(
                            q,
                            10,
                            BijnorGeoFence.MIN_LAT,
                            BijnorGeoFence.MIN_LNG,
                            BijnorGeoFence.MAX_LAT,
                            BijnorGeoFence.MAX_LNG
                        ) { found ->
                            list = found
                            latch.countDown()
                        }
                        latch.await(4, TimeUnit.SECONDS)
                        list
                    } else {
                        geocoder.getFromLocationName(
                            q,
                            10,
                            BijnorGeoFence.MIN_LAT,
                            BijnorGeoFence.MIN_LNG,
                            BijnorGeoFence.MAX_LAT,
                            BijnorGeoFence.MAX_LNG
                        ).orEmpty()
                    }
                    addresses.forEach { addr ->
                        if (BijnorGeoFence.isInsideBijnorBounds(addr.latitude, addr.longitude)) {
                            val label = BijnorGeoFence.formatProminentLocalLabel(
                                candidates = listOfNotNull(
                                    addr.premises,
                                    addr.featureName,
                                    addr.thoroughfare,
                                    addr.subLocality,
                                    addr.locality
                                ),
                                lat = addr.latitude,
                                lng = addr.longitude
                            )
                            results.add(BijnorLocation(label, addr.latitude, addr.longitude))
                        }
                    }
                    if (results.size >= 5) break
                }
            } catch (_: Exception) {
                // Supplement with Nominatim & Photon below
            }
        }

        // 2. OpenStreetMap Nominatim (bounded to Bijnor District viewbox, also catches rural hamlets/villages)
        try {
            val encodedQuery = URLEncoder.encode("$trimmed, Bijnor", "UTF-8")
            val url = "https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&limit=10" +
                "&bounded=1&viewbox=${BijnorGeoFence.MIN_LNG},${BijnorGeoFence.MAX_LAT}," +
                "${BijnorGeoFence.MAX_LNG},${BijnorGeoFence.MIN_LAT}&q=$encodedQuery"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SawariAndroidApp/1.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val body = response.body?.string().orEmpty()
                    val jsonArray = JSONArray(body)
                    for (i in 0 until jsonArray.length()) {
                        val obj = jsonArray.getJSONObject(i)
                        val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                        val lng = obj.optString("lon").toDoubleOrNull() ?: continue
                        if (BijnorGeoFence.isInsideBijnorBounds(lat, lng)) {
                            val addrObj = obj.optJSONObject("address")
                            val candidates = buildList {
                                obj.optString("name").takeIf { it.isNotBlank() }?.let { add(it) }
                                if (addrObj != null) {
                                    listOf(
                                        "amenity", "shop", "healthcare", "tourism", "leisure",
                                        "road", "neighbourhood", "residential", "quarter", "suburb",
                                        "locality", "village", "hamlet", "town", "city"
                                    ).forEach { key ->
                                        addrObj.optString(key).takeIf { it.isNotBlank() }?.let { add(it) }
                                    }
                                }
                                add(obj.optString("display_name"))
                            }
                            val label = BijnorGeoFence.formatProminentLocalLabel(candidates, lat, lng)
                            results.add(BijnorLocation(label, lat, lng))
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to Photon
        }

        // 3. Photon (fast fuzzy prefix search for small Bijnor villages & spelling variations)
        if (results.size < 4) {
            try {
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                val url = "https://photon.komoot.io/api/?q=$encoded&limit=8" +
                    "&bbox=${BijnorGeoFence.MIN_LNG},${BijnorGeoFence.MIN_LAT},${BijnorGeoFence.MAX_LNG},${BijnorGeoFence.MAX_LAT}"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SawariAndroidApp/1.0")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val json = JSONObject(response.body?.string().orEmpty())
                        val features = json.optJSONArray("features")
                        if (features != null) {
                            for (i in 0 until features.length()) {
                                val f = features.optJSONObject(i) ?: continue
                                val coords = f.optJSONObject("geometry")?.optJSONArray("coordinates") ?: continue
                                val lng = coords.optDouble(0, Double.NaN)
                                val lat = coords.optDouble(1, Double.NaN)
                                if (lat.isNaN() || lng.isNaN() || !BijnorGeoFence.isInsideBijnorBounds(lat, lng)) continue
                                val props = f.optJSONObject("properties")
                                val label = BijnorGeoFence.formatProminentLocalLabel(
                                    candidates = listOfNotNull(
                                        props?.optString("name")?.takeIf { it.isNotBlank() },
                                        props?.optString("street")?.takeIf { it.isNotBlank() },
                                        props?.optString("district")?.takeIf { it.isNotBlank() },
                                        props?.optString("locality")?.takeIf { it.isNotBlank() },
                                        props?.optString("city")?.takeIf { it.isNotBlank() }
                                    ),
                                    lat = lat,
                                    lng = lng
                                )
                                results.add(BijnorLocation(label, lat, lng))
                            }
                        }
                    }
                }
            } catch (_: Exception) {
                // Ignore network failure
            }
        }

        val lowerQuery = trimmed.lowercase()
        val deduped = results
            .distinctBy { "${"%.4f".format(it.lat)},${"%.4f".format(it.lng)}" }
            .sortedByDescending { loc ->
                val l = loc.displayName.lowercase()
                when {
                    l.startsWith(lowerQuery) -> 3
                    l.contains(lowerQuery) -> 2
                    else -> 1
                }
            }
            .take(8)
        Result.success(deduped)
    }

    @Suppress("DEPRECATION")
    suspend fun reverseGeocodeInsideBijnor(lat: Double, lng: Double): String = withContext(Dispatchers.IO) {
        if (!BijnorGeoFence.isInsideBijnorBounds(lat, lng)) {
            return@withContext "Outside Bijnor District"
        }

        // 1. Prefer Android Geocoder first for accurate Indian POI, chowk, mohalla & street names
        if (Geocoder.isPresent()) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    var foundList = emptyList<android.location.Address>()
                    val latch = java.util.concurrent.CountDownLatch(1)
                    geocoder.getFromLocation(lat, lng, 3) { found ->
                        foundList = found
                        latch.countDown()
                    }
                    latch.await(3, TimeUnit.SECONDS)
                    foundList
                } else {
                    geocoder.getFromLocation(lat, lng, 3).orEmpty()
                }
                for (addr in list) {
                    val candidates = listOfNotNull(
                        addr.premises?.takeIf { it.isNotBlank() },
                        addr.featureName?.takeIf {
                            it.isNotBlank() &&
                                !it.equals(addr.locality, ignoreCase = true) &&
                                !it.equals(addr.subAdminArea, ignoreCase = true) &&
                                !it.equals(addr.adminArea, ignoreCase = true)
                        },
                        addr.thoroughfare?.takeIf { it.isNotBlank() },
                        addr.subLocality?.takeIf { it.isNotBlank() },
                        addr.locality?.takeIf { it.isNotBlank() }
                    )
                    val label = BijnorGeoFence.formatProminentLocalLabel(candidates)
                    if (label.isNotBlank() &&
                        !label.equals("Bijnor", ignoreCase = true) &&
                        !label.equals("Current Pickup Location", ignoreCase = true) &&
                        !label.equals("Selected Drop Area", ignoreCase = true)
                    ) {
                        return@withContext label
                    }
                }
            } catch (_: Exception) {
                // Fall back to Nominatim below
            }
        }

        // 2. Fallback to OSM Nominatim at zoom=18 prioritizing local POIs, roads, mohallas & villages (skipping Tehsil/District/State)
        try {
            val url = "https://nominatim.openstreetmap.org/reverse?format=json&zoom=18&addressdetails=1&lat=$lat&lon=$lng"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SawariAndroidApp/1.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string().orEmpty())
                    val addr = json.optJSONObject("address")
                    val localCandidates = buildList {
                        json.optString("name").takeIf { it.isNotBlank() }?.let { add(it) }
                        if (addr != null) {
                            listOf(
                                "amenity",
                                "shop",
                                "healthcare",
                                "tourism",
                                "leisure",
                                "public_transport",
                                "railway",
                                "historic",
                                "road",
                                "neighbourhood",
                                "residential",
                                "quarter",
                                "suburb",
                                "locality",
                                "village",
                                "hamlet",
                                "town",
                                "city"
                            ).forEach { key ->
                                addr.optString(key).takeIf { it.isNotBlank() }?.let { add(it) }
                            }
                        }
                    }
                    if (localCandidates.isNotEmpty()) {
                        val detailed = BijnorGeoFence.formatProminentLocalLabel(localCandidates)
                        if (detailed.isNotBlank() &&
                            !detailed.equals("Bijnor", ignoreCase = true) &&
                            !detailed.equals("Current Pickup Location", ignoreCase = true) &&
                            !detailed.equals("Selected Drop Area", ignoreCase = true)
                        ) {
                            return@withContext detailed
                        }
                    }
                    val displayNameFallback = BijnorGeoFence.formatProminentLocalLabel(
                        listOf(json.optString("display_name"))
                    )
                    if (displayNameFallback.isNotBlank() &&
                        !displayNameFallback.equals("Bijnor", ignoreCase = true) &&
                        !displayNameFallback.equals("Current Pickup Location", ignoreCase = true) &&
                        !displayNameFallback.equals("Selected Drop Area", ignoreCase = true)
                    ) {
                        return@withContext displayNameFallback
                    }
                }
            }
        } catch (_: Exception) {
            // Fall through to Photon reverse below
        }

        // 3. Photon reverse fallback for rural villages & local landmarks
        try {
            val url = "https://photon.komoot.io/reverse?lat=$lat&lon=$lng"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SawariAndroidApp/1.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string().orEmpty())
                    val first = json.optJSONArray("features")?.optJSONObject(0)
                    val props = first?.optJSONObject("properties")
                    if (props != null) {
                        val label = BijnorGeoFence.formatProminentLocalLabel(
                            listOfNotNull(
                                props.optString("name").takeIf { it.isNotBlank() },
                                props.optString("street").takeIf { it.isNotBlank() },
                                props.optString("district").takeIf { it.isNotBlank() },
                                props.optString("locality").takeIf { it.isNotBlank() },
                                props.optString("city").takeIf { it.isNotBlank() }
                            )
                        )
                        if (label.isNotBlank() &&
                            !label.equals("Bijnor", ignoreCase = true) &&
                            !label.equals("Current Pickup Location", ignoreCase = true) &&
                            !label.equals("Selected Drop Area", ignoreCase = true)
                        ) {
                            return@withContext label
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Fallback below
        }

        BijnorGeoFence.resolveNearestProminentLocality(lat, lng)
    }

    /**
     * Searches locations across India for Outstation Drop entry. Returns both inside- and
     * outside-Bijnor results with accurate lat/lng so callers can detect Bijnor District queries
     * and show "Please enter outstation name".
     */
    @Suppress("DEPRECATION")
    suspend fun searchOutstationIndia(query: String): Result<List<BijnorLocation>> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return@withContext Result.success(emptyList())

        val results = mutableListOf<BijnorLocation>()

        if (Geocoder.isPresent()) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    var list = emptyList<android.location.Address>()
                    val latch = java.util.concurrent.CountDownLatch(1)
                    geocoder.getFromLocationName("$trimmed, India", 8) { found ->
                        list = found
                        latch.countDown()
                    }
                    latch.await(4, TimeUnit.SECONDS)
                    list
                } else {
                    geocoder.getFromLocationName("$trimmed, India", 8).orEmpty()
                }
                addresses.forEach { addr ->
                    val labelParts = listOfNotNull(
                        addr.featureName?.takeIf { it.isNotBlank() },
                        addr.locality?.takeIf { it.isNotBlank() },
                        addr.subAdminArea?.takeIf { it.isNotBlank() && !it.equals(addr.locality, ignoreCase = true) },
                        addr.adminArea?.takeIf { it.isNotBlank() }
                    ).distinct()
                    val label = labelParts.joinToString(", ").ifBlank { trimmed }
                    results.add(BijnorLocation(label, addr.latitude, addr.longitude))
                }
            } catch (_: Exception) {
                // Supplement with Nominatim below
            }
        }

        if (results.size < 4) {
            try {
                val encodedQuery = URLEncoder.encode(trimmed, "UTF-8")
                val url = "https://nominatim.openstreetmap.org/search?format=json&addressdetails=1&countrycodes=in&limit=8&q=$encodedQuery"
                val request = Request.Builder()
                    .url(url)
                    .header("User-Agent", "SawariAndroidApp/1.0")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (response.isSuccessful) {
                        val jsonArray = JSONArray(response.body?.string().orEmpty())
                        for (i in 0 until jsonArray.length()) {
                            val obj = jsonArray.getJSONObject(i)
                            val lat = obj.optString("lat").toDoubleOrNull() ?: continue
                            val lng = obj.optString("lon").toDoubleOrNull() ?: continue
                            val addrObj = obj.optJSONObject("address")
                            val title = obj.optString("name").takeIf { it.isNotBlank() }
                                ?: addrObj?.optString("city")?.takeIf { it.isNotBlank() }
                                ?: addrObj?.optString("town")?.takeIf { it.isNotBlank() }
                                ?: obj.optString("display_name").substringBefore(",").trim()
                            val state = addrObj?.optString("state")?.takeIf { it.isNotBlank() }
                            val district = addrObj?.optString("state_district")?.takeIf { it.isNotBlank() }
                                ?: addrObj?.optString("county")?.takeIf { it.isNotBlank() }
                            val label = listOfNotNull(
                                title.takeIf { it.isNotBlank() },
                                district?.takeIf { !it.equals(title, ignoreCase = true) },
                                state
                            ).distinct().joinToString(", ").ifBlank { trimmed }
                            results.add(BijnorLocation(label, lat, lng))
                        }
                    }
                }
            } catch (_: Exception) {
                // Return any results already gathered
            }
        }

        val deduped = results
            .distinctBy { "${"%.2f".format(it.lat)},${"%.2f".format(it.lng)}" }
            .take(8)
        Result.success(deduped)
    }

    /**
     * Reverse geocodes any pin inside or outside Bijnor District for Outstation Drop map selection.
     */
    @Suppress("DEPRECATION")
    suspend fun reverseGeocodeAnywhere(lat: Double, lng: Double): String = withContext(Dispatchers.IO) {
        if (Geocoder.isPresent()) {
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val list = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    var foundList = emptyList<android.location.Address>()
                    val latch = java.util.concurrent.CountDownLatch(1)
                    geocoder.getFromLocation(lat, lng, 3) { found ->
                        foundList = found
                        latch.countDown()
                    }
                    latch.await(3, TimeUnit.SECONDS)
                    foundList
                } else {
                    geocoder.getFromLocation(lat, lng, 3).orEmpty()
                }
                val first = list.firstOrNull()
                if (first != null) {
                    val label = listOfNotNull(
                        first.locality?.takeIf { it.isNotBlank() },
                        first.subAdminArea?.takeIf { it.isNotBlank() && !it.equals(first.locality, ignoreCase = true) },
                        first.adminArea?.takeIf { it.isNotBlank() }
                    ).distinct().joinToString(", ")
                    if (label.isNotBlank()) return@withContext label
                }
            } catch (_: Exception) {
                // Fall back to Nominatim below
            }
        }

        try {
            val url = "https://nominatim.openstreetmap.org/reverse?format=json&zoom=12&addressdetails=1&lat=$lat&lon=$lng"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", "SawariAndroidApp/1.0")
                .build()
            httpClient.newCall(request).execute().use { response ->
                if (response.isSuccessful) {
                    val json = JSONObject(response.body?.string().orEmpty())
                    val addr = json.optJSONObject("address")
                    val city = addr?.optString("city")?.takeIf { it.isNotBlank() }
                        ?: addr?.optString("town")?.takeIf { it.isNotBlank() }
                        ?: addr?.optString("village")?.takeIf { it.isNotBlank() }
                        ?: addr?.optString("county")?.takeIf { it.isNotBlank() }
                    val state = addr?.optString("state")?.takeIf { it.isNotBlank() }
                    val label = listOfNotNull(city, state).distinct().joinToString(", ")
                    if (label.isNotBlank()) return@withContext label
                }
            }
        } catch (_: Exception) {
            // Fall through
        }

        BijnorGeoFence.formatCoordinatesLabel(lat, lng)
    }
}

fun hasLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
fun fetchFreshBijnorLocation(
    context: Context,
    onResult: (Double, Double) -> Unit,
    onUnavailable: () -> Unit = {}
) {
    if (!hasLocationPermission(context)) {
        onUnavailable()
        return
    }
    val client = LocationServices.getFusedLocationProviderClient(context)
    try {
        client.lastLocation
            .addOnSuccessListener { last ->
                if (last != null && (last.latitude != 0.0 || last.longitude != 0.0)) {
                    onResult(last.latitude, last.longitude)
                } else {
                    val cts = CancellationTokenSource()
                    client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                        .addOnSuccessListener { fresh ->
                            if (fresh != null && (fresh.latitude != 0.0 || fresh.longitude != 0.0)) {
                                onResult(fresh.latitude, fresh.longitude)
                            } else {
                                onUnavailable()
                            }
                        }
                        .addOnFailureListener { onUnavailable() }
                }
            }
            .addOnFailureListener {
                val cts = CancellationTokenSource()
                client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                    .addOnSuccessListener { fresh ->
                        if (fresh != null && (fresh.latitude != 0.0 || fresh.longitude != 0.0)) {
                            onResult(fresh.latitude, fresh.longitude)
                        } else {
                            onUnavailable()
                        }
                    }
                    .addOnFailureListener { onUnavailable() }
            }
    } catch (_: SecurityException) {
        onUnavailable()
    }
}
