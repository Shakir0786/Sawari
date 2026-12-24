package Sawari.com

import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.VehicleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class CaptainPickupNavigationUnitTest {

    @Test
    fun cardinalDirectionsMatchCompassBearings() {
        assertEquals("north", BijnorGeoFence.bearingToCardinalDirection(0.0))
        assertEquals("north", BijnorGeoFence.bearingToCardinalDirection(350.0))
        assertEquals("northeast", BijnorGeoFence.bearingToCardinalDirection(45.0))
        assertEquals("east", BijnorGeoFence.bearingToCardinalDirection(90.0))
        assertEquals("southeast", BijnorGeoFence.bearingToCardinalDirection(135.0))
        assertEquals("south", BijnorGeoFence.bearingToCardinalDirection(180.0))
        assertEquals("southwest", BijnorGeoFence.bearingToCardinalDirection(225.0))
        assertEquals("west", BijnorGeoFence.bearingToCardinalDirection(270.0))
        assertEquals("northwest", BijnorGeoFence.bearingToCardinalDirection(315.0))
    }

    @Test
    fun headingInstructionCalculatesRealBearingFromCoordinates() {
        // From Bijnor City (29.3724, 78.1358) northeast toward Najibabad (29.6137, 78.3435)
        val instruction = BijnorGeoFence.formatNavigationHeadingInstruction(
            fromLat = 29.3724,
            fromLng = 78.1358,
            toLat = 29.6137,
            toLng = 78.3435
        )
        assertEquals("Head northeast", instruction)

        // Heading due south
        val southInstruction = BijnorGeoFence.formatNavigationHeadingInstruction(
            fromLat = 29.5000,
            fromLng = 78.3000,
            toLat = 29.2000,
            toLng = 78.3000
        )
        assertEquals("Head south", southInstruction)
    }

    @Test
    fun pickupEtaReturnsZeroWithinArrivalProximityAndPositiveOutside() {
        val arrivedEta = BijnorGeoFence.calculatePickupNavEtaMinutes(
            straightDistanceMeters = 120.0,
            osrmDurationMinutes = 2L,
            vehicleType = VehicleType.BIKE
        )
        assertEquals(0L, arrivedEta)

        val enRouteEta = BijnorGeoFence.calculatePickupNavEtaMinutes(
            straightDistanceMeters = 3100.0,
            osrmDurationMinutes = 8L,
            vehicleType = VehicleType.BIKE
        )
        assertEquals(8L, enRouteEta)

        val fallbackEta = BijnorGeoFence.calculatePickupNavEtaMinutes(
            straightDistanceMeters = 2500.0,
            osrmDurationMinutes = null,
            vehicleType = VehicleType.BIKE
        )
        assertTrue(fallbackEta >= 1L)
    }

    @Test
    fun navigationEtaClockFormatsLowercaseAmPm() {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 15)
            set(Calendar.MINUTE, 15)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val formatted = BijnorGeoFence.formatNavigationEtaClock(etaMinutes = 8L, nowMillis = cal.timeInMillis)
        assertEquals("3:23 pm".lowercase(Locale.US), formatted)
    }

    @Test
    fun orderCompleteDistanceAndDurationFormatsExactAndFallback() {
        val exact = BijnorGeoFence.formatRideDistanceAndDurationLabel(
            distanceKm = 3.26,
            rideStartedAt = 1_000_000L,
            completedAt = 1_000_000L + 107_000L,
            fallbackEtaMinutes = 8L
        )
        assertEquals("3.26 km • 1.47 min", exact)

        val fallback = BijnorGeoFence.formatRideDistanceAndDurationLabel(
            distanceKm = 2.5,
            rideStartedAt = 0L,
            completedAt = 0L,
            fallbackEtaMinutes = 7L
        )
        assertEquals("2.50 km • 7 min", fallback)
    }
}
