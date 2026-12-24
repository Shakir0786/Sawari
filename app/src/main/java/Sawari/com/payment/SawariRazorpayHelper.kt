package Sawari.com.payment

import android.app.Activity
import com.razorpay.Checkout
import Sawari.com.BuildConfig
import Sawari.com.model.MAX_USER_WALLET_TOPUP_INR
import Sawari.com.model.MIN_CAPTAIN_WALLET_TOPUP_INR
import Sawari.com.model.MIN_USER_WALLET_TOPUP_INR
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariRide
import Sawari.com.model.SawariUser
import Sawari.com.model.ServiceOrderKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URI
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed class RazorpayCheckoutPurpose {
    abstract val amountInr: Long
    abstract val purposeTag: String
    abstract val referenceId: String
    abstract val description: String
    abstract val prefillName: String
    abstract val prefillPhone: String
    abstract val payerUid: String
    abstract val payerRole: String

    data class CaptainWalletTopUp(
        val captain: SawariCaptain,
        override val amountInr: Long
    ) : RazorpayCheckoutPurpose() {
        override val purposeTag: String = "CAPTAIN_WALLET_TOPUP"
        override val referenceId: String = "cap_wallet_${captain.userId}"
        override val description: String = "Sawari Captain Wallet Top-Up"
        override val prefillName: String = captain.name.ifBlank { "Sawari Captain" }
        override val prefillPhone: String = captain.phone
        override val payerUid: String = captain.userId
        override val payerRole: String = "CAPTAIN"
    }

    data class UserWalletTopUp(
        val user: SawariUser,
        override val amountInr: Long
    ) : RazorpayCheckoutPurpose() {
        override val purposeTag: String = "USER_WALLET_TOPUP"
        override val referenceId: String = "usr_wallet_${user.userId}"
        override val description: String = "Sawari User Wallet Top-Up"
        override val prefillName: String = user.name.ifBlank { "Sawari Passenger" }
        override val prefillPhone: String = user.phone
        override val payerUid: String = user.userId
        override val payerRole: String = "USER"
    }

    data class UserRideOnlinePayment(
        val ride: SawariRide,
        val user: SawariUser,
        override val amountInr: Long
    ) : RazorpayCheckoutPurpose() {
        override val purposeTag: String = "RIDE_ONLINE_PAYMENT"
        override val referenceId: String = ride.id
        override val description: String = "Sawari Ride #${ride.id.takeLast(6)} Online Payment"
        override val prefillName: String = user.name.ifBlank { ride.passengerName.ifBlank { "Sawari Passenger" } }
        override val prefillPhone: String = user.phone.ifBlank { ride.passengerPhone }
        override val payerUid: String = user.userId
        override val payerRole: String = "USER"
    }

    data class UserServiceOrderOnlinePayment(
        val serviceKind: ServiceOrderKind,
        val orderId: String,
        val captainUid: String,
        val user: SawariUser,
        override val amountInr: Long,
        val titleLabel: String = serviceKind.displayName
    ) : RazorpayCheckoutPurpose() {
        override val purposeTag: String = serviceKind.razorpayPurposeTag
        override val referenceId: String = orderId
        override val description: String = "Sawari $titleLabel #${orderId.takeLast(6)} Online Payment"
        override val prefillName: String = user.name.ifBlank { "Sawari Customer" }
        override val prefillPhone: String = user.phone
        override val payerUid: String = user.userId
        override val payerRole: String = "USER"
    }
}

data class RazorpayOrderInit(
    val orderId: String? = null,
    val verificationMode: String = "CLIENT_CHECKOUT"
)

data class RazorpayGatewayQrInit(
    val qrPayload: String,
    val qrId: String = "",
    val isLiveGatewayQr: Boolean = true
)

object SawariRazorpayHelper {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun configuredKeyId(): String = runCatching {
        BuildConfig.RAZORPAY_KEY_ID.trim()
    }.getOrDefault("")

    fun configuredBackendUrl(): String = runCatching {
        BuildConfig.RAZORPAY_BACKEND_URL.trim()
    }.getOrDefault("")

    /**
     * Resolves the effective Razorpay Public Key ID (`rzp_test_...` or `rzp_live_...`):
     * 1. Prefers the live Admin Panel Key ID from `appConfig/operationsSettings/razorpayKeyId` when valid.
     * 2. Falls back to `BuildConfig.RAZORPAY_KEY_ID` (from AI Studio Secrets) when Admin key is blank/invalid.
     * Never accepts a Key Secret or placeholder string.
     */
    fun resolveEffectiveKeyId(
        adminKeyId: String?,
        buildConfigKeyId: String = configuredKeyId()
    ): String {
        val adminClean = adminKeyId?.trim().orEmpty()
        if (isValidRazorpayKeyId(adminClean)) return adminClean
        val buildClean = buildConfigKeyId.trim()
        if (isValidRazorpayKeyId(buildClean)) return buildClean
        return ""
    }

    /**
     * Resolves the effective optional HTTPS Backend Verification URL:
     * Prefers Admin Panel `razorpayBackendUrl` when non-blank (and not "NONE"),
     * otherwise falls back to `BuildConfig.RAZORPAY_BACKEND_URL`.
     */
    fun resolveEffectiveBackendUrl(
        adminBackendUrl: String?,
        buildConfigBackendUrl: String = configuredBackendUrl()
    ): String {
        val adminClean = adminBackendUrl?.trim().orEmpty()
        if (adminClean.isNotEmpty() && !adminClean.equals("NONE", ignoreCase = true)) {
            return adminClean
        }
        return buildConfigBackendUrl.trim()
    }

    /**
     * Validates a Razorpay Public Key ID (`rzp_test_...` or `rzp_live_...`).
     * Rejects empty values, placeholders, whitespace, and malformed prefixes.
     */
    fun isValidRazorpayKeyId(rawKey: String): Boolean {
        val key = rawKey.trim()
        if (key.length < 16) return false
        if (key.any { it.isWhitespace() }) return false
        val upper = key.uppercase(Locale.ROOT)
        if (upper.contains("REPLACE") || upper.contains("YOUR_KEY") || upper.contains("PLACEHOLDER")) {
            return false
        }
        return key.startsWith("rzp_test_") || key.startsWith("rzp_live_")
    }

    /**
     * Converts whole INR rupees to Razorpay paise with strict bounds validation.
     */
    fun toRazorpayAmountPaise(amountInr: Long): Long {
        require(amountInr in 1L..500_000L) {
            "Payment amount must be between ₹1 and ₹5,00,000."
        }
        return amountInr * 100L
    }

    /**
     * Validates optional backend verification URL.
     * - Returns null when empty (direct Razorpay Checkout mode).
     * - Enforces HTTPS and rejects loopback/private/link-local hosts to prevent SSRF.
     */
    fun validateOptionalBackendUrl(rawUrl: String): String? {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isEmpty() || trimmed.equals("NONE", ignoreCase = true)) return null
        val uri = runCatching { URI(trimmed) }.getOrNull()
            ?: throw IllegalArgumentException("Invalid RAZORPAY_BACKEND_URL format.")
        val scheme = uri.scheme?.lowercase(Locale.ROOT).orEmpty()
        require(scheme == "https") { "RAZORPAY_BACKEND_URL must use HTTPS." }
        val host = uri.host?.lowercase(Locale.ROOT).orEmpty()
        require(host.isNotBlank()) { "RAZORPAY_BACKEND_URL must include a valid host." }
        require(!Sawari.com.util.SawariAntiFraudGuard.isPrivateOrInternalHost(host)) {
            "Private or loopback hosts are not allowed for RAZORPAY_BACKEND_URL."
        }
        return trimmed
    }

    fun normalizeIndianPhoneForRazorpay(rawPhone: String): String {
        val digits = rawPhone.filter { it.isDigit() }
        val last10 = when {
            digits.length >= 10 -> digits.takeLast(10)
            else -> return ""
        }
        return "+91$last10"
    }

    /**
     * Sanitizes a Razorpay Payment ID for safe use as a Firebase RTDB key.
     */
    fun sanitizePaymentKey(paymentId: String): String =
        paymentId.trim().replace(Regex("[^A-Za-z0-9_-]"), "_").take(80)

    fun validatePurposeAmount(purpose: RazorpayCheckoutPurpose): String? {
        return when (purpose) {
            is RazorpayCheckoutPurpose.CaptainWalletTopUp -> {
                if (purpose.amountInr < MIN_CAPTAIN_WALLET_TOPUP_INR) {
                    "Minimum Captain Wallet top-up is ₹$MIN_CAPTAIN_WALLET_TOPUP_INR."
                } else if (purpose.amountInr > 50_000L) {
                    "Maximum single top-up is ₹50,000."
                } else null
            }
            is RazorpayCheckoutPurpose.UserWalletTopUp -> {
                if (purpose.amountInr < MIN_USER_WALLET_TOPUP_INR) {
                    "Minimum User Wallet Add Money is ₹$MIN_USER_WALLET_TOPUP_INR."
                } else if (purpose.amountInr > MAX_USER_WALLET_TOPUP_INR) {
                    "Maximum User Wallet Add Money is ₹$MAX_USER_WALLET_TOPUP_INR."
                } else null
            }
            is RazorpayCheckoutPurpose.UserRideOnlinePayment -> {
                if (purpose.amountInr <= 0L) {
                    "No remaining online amount due for this ride."
                } else if (purpose.amountInr > 50_000L) {
                    "Ride payment amount exceeds gateway limit."
                } else null
            }
            is RazorpayCheckoutPurpose.UserServiceOrderOnlinePayment -> {
                if (purpose.amountInr <= 0L) {
                    "No remaining online amount due for this ${purpose.serviceKind.displayName.lowercase(Locale.ROOT)}."
                } else if (purpose.amountInr > 50_000L) {
                    "Service payment amount exceeds gateway limit."
                } else null
            }
        }
    }

    fun buildCheckoutOptions(
        purpose: RazorpayCheckoutPurpose,
        orderId: String? = null
    ): JSONObject {
        val amountPaise = toRazorpayAmountPaise(purpose.amountInr)
        val options = JSONObject()
        options.put("name", "Sawari")
        options.put("description", purpose.description)
        options.put("currency", "INR")
        options.put("amount", amountPaise)

        if (!orderId.isNullOrBlank()) {
            options.put("order_id", orderId.trim())
        }

        val theme = JSONObject().apply {
            put("color", "#10B981")
        }
        options.put("theme", theme)

        val retry = JSONObject().apply {
            put("enabled", true)
            put("max_count", 2)
        }
        options.put("retry", retry)

        val prefill = JSONObject().apply {
            val formattedPhone = normalizeIndianPhoneForRazorpay(purpose.prefillPhone)
            if (formattedPhone.isNotBlank()) {
                put("contact", formattedPhone)
            }
            if (purpose.prefillName.isNotBlank()) {
                put("name", purpose.prefillName.take(60))
            }
        }
        options.put("prefill", prefill)

        val notes = JSONObject().apply {
            put("purpose", purpose.purposeTag)
            put("payer_role", purpose.payerRole)
            put("payer_uid", purpose.payerUid.take(64))
            put("reference_id", purpose.referenceId.take(64))
            put("amount_inr", purpose.amountInr.toString())
        }
        options.put("notes", notes)

        return options
    }

    /**
     * If `RAZORPAY_BACKEND_URL` is configured, requests a server-created Razorpay Order ID
     * (`POST {baseUrl}/createOrder`). Otherwise returns direct Checkout mode cleanly.
     */
    suspend fun createBackendOrderIfConfigured(
        purpose: RazorpayCheckoutPurpose,
        backendUrlOverride: String? = null
    ): Result<RazorpayOrderInit> = withContext(Dispatchers.IO) {
        try {
            val baseUrl = validateOptionalBackendUrl(resolveEffectiveBackendUrl(backendUrlOverride))
                ?: return@withContext Result.success(RazorpayOrderInit(orderId = null, verificationMode = "CLIENT_CHECKOUT"))

            val payload = JSONObject().apply {
                put("amountInr", purpose.amountInr)
                put("amountPaise", toRazorpayAmountPaise(purpose.amountInr))
                put("currency", "INR")
                put("purpose", purpose.purposeTag)
                put("payerRole", purpose.payerRole)
                put("payerUid", purpose.payerUid)
                put("referenceId", purpose.referenceId)
            }

            val req = Request.Builder()
                .url("$baseUrl/createOrder")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Payment order server returned HTTP ${resp.code}.")
                    )
                }
                val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("Invalid order server response."))
                val orderId = json.optString("order_id").ifBlank { json.optString("orderId") }.trim()
                if (orderId.isBlank()) {
                    return@withContext Result.failure(IllegalStateException("Payment server did not return an order_id."))
                }
                Result.success(RazorpayOrderInit(orderId = orderId, verificationMode = "SERVER_VERIFIED"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * If `RAZORPAY_BACKEND_URL` is configured, requests a server-created Razorpay Dynamic QR /
     * Payment Link (`POST {baseUrl}/createQrCode`). Returns `null` cleanly when no backend is configured.
     */
    suspend fun createBackendPaymentQrIfConfigured(
        referenceId: String,
        amountInr: Long,
        purposeTag: String = "RIDE_ONLINE_PAYMENT",
        captainUid: String = "",
        backendUrlOverride: String? = null
    ): Result<RazorpayGatewayQrInit?> = withContext(Dispatchers.IO) {
        try {
            val baseUrl = validateOptionalBackendUrl(resolveEffectiveBackendUrl(backendUrlOverride))
                ?: return@withContext Result.success(null)

            val payload = JSONObject().apply {
                put("amountInr", amountInr)
                put("amountPaise", toRazorpayAmountPaise(amountInr))
                put("currency", "INR")
                put("purpose", purposeTag)
                put("referenceId", referenceId)
                if (captainUid.isNotBlank()) {
                    put("captainUid", captainUid)
                }
            }

            val req = Request.Builder()
                .url("$baseUrl/createQrCode")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    return@withContext Result.success(null)
                }
                val bodyStr = resp.body?.string().orEmpty()
                val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                    ?: return@withContext Result.success(null)
                val qrPayload = listOf(
                    json.optString("qrPayload"),
                    json.optString("qr_string"),
                    json.optString("image_content"),
                    json.optString("short_url"),
                    json.optString("payment_link"),
                    json.optString("paymentUrl")
                ).firstOrNull { it.isNotBlank() }?.trim().orEmpty()
                if (qrPayload.isBlank()) {
                    return@withContext Result.success(null)
                }
                val qrId = json.optString("qr_id").ifBlank { json.optString("qrId") }.trim()
                Result.success(RazorpayGatewayQrInit(qrPayload = qrPayload, qrId = qrId, isLiveGatewayQr = true))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * If `RAZORPAY_BACKEND_URL` is configured, verifies Razorpay HMAC-SHA256 signature on the server
     * (`POST {baseUrl}/verifyPayment`) before crediting any wallet or completing any ride.
     */
    suspend fun verifyPaymentWithBackendIfConfigured(
        purpose: RazorpayCheckoutPurpose,
        razorpayPaymentId: String,
        razorpayOrderId: String,
        razorpaySignature: String,
        backendUrlOverride: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val baseUrl = validateOptionalBackendUrl(resolveEffectiveBackendUrl(backendUrlOverride))
                ?: return@withContext Result.success("CLIENT_CHECKOUT")

            val payload = JSONObject().apply {
                put("razorpay_payment_id", razorpayPaymentId)
                put("razorpay_order_id", razorpayOrderId)
                put("razorpay_signature", razorpaySignature)
                put("amountInr", purpose.amountInr)
                put("purpose", purpose.purposeTag)
                put("payerRole", purpose.payerRole)
                put("payerUid", purpose.payerUid)
                put("referenceId", purpose.referenceId)
            }

            val req = Request.Builder()
                .url("$baseUrl/verifyPayment")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("Payment verification failed (HTTP ${resp.code}).")
                    )
                }
                val json = runCatching { JSONObject(bodyStr) }.getOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("Invalid verification response."))
                val verified = json.optBoolean("verified", false) || json.optBoolean("success", false)
                if (!verified) {
                    val reason = json.optString("message").ifBlank { "Payment signature verification failed." }
                    return@withContext Result.failure(IllegalStateException(reason))
                }
                Result.success("SERVER_VERIFIED")
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun launchCheckout(
        activity: Activity,
        keyId: String,
        options: JSONObject
    ): Result<Unit> {
        return try {
            require(isValidRazorpayKeyId(keyId)) {
                "Razorpay Key ID is missing or invalid. Please add your Razorpay Key ID (rzp_test_... or rzp_live_...) in Admin Panel or Secrets."
            }
            // Ensure Razorpay core runtime is initialized lazily on-demand (removed from cold-start provider)
            runCatching {
                val appInitializer = androidx.startup.AppInitializer.getInstance(activity.applicationContext)
                @Suppress("UNCHECKED_CAST")
                val coreInitClass = Class.forName("com.razorpay.CoreInitializer") as Class<out androidx.startup.Initializer<Any>>
                appInitializer.initializeComponent(coreInitClass)
            }
            val checkout = Checkout()
            checkout.setKeyID(keyId.trim())
            checkout.open(activity, options)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
