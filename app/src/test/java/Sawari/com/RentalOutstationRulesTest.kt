package Sawari.com

import Sawari.com.model.defaultOutstationRoutes
import Sawari.com.model.detectOutstationDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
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

        // Towns strictly inside Bijnor District must stay in Rental/Local mode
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
}
