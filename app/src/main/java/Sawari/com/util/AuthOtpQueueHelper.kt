package Sawari.com.util

import java.security.SecureRandom
import java.util.Locale

const val AUTH_OTP_TTL_MS = 300_000L
const val AUTH_OTP_RESEND_COOLDOWN_SEC = 300

sealed interface AuthOtpValidationResult {
    data object Valid : AuthOtpValidationResult
    data class Invalid(val errorMessage: String) : AuthOtpValidationResult
}

object AuthOtpQueueHelper {
    private val secureRandom = SecureRandom()

    fun generateSixDigitOtp(): String =
        (100_000 + secureRandom.nextInt(900_000)).toString()

    fun formatOtpResendCountdown(secondsRemaining: Int): String {
        val clamped = secondsRemaining.coerceAtLeast(0)
        val minutes = clamped / 60
        val seconds = clamped % 60
        return String.format(Locale.US, "%02d:%02d", minutes, seconds)
    }

    fun normalizeIndianPhone(rawPhone: String): String =
        rawPhone.filter { it.isDigit() }.takeLast(10)

    fun formatE164Phone(normalizedPhone: String): String =
        "+91${normalizeIndianPhone(normalizedPhone)}"

    fun buildOtpSmsMessage(otp: String): String =
        "Your Sawari login/signup OTP is $otp. Valid for 5 minutes."

    fun buildAuthOtpRequestPayload(
        otp: String,
        role: String,
        nowMillis: Long = System.currentTimeMillis()
    ): Map<String, Any> = mapOf(
        "otp" to otp,
        "role" to role.uppercase(),
        "expiresAt" to (nowMillis + AUTH_OTP_TTL_MS),
        "verified" to false
    )

    fun buildSmsGatewayQueuePayload(
        normalizedPhone: String,
        otp: String,
        createdAtValue: Any
    ): Map<String, Any> = mapOf(
        "phone" to formatE164Phone(normalizedPhone),
        "message" to buildOtpSmsMessage(otp),
        "status" to "PENDING",
        "createdAt" to createdAtValue
    )

    fun validateOtpRecord(
        enteredOtp: String,
        expectedRole: String,
        storedOtp: String?,
        storedRole: String?,
        verified: Boolean?,
        expiresAt: Long?,
        nowMillis: Long = System.currentTimeMillis()
    ): AuthOtpValidationResult {
        val cleanOtp = enteredOtp.filter { it.isDigit() }
        if (cleanOtp.length != 6) {
            return AuthOtpValidationResult.Invalid("Please enter a valid 6-digit OTP.")
        }
        if (storedOtp.isNullOrBlank() || expiresAt == null || expiresAt <= 0L) {
            return AuthOtpValidationResult.Invalid("OTP not found. Please request a new OTP.")
        }
        if (verified == true) {
            return AuthOtpValidationResult.Invalid("This OTP has already been used. Please request a new OTP.")
        }
        if (!storedRole.isNullOrBlank() && !storedRole.equals(expectedRole, ignoreCase = true)) {
            return AuthOtpValidationResult.Invalid("OTP was issued for a different portal. Please request a new OTP.")
        }
        if (nowMillis >= expiresAt) {
            return AuthOtpValidationResult.Invalid("OTP expired. Please resend a new OTP.")
        }
        if (storedOtp.trim() != cleanOtp) {
            return AuthOtpValidationResult.Invalid("Invalid OTP. Please check the 6-digit code and try again.")
        }
        return AuthOtpValidationResult.Valid
    }
}
