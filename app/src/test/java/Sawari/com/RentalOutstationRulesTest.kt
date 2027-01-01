package Sawari.com

import Sawari.com.model.buildOutstationCitySuggestions
import Sawari.com.model.defaultOutstationRoutes
import Sawari.com.model.detectOutstationDestination
import Sawari.com.model.isBijnorDistrictTownName
import Sawari.com.model.isInsideBijnorDistrictQuery
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RentalOutstationRulesTest {

    private val routes = defaultOutstationRoutes()

    @Test
    fun destinationsInsideBijnorDistrict_stayInRentalLocalMode() {
        assertNull(detectOutstationDestination("Shakti Chowk, Bijnor", routes))
        assertNull(detectOutstationDestination("Bijnor Railway Station", routes))
        assertNull(detectOutstationDestination("Meerut Road, Bijnor", routes))
        assertNull(detectOutstationDestination("Najibabad Road, Civil Lines", routes))
        assertNull(detectOutstationDestination("Nagina Road", routes))
        assertNull(detectOutstationDestination("Chandpur Chungi", routes))

        assertNull(detectOutstationDestination("Najibabad", routes))
        assertNull(detectOutstationDestination("Dhampur", routes))
        assertNull(detectOutstationDestination("Nagina", routes))
        assertNull(detectOutstationDestination("Chandpur", routes))
        assertNull(detectOutstationDestination("Kiratpur", routes))
        assertNull(detectOutstationDestination("Seohara", routes))
        assertNull(detectOutstationDestination("Nehtaur", routes))
        assertNull(detectOutstationDestination("Haldaur", routes))
        assertNull(detectOutstationDestination("Noorpur", routes))
        assertNull(detectOutstationDestination("Mandawar", routes))
        assertNull(detectOutstationDestination("Afzalgarh", routes))
    }

    @Test
    fun destinationsOutsideBijnorDistrict_autoSwitchToOutstationAndMatchRoute() {
        val haridwar = detectOutstationDestination("Haridwar Bus Stand", routes)
        assertNotNull(haridwar)
        assertEquals("Haridwar", haridwar?.cityLabel)
        assertEquals("out_haridwar", haridwar?.matchedRoute?.id)

        val meerut = detectOutstationDestination("Meerut Cantt", routes)
        assertNotNull(meerut)
        assertEquals("Meerut", meerut?.cityLabel)
        assertEquals("out_meerut", meerut?.matchedRoute?.id)

        val kotdwar = detectOutstationDestination("Kotdwar", routes)
        assertNotNull(kotdwar)
        assertEquals("Kotdwar", kotdwar?.cityLabel)
        assertEquals("out_kotdwar", kotdwar?.matchedRoute?.id)

        val nainital = detectOutstationDestination("Nainital Mall Road", routes)
        assertNotNull(nainital)
        assertEquals("Nainital", nainital?.cityLabel)
    }

    @Test
    fun outstationDropSuggestions_excludeAllBijnorDistrictTowns() {
        val suggestions = buildOutstationCitySuggestions(routes)
        assertTrue(suggestions.isNotEmpty())
        val names = suggestions.map { it.cityName.lowercase() }
        assertTrue(names.contains("haridwar"))
        assertTrue(names.contains("meerut"))
        assertTrue(names.contains("kotdwar"))
        assertTrue(names.contains("dehradun"))
        assertTrue(names.contains("nainital"))

        listOf(
            "bijnor", "kiratpur", "nehtaur", "nagina", "chandpur",
            "najibabad", "noorpur", "dhampur", "afzalgarh", "mandawar",
            "seohara", "haldaur"
        ).forEach { localTown ->
            assertFalse(
                "Expected Bijnor town '$localTown' to be excluded from outstation suggestions",
                names.any { isBijnorDistrictTownName(it) && it.contains(localTown) }
            )
        }
    }

    @Test
    fun insideBijnorDistrictQuery_blocksLocalPlacesAndAllowsOutstationCities() {
        val localPlaces = listOf("Shakti Chowk, Bijnor", "Civil Lines, Bijnor", "Sadar Bazar, Bijnor")

        // Must be rejected with "Please enter outstation name"
        assertTrue(isInsideBijnorDistrictQuery("Bijnor", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Sadar Bazar", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Najibabad", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Najibabad, Katpur", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Shakti Chowk", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Civil Lines", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("District Hospital", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Bijnor Railway Station", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Meerut Road, Bijnor", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Dhampur", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Chandpur", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Nagina", routes, localPlaces))
        assertTrue(isInsideBijnorDistrictQuery("Kiratpur", routes, localPlaces))

        // Valid outstation cities must be allowed
        assertFalse(isInsideBijnorDistrictQuery("Haridwar", routes, localPlaces))
        assertFalse(isInsideBijnorDistrictQuery("Haridwar Bus Stand", routes, localPlaces))
        assertFalse(isInsideBijnorDistrictQuery("Meerut", routes, localPlaces))
        assertFalse(isInsideBijnorDistrictQuery("Meerut Cantt", routes, localPlaces))
        assertFalse(isInsideBijnorDistrictQuery("Kotdwar", routes, localPlaces))
        assertFalse(isInsideBijnorDistrictQuery("Dehradun", routes, localPlaces))
        assertFalse(isInsideBijnorDistrictQuery("New Delhi", routes, localPlaces))
        assertFalse(isInsideBijnorDistrictQuery("Nainital", routes, localPlaces))
    }
}
