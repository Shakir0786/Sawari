package Sawari.com.util

import Sawari.com.model.MIN_CAPTAIN_WALLET_TOPUP_INR
import Sawari.com.model.RideStatus
import Sawari.com.model.SAWARI_SPIN_WHEEL_SEGMENTS
import Sawari.com.model.ServiceBookingStatus
import kotlin.math.abs

const val MAX_CAPTAIN_WALLET_TOPUP_INR = 50_000L
const val CANCEL_FARMING_WINDOW_MS = 15L * 60_000L
const val MAX_USER_CANCELS_PER_WINDOW = 3
const val MAX_SPIN_REWARD_INR = 20.0

private val STRICT_UPI_ID_REGEX = Regex("^[a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9]{2,32}$")

/**
 * Pure, deterministic anti-fraud and financial integrity guards shared across Sawari repositories.
 * Blocks self-booking, same-device referral farming, book-and-cancel loops, invalid state transitions,
 * overpayment wallet minting, duplicate payouts, and Spin & Win reward spoofing.
 */
object SawariAntiFraudGuard {

    fun normalizePhone10(raw: String): String =
        raw.filter { it.isDigit() }.takeLast(10)

    /**
     * Blocks a Captain from accepting their own ride/parcel/scheduled/rental order,
     * whether booked under the same phone number OR from the same physical device.
     */
    fun isSelfBookingAttempt(
        passengerUid: String,
        passengerPhone: String,
        passengerDeviceId: String,
        captainUid: String,
        captainPhone: String,
        captainDeviceId: String
    ): Boolean {
        val cleanPassUid = passengerUid.trim()
        val cleanCapUid = captainUid.trim()
        if (cleanPassUid.isNotBlank() && cleanPassUid == cleanCapUid) return true

        val passPhone10 = normalizePhone10(passengerPhone.ifBlank { cleanPassUid })
        val capPhone10 = normalizePhone10(captainPhone.ifBlank { cleanCapUid })
        if (passPhone10.length == 10 && passPhone10 == capPhone10) return true

        val passDev = passengerDeviceId.trim()
        val capDev = captainDeviceId.trim()
        if (passDev.isNotBlank() && capDev.isNotBlank() && passDev.equals(capDev, ignoreCase = true)) {
            return true
        }
        return false
    }

    /**
     * Blocks self-referrals and multi-account referral farming from the same physical device.
     */
    fun isSameDeviceReferralAbuse(
        referrerUid: String,
        referredUid: String,
        referrerDeviceId: String,
        referredDeviceId: String
    ): Boolean {
        val ref10 = normalizePhone10(referrerUid)
        val new10 = normalizePhone10(referredUid)
        if (ref10.isBlank() || new10.isBlank() || ref10 == new10) return true
        val refDev = referrerDeviceId.trim()
        val newDev = referredDeviceId.trim()
        return refDev.isNotBlank() && newDev.isNotBlank() && refDev.equals(newDev, ignoreCase = true)
    }

    /**
     * Prevents rapid book-and-cancel farming loops (3+ passenger cancellations within 15 minutes).
     * Returns an error message when rate-limited, or null when booking is allowed.
     */
    fun evaluateCancelFarmingCooldown(
        recentCancelledTimestampsMs: List<Long>,
        nowMillis: Long,
        maxCancelsInWindow: Int = MAX_USER_CANCELS_PER_WINDOW,
        windowMs: Long = CANCEL_FARMING_WINDOW_MS
    ): String? {
        val recent = recentCancelledTimestampsMs
            .filter { ts -> ts > 0L && (nowMillis - ts) in 0L until windowMs }
            .sorted()
        if (recent.size >= maxCancelsInWindow) {
            val oldestInWindow = recent.first()
            val waitMins = (((oldestInWindow + windowMs - nowMillis) + 59_999L) / 60_000L).coerceAtLeast(1L)
            return "Too many recent ride cancellations. Please wait $waitMins min before booking again."
        }
        return null
    }

    /**
     * Ensures an online ride payment (Razorpay Payment Gateway) cannot exceed the actual remaining
     * fare due — preventing inflated amounts from minting excess Captain Wallet balance.
     */
    fun validateOnlineRidePaymentAmount(
        amountInr: Long,
        remainingDueInr: Long
    ): String? {
        if (amountInr <= 0L) return "Online payment amount must be greater than ₹0."
        if (remainingDueInr <= 0L) return "No remaining cash balance due on this ride."
        if (amountInr > remainingDueInr) {
            return "Online payment amount (₹$amountInr) cannot exceed due fare (₹$remainingDueInr)."
        }
        return null
    }

    fun validateCaptainTopUpAmount(amountInr: Long): String? {
        if (amountInr < MIN_CAPTAIN_WALLET_TOPUP_INR) {
            return "Minimum Captain Wallet top-up is ₹$MIN_CAPTAIN_WALLET_TOPUP_INR."
        }
        if (amountInr > MAX_CAPTAIN_WALLET_TOPUP_INR) {
            return "Maximum single Captain Wallet top-up is ₹$MAX_CAPTAIN_WALLET_TOPUP_INR."
        }
        return null
    }

    /**
     * Validates a Captain payout withdrawal against suspension, UPI syntax, single-pending lock,
     * minimum threshold, and available Main Wallet balance (excluding pending holds & Bonus Wallet).
     */
    fun validateWithdrawalRequest(
        amountInr: Long,
        minWithdrawalInr: Long,
        currentMainBalanceInr: Long,
        existingPendingCount: Int,
        existingPendingTotalInr: Long,
        upiId: String,
        isSuspended: Boolean
    ): String? {
        if (isSuspended) return "Suspended accounts cannot request withdrawals."
        val cleanUpi = upiId.trim()
        if (!STRICT_UPI_ID_REGEX.matches(cleanUpi)) {
            return "Enter a valid UPI ID (e.g. name@ybl or number@paytm)."
        }
        if (existingPendingCount > 0) {
            return "You already have a pending withdrawal request. Wait for it to be processed first."
        }
        if (amountInr <= 0L) return "Enter a valid withdrawal amount."
        val safeMin = minWithdrawalInr.coerceAtLeast(1L)
        if (amountInr < safeMin) return "Minimum withdrawal amount is ₹$safeMin."
        val available = (currentMainBalanceInr - existingPendingTotalInr.coerceAtLeast(0L)).coerceAtLeast(0L)
        if (amountInr > available) {
            return "Withdrawal amount ₹$amountInr exceeds withdrawable Main Wallet balance (₹$available). Bonus Wallet cannot be withdrawn."
        }
        return null
    }

    /**
     * A ride may ONLY be settled/completed after OTP start (ONGOING, REACHED_DROP, or AWAITING_PAYMENT).
     * Blocks completing unstarted (ACCEPTED/SEARCHING), CANCELLED, or already COMPLETED rides.
     */
    fun canTransitionRideToCompleted(status: String): Boolean =
        status == RideStatus.ONGOING.wireValue ||
            status == RideStatus.REACHED_DROP.wireValue ||
            status == RideStatus.AWAITING_PAYMENT.wireValue

    /**
     * A ride may ONLY be cancelled before OTP start (SEARCHING or ACCEPTED).
     * Blocks double-cancellation or cancelling after OTP verification.
     */
    fun canCancelActiveRide(status: String): Boolean =
        status == RideStatus.SEARCHING.wireValue ||
            status == RideStatus.ACCEPTED.wireValue

    /**
     * A Parcel / Scheduled / Rental order may ONLY be cancelled while OPEN, SCHEDULED, or ACCEPTED
     * and before any online payment or wallet settlement has occurred.
     */
    fun canCancelServiceOrder(
        status: String,
        onlinePaidAmount: Long,
        walletSettledAt: Long
    ): Boolean {
        if (onlinePaidAmount > 0L || walletSettledAt > 0L) return false
        return status == ServiceBookingStatus.OPEN.wireValue ||
            status == ServiceBookingStatus.SCHEDULED.wireValue ||
            status == ServiceBookingStatus.ACCEPTED.wireValue
    }

    /**
     * Validates that a Spin & Win reward claim matches an unclaimed server-recorded spin win
     * and is a genuine wheel segment amount.
     */
    fun isValidSpinRewardClaim(
        pendingRewardInr: Double,
        claimedRewardInr: Double
    ): Boolean {
        if (pendingRewardInr <= 0.0 || claimedRewardInr <= 0.0) return false
        if (claimedRewardInr > MAX_SPIN_REWARD_INR + 0.001) return false
        val matchesPending = abs(pendingRewardInr - claimedRewardInr) <= 0.01
        val matchesWheelSegment = SAWARI_SPIN_WHEEL_SEGMENTS.any { seg ->
            seg.amountInr > 0.0 && abs(seg.amountInr - claimedRewardInr) <= 0.01
        }
        return matchesPending && matchesWheelSegment
    }

    /**
     * Determines whether a completed ride is genuine enough to grant Referral Bonus,
     * Welcome Bonus unlock, or Captain Ride Challenge progress.
     */
    fun isRideEligibleForIncentives(
        passengerUid: String,
        passengerPhone: String,
        passengerDeviceId: String,
        captainUid: String,
        captainPhone: String,
        captainDeviceId: String,
        totalRideFareInr: Long
    ): Boolean {
        if (totalRideFareInr <= 0L) return false
        return !isSelfBookingAttempt(
            passengerUid = passengerUid,
            passengerPhone = passengerPhone,
            passengerDeviceId = passengerDeviceId,
            captainUid = captainUid,
            captainPhone = captainPhone,
            captainDeviceId = captainDeviceId
        )
    }

    /**
     * Checks whether a URL host points to localhost or a private/internal RFC1918 / IPv6 ULA / link-local range.
     */
    fun isPrivateOrInternalHost(rawHost: String): Boolean {
        val host = rawHost.trim().lowercase().removePrefix("[").removeSuffix("]")
        if (host.isBlank()) return true
        if (host == "localhost" ||
            host == "0.0.0.0" ||
            host == "::1" ||
            host.startsWith("127.") ||
            host.startsWith("10.") ||
            host.startsWith("192.168.") ||
            host.startsWith("169.254.") ||
            host.startsWith("fe80:") ||
            host.startsWith("fc") ||
            host.startsWith("fd") ||
            host.endsWith(".local") ||
            host.endsWith(".internal")
        ) {
            return true
        }
        // RFC1918 172.16.0.0/12 (172.16.x.x - 172.31.x.x)
        if (host.startsWith("172.")) {
            val secondOctet = host.split('.').getOrNull(1)?.toIntOrNull()
            if (secondOctet != null && secondOctet in 16..31) return true
        }
        return false
    }
}
