package Sawari.com.util

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.provider.Settings
import java.security.MessageDigest
import java.util.UUID

enum class DeviceLoginDecision {
    /** Same trusted device: allow immediate direct login without SMS OTP. */
    ALLOW_DIRECT_LOGIN,
    /** Different or unverified device: require server-side Firebase SMS OTP verification. */
    REQUIRE_OTP_VERIFICATION
}

/**
 * Privacy-preserving device fingerprint and cross-device login trust evaluator.
 *
 * Uses a SHA-256 hash of Android's app-scoped `Settings.Secure.ANDROID_ID` (with a persistent
 * SharedPreferences UUID fallback) so raw hardware IDs are never stored in Firebase.
 */
object DeviceTrustHelper {
    private const val PREF_DEVICE_FINGERPRINT = "sawari_trusted_device_id_v1"
    private const val HASH_SALT_PREFIX = "sawari_device_trust_v1:"
    private const val KNOWN_BAD_EMULATOR_ANDROID_ID = "9774d56d682e549c"

    /**
     * Pure deterministic check deciding whether a login attempt may skip OTP (same trusted device)
     * or must complete Firebase SMS OTP verification (different or unregistered device).
     *
     * Fails closed: if either device ID is blank or does not match, OTP is strictly required.
     */
    fun evaluateDeviceLoginPolicy(
        registeredTrustedDeviceId: String?,
        currentDeviceId: String
    ): DeviceLoginDecision {
        val registered = registeredTrustedDeviceId?.trim().orEmpty()
        val current = currentDeviceId.trim()
        if (registered.isBlank() || current.isBlank()) {
            return DeviceLoginDecision.REQUIRE_OTP_VERIFICATION
        }
        return if (registered.equals(current, ignoreCase = true)) {
            DeviceLoginDecision.ALLOW_DIRECT_LOGIN
        } else {
            DeviceLoginDecision.REQUIRE_OTP_VERIFICATION
        }
    }

    /**
     * Pure deterministic check for an ALREADY ACTIVE session watching its live Firebase profile.
     *
     * Returns true as soon as Firebase reports a non-blank [remoteTrustedDeviceId] that differs
     * from [currentDeviceId], signaling that the account has logged in on another device and this
     * device must be automatically logged out immediately.
     */
    fun shouldForceLogoutForOtherDevice(
        remoteTrustedDeviceId: String?,
        currentDeviceId: String
    ): Boolean {
        val remote = remoteTrustedDeviceId?.trim().orEmpty()
        val current = currentDeviceId.trim()
        if (remote.isBlank() || current.isBlank()) return false
        return !remote.equals(current, ignoreCase = true)
    }

    /**
     * Computes a deterministic, non-reversible device token (`dev_<32 hex chars>`) from a raw seed.
     */
    fun hashRawDeviceSeed(rawSeed: String): String {
        val cleanSeed = rawSeed.trim()
        if (cleanSeed.isBlank()) return ""
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("$HASH_SALT_PREFIX$cleanSeed".toByteArray(Charsets.UTF_8))
        val hex = buildString(digest.size * 2) {
            for (b in digest) {
                val i = b.toInt() and 0xFF
                append("0123456789abcdef"[i ushr 4])
                append("0123456789abcdef"[i and 0x0F])
            }
        }
        return "dev_${hex.take(32)}"
    }

    @SuppressLint("HardwareIds")
    fun resolveCurrentDeviceId(
        context: Context?,
        prefs: SharedPreferences?
    ): String {
        val rawAndroidId = runCatching {
            context?.contentResolver?.let { cr ->
                Settings.Secure.getString(cr, Settings.Secure.ANDROID_ID)
            }
        }.getOrNull()?.trim().orEmpty()

        if (rawAndroidId.length >= 8 && !rawAndroidId.equals(KNOWN_BAD_EMULATOR_ANDROID_ID, ignoreCase = true)) {
            val hashed = hashRawDeviceSeed(rawAndroidId)
            prefs?.edit()?.putString(PREF_DEVICE_FINGERPRINT, hashed)?.apply()
            return hashed
        }

        val cached = prefs?.getString(PREF_DEVICE_FINGERPRINT, null)?.trim().orEmpty()
        if (cached.isNotBlank()) return cached

        val generated = hashRawDeviceSeed(UUID.randomUUID().toString())
        prefs?.edit()?.putString(PREF_DEVICE_FINGERPRINT, generated)?.apply()
        return generated
    }

    fun currentDeviceLabel(): String {
        val manufacturer = Build.MANUFACTURER.orEmpty().trim()
        val model = Build.MODEL.orEmpty().trim()
        val combined = when {
            manufacturer.isBlank() -> model
            model.startsWith(manufacturer, ignoreCase = true) -> model
            else -> "$manufacturer $model"
        }
        return combined.trim().take(60).ifBlank { "Android Device" }
    }
}
