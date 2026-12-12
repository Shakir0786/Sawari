package Sawari.com

import Sawari.com.util.DeviceLoginDecision
import Sawari.com.util.DeviceTrustHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceTrustLoginUnitTest {

    @Test
    fun sameTrustedDevice_allowsDirectLoginWithoutOtp() {
        val deviceA = DeviceTrustHelper.hashRawDeviceSeed("android-device-seed-A-123456")
        val decision = DeviceTrustHelper.evaluateDeviceLoginPolicy(
            registeredTrustedDeviceId = deviceA,
            currentDeviceId = deviceA
        )
        assertEquals(DeviceLoginDecision.ALLOW_DIRECT_LOGIN, decision)
    }

    @Test
    fun differentDevice_requiresOtpVerification() {
        val deviceA = DeviceTrustHelper.hashRawDeviceSeed("android-device-seed-A-123456")
        val deviceB = DeviceTrustHelper.hashRawDeviceSeed("android-device-seed-B-987654")
        assertNotEquals(deviceA, deviceB)

        val decision = DeviceTrustHelper.evaluateDeviceLoginPolicy(
            registeredTrustedDeviceId = deviceA,
            currentDeviceId = deviceB
        )
        assertEquals(DeviceLoginDecision.REQUIRE_OTP_VERIFICATION, decision)
    }

    @Test
    fun unregisteredOrBlankTrustedDevice_failsClosedAndRequiresOtp() {
        val deviceA = DeviceTrustHelper.hashRawDeviceSeed("android-device-seed-A-123456")

        assertEquals(
            DeviceLoginDecision.REQUIRE_OTP_VERIFICATION,
            DeviceTrustHelper.evaluateDeviceLoginPolicy(registeredTrustedDeviceId = "", currentDeviceId = deviceA)
        )
        assertEquals(
            DeviceLoginDecision.REQUIRE_OTP_VERIFICATION,
            DeviceTrustHelper.evaluateDeviceLoginPolicy(registeredTrustedDeviceId = null, currentDeviceId = deviceA)
        )
        assertEquals(
            DeviceLoginDecision.REQUIRE_OTP_VERIFICATION,
            DeviceTrustHelper.evaluateDeviceLoginPolicy(registeredTrustedDeviceId = deviceA, currentDeviceId = "")
        )
    }

    @Test
    fun hashRawDeviceSeed_isDeterministicAndDoesNotExposeRawId() {
        val rawId = "a1b2c3d4e5f60718"
        val hash1 = DeviceTrustHelper.hashRawDeviceSeed(rawId)
        val hash2 = DeviceTrustHelper.hashRawDeviceSeed(rawId)

        assertEquals(hash1, hash2)
        assertTrue(hash1.startsWith("dev_"))
        assertEquals(36, hash1.length)
        assertTrue(!hash1.contains(rawId, ignoreCase = true))
    }

    @Test
    fun activeSession_forcesAutoLogoutWhenAnotherDeviceLogsIn() {
        val deviceA = DeviceTrustHelper.hashRawDeviceSeed("phone-A-unique")
        val deviceB = DeviceTrustHelper.hashRawDeviceSeed("phone-B-unique")

        // Same device stays logged in
        assertEquals(
            false,
            DeviceTrustHelper.shouldForceLogoutForOtherDevice(
                remoteTrustedDeviceId = deviceA,
                currentDeviceId = deviceA
            )
        )

        // Another device logged in -> immediate auto-logout on Device A
        assertEquals(
            true,
            DeviceTrustHelper.shouldForceLogoutForOtherDevice(
                remoteTrustedDeviceId = deviceB,
                currentDeviceId = deviceA
            )
        )

        // Legacy blank remote device ID does not falsely kick an already active session
        assertEquals(
            false,
            DeviceTrustHelper.shouldForceLogoutForOtherDevice(
                remoteTrustedDeviceId = "",
                currentDeviceId = deviceA
            )
        )
    }
}
