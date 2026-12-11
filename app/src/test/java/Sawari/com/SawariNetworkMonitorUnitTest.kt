package Sawari.com

import Sawari.com.util.InternetConnectionStatus
import Sawari.com.util.resolveInternetConnectionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SawariNetworkMonitorUnitTest {

    @Test
    fun noActiveNetwork_returnsNoNetworkAndBlocksApp() {
        val status = resolveInternetConnectionStatus(
            hasActiveNetwork = false,
            hasInternetCapability = false,
            isValidated = false
        )
        assertEquals(InternetConnectionStatus.NO_NETWORK, status)
        assertFalse(status.isOnline)
    }

    @Test
    fun deadWifiOrHotspotWithoutValidation_blocksAppAgainstOfflineFraud() {
        val status = resolveInternetConnectionStatus(
            hasActiveNetwork = true,
            hasInternetCapability = true,
            isValidated = false,
            isCaptivePortal = false
        )
        assertEquals(InternetConnectionStatus.NO_INTERNET_ACCESS, status)
        assertFalse(status.isOnline)
    }

    @Test
    fun captivePortalWifiWithoutLogin_blocksApp() {
        val status = resolveInternetConnectionStatus(
            hasActiveNetwork = true,
            hasInternetCapability = true,
            isValidated = true,
            isCaptivePortal = true
        )
        assertEquals(InternetConnectionStatus.NO_INTERNET_ACCESS, status)
        assertFalse(status.isOnline)
    }

    @Test
    fun networkWithoutInternetCapability_blocksApp() {
        val status = resolveInternetConnectionStatus(
            hasActiveNetwork = true,
            hasInternetCapability = false,
            isValidated = true
        )
        assertEquals(InternetConnectionStatus.NO_INTERNET_ACCESS, status)
        assertFalse(status.isOnline)
    }

    @Test
    fun activeValidatedInternetConnection_allowsApp() {
        val status = resolveInternetConnectionStatus(
            hasActiveNetwork = true,
            hasInternetCapability = true,
            isValidated = true,
            isCaptivePortal = false
        )
        assertEquals(InternetConnectionStatus.ONLINE, status)
        assertTrue(status.isOnline)
    }
}
