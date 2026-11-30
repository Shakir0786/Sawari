package Sawari.com.safety

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.Keep
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.GeoPoint
import Sawari.com.model.SawariRide
import com.google.firebase.database.IgnoreExtraProperties
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

const val SAFETY_ALERT_SOS = "SOS"
const val SAFETY_ALERT_ROUTE_DEVIATION = "Route Deviation"
const val SAFETY_ALERT_KML_BOUNDARY_EXIT = "KML Boundary Exit"
const val SAFETY_ALERT_LONG_STOP = "Long Stop"

const val SAFETY_TRIGGER_PASSENGER = "Passenger"
const val SAFETY_TRIGGER_CAPTAIN = "Captain"

const val SAFETY_STATUS_ACTIVE = "ACTIVE"
const val SAFETY_STATUS_RESOLVED = "RESOLVED"

const val ROUTE_DEVIATION_THRESHOLD_METERS = 500.0
const val LONG_STOP_MOVEMENT_THRESHOLD_METERS = 20.0
const val LONG_STOP_DURATION_MS = 180_000L // 3 minutes
const val SAFETY_CHECK_AUTO_ESCALATION_SECONDS = 30
const val SAFETY_CHECK_COOLDOWN_MS = 120_000L // 2 minutes after "Yes, I'm Safe"

@Keep
@IgnoreExtraProperties
data class SafetyAlert(
    val id: String = "",
    val rideId: String = "",
    val alertType: String = SAFETY_ALERT_SOS,
    val triggeredBy: String = SAFETY_TRIGGER_PASSENGER,
    val passengerName: String = "",
    val passengerPhone: String = "",
    val captainName: String = "",
    val captainPhone: String = "",
    val vehicleNumber: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val timestamp: Long = 0L,
    val status: String = SAFETY_STATUS_ACTIVE
) {
    val isActive: Boolean
        get() = status.equals(SAFETY_STATUS_ACTIVE, ignoreCase = true)
}

data class SafetyRadarTrackerState(
    val rideId: String = "",
    val stationaryAnchor: GeoPoint? = null,
    val stationarySinceMs: Long = 0L,
    val lastSafeDismissedAtMs: Long = 0L,
    val lastDismissedAlertType: String? = null
)

data class SafetyRadarEvaluation(
    val triggeredAlertType: String? = null,
    val deviationMeters: Double = 0.0,
    val stationaryDurationMs: Long = 0L,
    val nextState: SafetyRadarTrackerState
)

object SafetyRadarEngine {

    /**
     * Returns true when coordinates fall outside the configured Bijnor District KML service boundary.
     */
    fun isOutsideKmlServiceBoundary(lat: Double, lng: Double): Boolean {
        if (lat.isNaN() || lng.isNaN() || (lat == 0.0 && lng == 0.0)) return false
        return !BijnorGeoFence.isInsideBijnorPolygon(lat, lng)
    }

    /**
     * Computes the minimum perpendicular distance in meters from [point] to any segment
     * of the planned [routePoints] polyline.
     */
    fun distanceToRouteMeters(point: GeoPoint, routePoints: List<GeoPoint>): Double {
        if (routePoints.isEmpty()) return 0.0
        if (routePoints.size == 1) {
            return BijnorGeoFence.calculateStraightDistanceMeters(
                point.latitude,
                point.longitude,
                routePoints[0].latitude,
                routePoints[0].longitude
            )
        }
        var minMeters = Double.POSITIVE_INFINITY
        for (i in 0 until routePoints.size - 1) {
            val d = pointToSegmentDistanceMeters(point, routePoints[i], routePoints[i + 1])
            if (d < minMeters) minMeters = d
        }
        return if (minMeters.isFinite()) minMeters else 0.0
    }

    /**
     * Accurate local flat-earth projection for point-to-segment distance at district scale.
     */
    internal fun pointToSegmentDistanceMeters(p: GeoPoint, a: GeoPoint, b: GeoPoint): Double {
        val metersPerDegLat = 111_320.0
        val refLatRad = Math.toRadians((a.latitude + b.latitude) * 0.5)
        val metersPerDegLng = 111_320.0 * cos(refLatRad).coerceAtLeast(0.01)

        val ax = 0.0
        val ay = 0.0
        val bx = (b.longitude - a.longitude) * metersPerDegLng
        val by = (b.latitude - a.latitude) * metersPerDegLat
        val px = (p.longitude - a.longitude) * metersPerDegLng
        val py = (p.latitude - a.latitude) * metersPerDegLat

        val dx = bx - ax
        val dy = by - ay
        val segLenSq = dx * dx + dy * dy
        if (segLenSq <= 1e-6) {
            return hypot(px - ax, py - ay)
        }
        val t = min(1.0, max(0.0, ((px - ax) * dx + (py - ay) * dy) / segLenSq))
        val projX = ax + t * dx
        val projY = ay + t * dy
        return hypot(px - projX, py - projY)
    }

    /**
     * Evaluates a live GPS sample during an ongoing ride against:
     * 1. KML Service Area Boundary Exit
     * 2. Route Deviation (> 500m from planned route)
     * 3. Unusual Long Stop (< 20m movement for > 3 minutes)
     */
    fun evaluateSample(
        rideId: String,
        currentPoint: GeoPoint,
        plannedRoute: List<GeoPoint>,
        pickupPoint: GeoPoint?,
        dropPoint: GeoPoint?,
        nowMs: Long,
        previousState: SafetyRadarTrackerState
    ): SafetyRadarEvaluation {
        if (currentPoint.latitude.isNaN() || currentPoint.longitude.isNaN() ||
            (currentPoint.latitude == 0.0 && currentPoint.longitude == 0.0)
        ) {
            return SafetyRadarEvaluation(nextState = previousState)
        }

        // Reset tracker cleanly when a new ride starts
        val baseState = if (previousState.rideId != rideId) {
            SafetyRadarTrackerState(
                rideId = rideId,
                stationaryAnchor = currentPoint,
                stationarySinceMs = nowMs
            )
        } else {
            previousState
        }

        // Update stationary stop tracking
        val anchor = baseState.stationaryAnchor
        val (updatedAnchor, updatedSinceMs) = if (anchor == null || baseState.stationarySinceMs <= 0L) {
            currentPoint to nowMs
        } else {
            val movedMeters = BijnorGeoFence.calculateStraightDistanceMeters(
                anchor.latitude,
                anchor.longitude,
                currentPoint.latitude,
                currentPoint.longitude
            )
            if (movedMeters >= LONG_STOP_MOVEMENT_THRESHOLD_METERS) {
                currentPoint to nowMs
            } else {
                anchor to baseState.stationarySinceMs
            }
        }
        val stationaryDurationMs = (nowMs - updatedSinceMs).coerceAtLeast(0L)

        val nextState = baseState.copy(
            stationaryAnchor = updatedAnchor,
            stationarySinceMs = updatedSinceMs
        )

        val effectiveRoute = when {
            plannedRoute.size >= 2 -> plannedRoute
            pickupPoint != null && dropPoint != null -> listOf(pickupPoint, dropPoint)
            else -> emptyList()
        }
        val deviationMeters = if (effectiveRoute.size >= 2) {
            distanceToRouteMeters(currentPoint, effectiveRoute)
        } else {
            0.0
        }

        val candidateAlert = when {
            isOutsideKmlServiceBoundary(currentPoint.latitude, currentPoint.longitude) ->
                SAFETY_ALERT_KML_BOUNDARY_EXIT
            effectiveRoute.size >= 2 && deviationMeters > ROUTE_DEVIATION_THRESHOLD_METERS ->
                SAFETY_ALERT_ROUTE_DEVIATION
            stationaryDurationMs >= LONG_STOP_DURATION_MS ->
                SAFETY_ALERT_LONG_STOP
            else -> null
        }

        // Suppress duplicate re-prompts for the same anomaly during cooldown after user confirmed "Yes, I'm Safe"
        val inSameAlertCooldown = candidateAlert != null &&
            candidateAlert == nextState.lastDismissedAlertType &&
            nextState.lastSafeDismissedAtMs > 0L &&
            (nowMs - nextState.lastSafeDismissedAtMs) < SAFETY_CHECK_COOLDOWN_MS

        return SafetyRadarEvaluation(
            triggeredAlertType = if (inSameAlertCooldown) null else candidateAlert,
            deviationMeters = deviationMeters,
            stationaryDurationMs = stationaryDurationMs,
            nextState = nextState
        )
    }

    /**
     * Marks the active check as safe, starts cooldown, and resets stationary anchor to current position.
     */
    fun recordSafeConfirmation(
        state: SafetyRadarTrackerState,
        alertType: String,
        currentPoint: GeoPoint,
        nowMs: Long
    ): SafetyRadarTrackerState = state.copy(
        stationaryAnchor = currentPoint,
        stationarySinceMs = nowMs,
        lastSafeDismissedAtMs = nowMs,
        lastDismissedAlertType = alertType
    )

    fun buildSafetyAlertPayload(alert: SafetyAlert, timestampValue: Any): Map<String, Any?> = mapOf(
        "rideId" to alert.rideId,
        "alertType" to alert.alertType,
        "triggeredBy" to alert.triggeredBy,
        "passengerName" to alert.passengerName.take(80),
        "passengerPhone" to alert.passengerPhone.take(24),
        "captainName" to alert.captainName.take(80),
        "captainPhone" to alert.captainPhone.take(24),
        "vehicleNumber" to alert.vehicleNumber.take(24),
        "latitude" to alert.latitude,
        "longitude" to alert.longitude,
        "timestamp" to timestampValue,
        "status" to alert.status
    )

    fun buildWhatsAppLiveRideMessage(
        ride: SawariRide,
        latitude: Double,
        longitude: Double,
        isCaptain: Boolean
    ): String {
        val mapsLink = "https://maps.google.com/?q=$latitude,$longitude"
        val captainName = ride.captainName.ifBlank { "Sawari Captain" }
        val vehicleNo = ride.captainVehicleNumber.ifBlank { "N/A" }
        val rideId = ride.id.ifBlank { "ACTIVE_RIDE" }
        val senderRole = if (isCaptain) "Sawari Captain" else "Sawari Passenger"
        return buildString {
            appendLine("Sawari Live Ride Safety Share ($senderRole)")
            appendLine("Ride ID: $rideId")
            appendLine("Captain: $captainName")
            appendLine("Vehicle No: $vehicleNo")
            if (ride.pickupAddress.isNotBlank() && ride.dropAddress.isNotBlank()) {
                appendLine("Route: ${ride.pickupAddress} -> ${ride.dropAddress}")
            }
            append("Live Location: $mapsLink")
        }
    }

    fun openWhatsAppLiveRideShare(context: Context, message: String) {
        val whatsappIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            setPackage("com.whatsapp")
            putExtra(Intent.EXTRA_TEXT, message)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(whatsappIntent)
        } catch (_: ActivityNotFoundException) {
            val encoded = Uri.encode(message)
            val waWebIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/?text=$encoded")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(waWebIntent)
            } catch (_: Exception) {
                val fallback = Intent.createChooser(
                    Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, message)
                    },
                    "Share Live Ride"
                ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                runCatching { context.startActivity(fallback) }
            }
        }
    }

    fun openPhoneDialer(context: Context, phone: String) {
        val clean = phone.filter { it.isDigit() || it == '+' }
        if (clean.isBlank()) return
        val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(dialIntent) }
    }

    fun openMapAtCoordinates(context: Context, latitude: Double, longitude: Double, label: String) {
        val encodedLabel = Uri.encode(label.ifBlank { "Sawari Safety Alert" })
        val geoUri = Uri.parse("geo:$latitude,$longitude?q=$latitude,$longitude($encodedLabel)")
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(mapIntent)
        } catch (_: ActivityNotFoundException) {
            val browserUri = Uri.parse("https://maps.google.com/?q=$latitude,$longitude")
            runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, browserUri).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }
        }
    }
}
