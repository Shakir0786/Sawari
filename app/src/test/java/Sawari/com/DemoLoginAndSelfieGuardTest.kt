package Sawari.com

import Sawari.com.model.DEFAULT_DEMO_CAPTAIN_PHONE
import Sawari.com.model.DEFAULT_DEMO_OTP
import Sawari.com.model.DEFAULT_DEMO_USER_PHONE
import Sawari.com.model.DemoLoginSettings
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.verification.CaptainFaceVerifier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoLoginAndSelfieGuardTest {

    @Test
    fun demoLoginSettings_defaultEnabledUntilAdminDisables() {
        val defaultCfg = DemoLoginSettings()
        assertTrue(defaultCfg.userEnabled)
        assertTrue(defaultCfg.captainEnabled)
        assertEquals(DEFAULT_DEMO_USER_PHONE, defaultCfg.normalizedUserPhone)
        assertEquals(DEFAULT_DEMO_CAPTAIN_PHONE, defaultCfg.normalizedCaptainPhone)
        assertEquals(DEFAULT_DEMO_OTP, defaultCfg.normalizedUserOtp)
        assertEquals(DEFAULT_DEMO_OTP, defaultCfg.normalizedCaptainOtp)

        assertTrue(defaultCfg.matchesDemoPhone("9090909090", isUser = true))
        assertTrue(defaultCfg.matchesDemoOtp("9090909090", "123456", isUser = true))
        assertTrue(defaultCfg.matchesDemoPhone("9191919191", isUser = false))
        assertTrue(defaultCfg.matchesDemoOtp("9191919191", "123456", isUser = false))

        val disabledCfg = defaultCfg.copy(userEnabled = false, captainEnabled = false)
        assertFalse(disabledCfg.matchesDemoPhone("9090909090", isUser = true))
        assertFalse(disabledCfg.matchesDemoOtp("9090909090", "123456", isUser = true))
        assertFalse(disabledCfg.matchesDemoPhone("9191919191", isUser = false))
        assertFalse(disabledCfg.matchesDemoOtp("9191919191", "123456", isUser = false))
    }

    @Test
    fun demoLoginSettings_enforcesRoleIsolationAndExactOtp() {
        val cfg = DemoLoginSettings(
            userEnabled = true,
            userPhone = "9090909090",
            userOtp = "123456",
            captainEnabled = true,
            captainPhone = "+91 9191919191",
            captainOtp = "123456"
        )

        // Exact matches succeed on correct portal
        assertTrue(cfg.matchesDemoPhone("+91 9090909090", isUser = true))
        assertTrue(cfg.matchesDemoOtp("9090909090", "123456", isUser = true))
        assertTrue(cfg.matchesDemoPhone("9191919191", isUser = false))
        assertTrue(cfg.matchesDemoOtp("9191919191", "123456", isUser = false))

        // Cross-portal rejected
        assertFalse(cfg.matchesDemoPhone("9090909090", isUser = false))
        assertFalse(cfg.matchesDemoPhone("9191919191", isUser = true))

        // Normal numbers & wrong OTP rejected
        assertFalse(cfg.matchesDemoPhone("9876543210", isUser = true))
        assertFalse(cfg.matchesDemoOtp("9090909090", "654321", isUser = true))
        assertFalse(cfg.matchesDemoOtp("9191919191", "12345", isUser = false))
    }

    @Test
    fun featureConfig_onDutySelfieDefaultsEnabled() {
        assertTrue(SawariFeatureConfig().onDutySelfieEnabled)
        assertFalse(SawariFeatureConfig(onDutySelfieEnabled = false).onDutySelfieEnabled)
    }

    @Test
    fun facialLandmarks_acceptsRealFaceAndRejectsBackgroundNoise() {
        // Normal upright face inside 100..300 x 100..320 bounding box
        assertTrue(
            CaptainFaceVerifier.hasValidHumanFacialLandmarks(
                leftEyeX = 160f,
                leftEyeY = 170f,
                rightEyeX = 240f,
                rightEyeY = 172f,
                noseX = 200f,
                noseY = 230f,
                boxLeft = 100f,
                boxTop = 100f,
                boxRight = 300f,
                boxBottom = 320f
            )
        )

        // Nose above eyes (nonsense background texture)
        assertFalse(
            CaptainFaceVerifier.hasValidHumanFacialLandmarks(
                leftEyeX = 160f,
                leftEyeY = 220f,
                rightEyeX = 240f,
                rightEyeY = 220f,
                noseX = 200f,
                noseY = 170f,
                boxLeft = 100f,
                boxTop = 100f,
                boxRight = 300f,
                boxBottom = 320f
            )
        )

        // Collapsed eye separation
        assertFalse(
            CaptainFaceVerifier.hasValidHumanFacialLandmarks(
                leftEyeX = 195f,
                leftEyeY = 170f,
                rightEyeX = 205f,
                rightEyeY = 170f,
                noseX = 200f,
                noseY = 230f,
                boxLeft = 100f,
                boxTop = 100f,
                boxRight = 300f,
                boxBottom = 320f
            )
        )

        // Landmark outside detected bounding box
        assertFalse(
            CaptainFaceVerifier.hasValidHumanFacialLandmarks(
                leftEyeX = 40f,
                leftEyeY = 170f,
                rightEyeX = 240f,
                rightEyeY = 170f,
                noseX = 200f,
                noseY = 230f,
                boxLeft = 100f,
                boxTop = 100f,
                boxRight = 300f,
                boxBottom = 320f
            )
        )
    }
}
