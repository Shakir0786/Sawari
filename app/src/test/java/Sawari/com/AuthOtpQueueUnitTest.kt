package Sawari.com

import Sawari.com.model.generateFourDigitOtp
import Sawari.com.model.validateFourDigitPickupOtp
import Sawari.com.util.AUTH_OTP_RESEND_COOLDOWN_SEC
import Sawari.com.util.AUTH_OTP_TTL_MS
import Sawari.com.util.AuthOtpQueueHelper
import Sawari.com.util.AuthOtpValidationResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AuthOtpQueueUnitTest {

    @Test
    fun generatedOtp_isAlwaysSixNumericDigits() {
        repeat(100) {
            val otp = AuthOtpQueueHelper.generateSixDigitOtp()
            assertEquals(6, otp.length)
            assertTrue(otp.all { it.isDigit() })
            assertTrue(otp.toInt() in 100_000..999_999)
        }
    }

    @Test
    fun payloadBuilders_produceExactAuthAndSmsQueueSchemas() {
        val now = 1_700_000_000_000L
        val authPayload = AuthOtpQueueHelper.buildAuthOtpRequestPayload(
            otp = "123456",
            role = "user",
            nowMillis = now
        )
        assertEquals("123456", authPayload["otp"])
        assertEquals("USER", authPayload["role"])
        assertEquals(now + AUTH_OTP_TTL_MS, authPayload["expiresAt"])
        assertEquals(false, authPayload["verified"])
        assertEquals(300_000L, AUTH_OTP_TTL_MS)
        assertEquals(300, AUTH_OTP_RESEND_COOLDOWN_SEC)

        val smsPayload = AuthOtpQueueHelper.buildSmsGatewayQueuePayload(
            normalizedPhone = "+91 98765-43210",
            otp = "123456",
            createdAtValue = now
        )
        assertEquals("+919876543210", smsPayload["phone"])
        assertEquals("Your Sawari login/signup OTP is 123456. Valid for 5 minutes.", smsPayload["message"])
        assertEquals("PENDING", smsPayload["status"])
        assertEquals(now, smsPayload["createdAt"])
    }

    @Test
    fun validateOtpRecord_acceptsValidUnexpiredOtpAndRejectsInvalidOrExpiredOrUsed() {
        val now = 1_700_000_000_000L
        val expiresAt = now + AUTH_OTP_TTL_MS

        val validResult = AuthOtpQueueHelper.validateOtpRecord(
            enteredOtp = "654321",
            expectedRole = "CAPTAIN",
            storedOtp = "654321",
            storedRole = "CAPTAIN",
            verified = false,
            expiresAt = expiresAt,
            nowMillis = now + 60_000L
        )
        assertTrue(validResult is AuthOtpValidationResult.Valid)

        val wrongOtpResult = AuthOtpQueueHelper.validateOtpRecord(
            enteredOtp = "111111",
            expectedRole = "CAPTAIN",
            storedOtp = "654321",
            storedRole = "CAPTAIN",
            verified = false,
            expiresAt = expiresAt,
            nowMillis = now + 60_000L
        )
        assertTrue(wrongOtpResult is AuthOtpValidationResult.Invalid)
        assertTrue((wrongOtpResult as AuthOtpValidationResult.Invalid).errorMessage.contains("Invalid OTP"))

        val expiredResult = AuthOtpQueueHelper.validateOtpRecord(
            enteredOtp = "654321",
            expectedRole = "CAPTAIN",
            storedOtp = "654321",
            storedRole = "CAPTAIN",
            verified = false,
            expiresAt = expiresAt,
            nowMillis = expiresAt
        )
        assertTrue(expiredResult is AuthOtpValidationResult.Invalid)
        assertTrue((expiredResult as AuthOtpValidationResult.Invalid).errorMessage.contains("expired"))

        val reusedResult = AuthOtpQueueHelper.validateOtpRecord(
            enteredOtp = "654321",
            expectedRole = "CAPTAIN",
            storedOtp = "654321",
            storedRole = "CAPTAIN",
            verified = true,
            expiresAt = expiresAt,
            nowMillis = now + 10_000L
        )
        assertTrue(reusedResult is AuthOtpValidationResult.Invalid)
        assertTrue((reusedResult as AuthOtpValidationResult.Invalid).errorMessage.contains("already been used"))

        val roleMismatchResult = AuthOtpQueueHelper.validateOtpRecord(
            enteredOtp = "654321",
            expectedRole = "USER",
            storedOtp = "654321",
            storedRole = "CAPTAIN",
            verified = false,
            expiresAt = expiresAt,
            nowMillis = now + 10_000L
        )
        assertTrue(roleMismatchResult is AuthOtpValidationResult.Invalid)
    }

    @Test
    fun rideStartFourDigitOtpRemainsUntouched() {
        val rideOtp = generateFourDigitOtp()
        assertEquals(4, rideOtp.length)
        assertTrue(validateFourDigitPickupOtp(rideOtp, rideOtp))
        assertFalse(validateFourDigitPickupOtp(rideOtp, "0000"))
    }

    @Test
    fun formatOtpResendCountdown_formatsFiveMinuteCountdownCleanly() {
        assertEquals("05:00", AuthOtpQueueHelper.formatOtpResendCountdown(300))
        assertEquals("04:59", AuthOtpQueueHelper.formatOtpResendCountdown(299))
        assertEquals("01:05", AuthOtpQueueHelper.formatOtpResendCountdown(65))
        assertEquals("00:09", AuthOtpQueueHelper.formatOtpResendCountdown(9))
        assertEquals("00:00", AuthOtpQueueHelper.formatOtpResendCountdown(0))
        assertEquals("00:00", AuthOtpQueueHelper.formatOtpResendCountdown(-5))
    }
}
