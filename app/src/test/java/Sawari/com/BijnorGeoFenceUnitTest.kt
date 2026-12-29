package Sawari.com

import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.VehicleType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BijnorGeoFenceUnitTest {
    @Test
    fun bijnorDistrictBoundsAcceptInsideAndRejectOutside() {
        // Inside Bijnor District center
        assertTrue(BijnorGeoFence.isInsideBijnorBounds(29.3724, 78.3700))
        assertTrue(BijnorGeoFence.isInsideBijnorPolygon(29.3724, 78.3700))

        // Outside Bijnor District (Delhi & Meerut)
        assertFalse(BijnorGeoFence.isInsideBijnorBounds(28.6139, 77.2090))
        assertFalse(BijnorGeoFence.isInsideBijnorBounds(28.9845, 77.7064))
    }

    @Test
    fun fareCalculationAppliesBasePlusPerKmWithoutHiddenMargins() {
        val distKm = BijnorGeoFence.calculateRoadDistanceKm(29.3724, 78.1358, 29.4050, 78.4200)
        assertTrue(distKm > 10.0)
        val bikeFare = BijnorGeoFence.calculateFareInr(VehicleType.BIKE, 10.0)
        assertEquals(90L, bikeFare) // 20 + 10*7
        val cabFare = BijnorGeoFence.calculateFareInr(VehicleType.MINI_CAB, 10.0)
        assertEquals(200L, cabFare) // 80 + 10*12
    }

    @Test
    fun formatProminentLocalLabelStripsAdministrativeAndNoiseNames() {
        val result = BijnorGeoFence.formatProminentLocalLabel(
            candidates = listOf(
                "Unnamed Road",
                "94CP+XW",
                "Bijnor Tehsil",
                "District Bijnor",
                "Shastri Chowk",
                "Civil Lines",
                "Uttar Pradesh",
                "246701",
                "India"
            ),
            lat = 29.3724,
            lng = 78.1358,
            isPickup = true
        )
        assertEquals("Shastri Chowk, Civil Lines", result)
        assertFalse(result.contains("Tehsil", ignoreCase = true))
        assertFalse(result.contains("District", ignoreCase = true))
        assertFalse(result.contains("Uttar Pradesh", ignoreCase = true))
        assertFalse(result.contains("246701"))
    }

    @Test
    fun formatProminentLocalLabelFallsBackToNearestProminentLandmarkWhenOnlyAdminTokensProvided() {
        val fallback = BijnorGeoFence.formatProminentLocalLabel(
            candidates = listOf("Bijnor Tehsil, District Bijnor, Uttar Pradesh, 246701, India"),
            lat = 29.3726,
            lng = 78.1356,
            isPickup = true
        )
        assertTrue(fallback.isNotBlank())
        assertFalse(fallback.contains("Tehsil", ignoreCase = true))
        assertFalse(fallback.contains("Uttar Pradesh", ignoreCase = true))
    }
}

