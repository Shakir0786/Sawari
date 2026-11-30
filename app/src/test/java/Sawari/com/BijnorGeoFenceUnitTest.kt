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
}
