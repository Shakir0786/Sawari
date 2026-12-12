package Sawari.com

import Sawari.com.model.RideStatus
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.payment.SawariRazorpayHelper
import Sawari.com.util.CANCEL_FARMING_WINDOW_MS
import Sawari.com.util.MAX_CAPTAIN_WALLET_TOPUP_INR
import Sawari.com.util.SawariAntiFraudGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SawariAntiFraudUnitTest {

    @Test
    fun selfBooking_blockedOnSameUidPhoneOrPhysicalDevice() {
        // Same UID
        assertTrue(
            SawariAntiFraudGuard.isSelfBookingAttempt(
                passengerUid = "9876543210",
                passengerPhone = "9876543210",
                passengerDeviceId = "dev_a",
                captainUid = "9876543210",
                captainPhone = "9876543210",
                captainDeviceId = "dev_b"
            )
        )
        // Same 10-digit phone with +91 prefix mismatch
        assertTrue(
            SawariAntiFraudGuard.isSelfBookingAttempt(
                passengerUid = "uid_passenger",
                passengerPhone = "+91 98765-43210",
                passengerDeviceId = "dev_a",
                captainUid = "uid_captain",
                captainPhone = "9876543210",
                captainDeviceId = "dev_b"
            )
        )
        // Different accounts on the SAME physical device
        assertTrue(
            SawariAntiFraudGuard.isSelfBookingAttempt(
                passengerUid = "9111111111",
                passengerPhone = "9111111111",
                passengerDeviceId = "ANDROID_DEV_998877",
                captainUid = "9222222222",
                captainPhone = "9222222222",
                captainDeviceId = "android_dev_998877"
            )
        )
        // Distinct passenger & captain on distinct devices -> allowed
        assertFalse(
            SawariAntiFraudGuard.isSelfBookingAttempt(
                passengerUid = "9111111111",
                passengerPhone = "9111111111",
                passengerDeviceId = "DEV_PASSENGER_1",
                captainUid = "9222222222",
                captainPhone = "9222222222",
                captainDeviceId = "DEV_CAPTAIN_2"
            )
        )
    }

    @Test
    fun referralAbuse_blocksSelfAndSameDeviceAllowsDistinctDevices() {
        // Self-referral
        assertTrue(
            SawariAntiFraudGuard.isSameDeviceReferralAbuse(
                referrerUid = "9876543210",
                referredUid = "+919876543210",
                referrerDeviceId = "DEV_1",
                referredDeviceId = "DEV_2"
            )
        )
        // Two different accounts on the exact same phone
        assertTrue(
            SawariAntiFraudGuard.isSameDeviceReferralAbuse(
                referrerUid = "9876543210",
                referredUid = "9123456789",
                referrerDeviceId = "SAME_DEVICE_XYZ",
                referredDeviceId = "same_device_xyz"
            )
        )
        // Genuine referral across two different phones
        assertFalse(
            SawariAntiFraudGuard.isSameDeviceReferralAbuse(
                referrerUid = "9876543210",
                referredUid = "9123456789",
                referrerDeviceId = "DEVICE_A",
                referredDeviceId = "DEVICE_B"
            )
        )
    }

    @Test
    fun cancelFarmingCooldown_blocksThreeCancelsIn15MinAndClearsAfterWindow() {
        val now = 1_700_000_000_000L
        // Two cancels in window -> still allowed
        assertNull(
            SawariAntiFraudGuard.evaluateCancelFarmingCooldown(
                recentCancelledTimestampsMs = listOf(now - 60_000L, now - 120_000L),
                nowMillis = now
            )
        )
        // Three cancels in 15 min -> blocked with cooldown message
        val blockedMsg = SawariAntiFraudGuard.evaluateCancelFarmingCooldown(
            recentCancelledTimestampsMs = listOf(now - 60_000L, now - 180_000L, now - 300_000L),
            nowMillis = now
        )
        assertNotNull(blockedMsg)
        assertTrue(blockedMsg!!.contains("Too many recent ride cancellations"))

        // Older cancellations outside 15-min window -> allowed
        assertNull(
            SawariAntiFraudGuard.evaluateCancelFarmingCooldown(
                recentCancelledTimestampsMs = listOf(
                    now - CANCEL_FARMING_WINDOW_MS - 1_000L,
                    now - CANCEL_FARMING_WINDOW_MS - 60_000L,
                    now - CANCEL_FARMING_WINDOW_MS - 120_000L,
                    now - 30_000L
                ),
                nowMillis = now
            )
        )
    }

    @Test
    fun onlineRidePaymentValidation_blocksZeroNegativeAndOverpayment() {
        assertNotNull(SawariAntiFraudGuard.validateOnlineRidePaymentAmount(0L, 120L))
        assertNotNull(SawariAntiFraudGuard.validateOnlineRidePaymentAmount(-50L, 120L))
        assertNotNull(SawariAntiFraudGuard.validateOnlineRidePaymentAmount(120L, 0L))
        assertNotNull(SawariAntiFraudGuard.validateOnlineRidePaymentAmount(500L, 120L))
        assertNull(SawariAntiFraudGuard.validateOnlineRidePaymentAmount(120L, 120L))
        assertNull(SawariAntiFraudGuard.validateOnlineRidePaymentAmount(80L, 120L))
    }

    @Test
    fun captainTopUpAmount_enforcesMinAndMaxCeiling() {
        assertNotNull(SawariAntiFraudGuard.validateCaptainTopUpAmount(100L))
        assertNotNull(SawariAntiFraudGuard.validateCaptainTopUpAmount(MAX_CAPTAIN_WALLET_TOPUP_INR + 1L))
        assertNull(SawariAntiFraudGuard.validateCaptainTopUpAmount(200L))
        assertNull(SawariAntiFraudGuard.validateCaptainTopUpAmount(MAX_CAPTAIN_WALLET_TOPUP_INR))
    }

    @Test
    fun withdrawalValidation_blocksSuspendedBadUpiMultiPendingAndOverdraft() {
        // Suspended account
        assertNotNull(
            SawariAntiFraudGuard.validateWithdrawalRequest(
                amountInr = 200L,
                minWithdrawalInr = 100L,
                currentMainBalanceInr = 500L,
                existingPendingCount = 0,
                existingPendingTotalInr = 0L,
                upiId = "captain@ybl",
                isSuspended = true
            )
        )
        // Malformed UPI ID
        assertNotNull(
            SawariAntiFraudGuard.validateWithdrawalRequest(
                amountInr = 200L,
                minWithdrawalInr = 100L,
                currentMainBalanceInr = 500L,
                existingPendingCount = 0,
                existingPendingTotalInr = 0L,
                upiId = "not_a_upi_id",
                isSuspended = false
            )
        )
        // Existing pending withdrawal blocks second concurrent request
        assertNotNull(
            SawariAntiFraudGuard.validateWithdrawalRequest(
                amountInr = 200L,
                minWithdrawalInr = 100L,
                currentMainBalanceInr = 1000L,
                existingPendingCount = 1,
                existingPendingTotalInr = 200L,
                upiId = "captain@ybl",
                isSuspended = false
            )
        )
        // Below minimum
        assertNotNull(
            SawariAntiFraudGuard.validateWithdrawalRequest(
                amountInr = 50L,
                minWithdrawalInr = 100L,
                currentMainBalanceInr = 500L,
                existingPendingCount = 0,
                existingPendingTotalInr = 0L,
                upiId = "captain@ybl",
                isSuspended = false
            )
        )
        // Exceeds Main Wallet balance
        assertNotNull(
            SawariAntiFraudGuard.validateWithdrawalRequest(
                amountInr = 600L,
                minWithdrawalInr = 100L,
                currentMainBalanceInr = 500L,
                existingPendingCount = 0,
                existingPendingTotalInr = 0L,
                upiId = "captain@ybl",
                isSuspended = false
            )
        )
        // Valid withdrawal passes
        assertNull(
            SawariAntiFraudGuard.validateWithdrawalRequest(
                amountInr = 300L,
                minWithdrawalInr = 100L,
                currentMainBalanceInr = 500L,
                existingPendingCount = 0,
                existingPendingTotalInr = 0L,
                upiId = "captain.987@okaxis",
                isSuspended = false
            )
        )
    }

    @Test
    fun rideAndServiceOrderStateTransitions_enforceValidLifecycles() {
        assertFalse(SawariAntiFraudGuard.canTransitionRideToCompleted(RideStatus.SEARCHING.wireValue))
        assertFalse(SawariAntiFraudGuard.canTransitionRideToCompleted(RideStatus.ACCEPTED.wireValue))
        assertFalse(SawariAntiFraudGuard.canTransitionRideToCompleted(RideStatus.CANCELLED.wireValue))
        assertFalse(SawariAntiFraudGuard.canTransitionRideToCompleted(RideStatus.COMPLETED.wireValue))
        assertTrue(SawariAntiFraudGuard.canTransitionRideToCompleted(RideStatus.ONGOING.wireValue))
        assertTrue(SawariAntiFraudGuard.canTransitionRideToCompleted(RideStatus.REACHED_DROP.wireValue))
        assertTrue(SawariAntiFraudGuard.canTransitionRideToCompleted(RideStatus.AWAITING_PAYMENT.wireValue))

        assertTrue(SawariAntiFraudGuard.canCancelActiveRide(RideStatus.SEARCHING.wireValue))
        assertTrue(SawariAntiFraudGuard.canCancelActiveRide(RideStatus.ACCEPTED.wireValue))
        assertFalse(SawariAntiFraudGuard.canCancelActiveRide(RideStatus.ONGOING.wireValue))
        assertFalse(SawariAntiFraudGuard.canCancelActiveRide(RideStatus.COMPLETED.wireValue))
        assertFalse(SawariAntiFraudGuard.canCancelActiveRide(RideStatus.CANCELLED.wireValue))

        assertTrue(SawariAntiFraudGuard.canCancelServiceOrder(ServiceBookingStatus.OPEN.wireValue, 0L, 0L))
        assertTrue(SawariAntiFraudGuard.canCancelServiceOrder(ServiceBookingStatus.ACCEPTED.wireValue, 0L, 0L))
        assertFalse(SawariAntiFraudGuard.canCancelServiceOrder(ServiceBookingStatus.ACCEPTED.wireValue, 150L, 0L))
        assertFalse(SawariAntiFraudGuard.canCancelServiceOrder(ServiceBookingStatus.ACCEPTED.wireValue, 0L, 1_700_000L))
        assertFalse(SawariAntiFraudGuard.canCancelServiceOrder(ServiceBookingStatus.PICKED_UP.wireValue, 0L, 0L))
        assertFalse(SawariAntiFraudGuard.canCancelServiceOrder(ServiceBookingStatus.DELIVERED.wireValue, 0L, 0L))
        assertFalse(SawariAntiFraudGuard.canCancelServiceOrder(ServiceBookingStatus.COMPLETED.wireValue, 0L, 0L))
    }

    @Test
    fun spinRewardClaim_requiresExactPendingTokenAndValidSegment() {
        assertFalse(SawariAntiFraudGuard.isValidSpinRewardClaim(pendingRewardInr = 0.0, claimedRewardInr = 5.0))
        assertFalse(SawariAntiFraudGuard.isValidSpinRewardClaim(pendingRewardInr = 1.0, claimedRewardInr = 20.0))
        assertFalse(SawariAntiFraudGuard.isValidSpinRewardClaim(pendingRewardInr = 50.0, claimedRewardInr = 50.0))
        assertFalse(SawariAntiFraudGuard.isValidSpinRewardClaim(pendingRewardInr = 3.5, claimedRewardInr = 3.5))
        assertTrue(SawariAntiFraudGuard.isValidSpinRewardClaim(pendingRewardInr = 5.0, claimedRewardInr = 5.0))
        assertTrue(SawariAntiFraudGuard.isValidSpinRewardClaim(pendingRewardInr = 0.5, claimedRewardInr = 0.5))
    }

    @Test
    fun rideIncentiveEligibility_blocksZeroFareAndSelfOrSameDeviceRides() {
        assertFalse(
            SawariAntiFraudGuard.isRideEligibleForIncentives(
                passengerUid = "9111111111",
                passengerPhone = "9111111111",
                passengerDeviceId = "DEV_A",
                captainUid = "9222222222",
                captainPhone = "9222222222",
                captainDeviceId = "DEV_B",
                totalRideFareInr = 0L
            )
        )
        assertFalse(
            SawariAntiFraudGuard.isRideEligibleForIncentives(
                passengerUid = "9111111111",
                passengerPhone = "9111111111",
                passengerDeviceId = "SAME_DEV",
                captainUid = "9222222222",
                captainPhone = "9222222222",
                captainDeviceId = "SAME_DEV",
                totalRideFareInr = 95L
            )
        )
        assertTrue(
            SawariAntiFraudGuard.isRideEligibleForIncentives(
                passengerUid = "9111111111",
                passengerPhone = "9111111111",
                passengerDeviceId = "DEV_A",
                captainUid = "9222222222",
                captainPhone = "9222222222",
                captainDeviceId = "DEV_B",
                totalRideFareInr = 95L
            )
        )
    }

    @Test
    fun ssrfGuard_blocksRfc1918LoopbackAndIpv6LocalAllowsPublicHttps() {
        val blockedUrls = listOf(
            "https://localhost/verify",
            "https://127.0.0.1/verify",
            "https://10.0.0.1/verify",
            "https://172.16.0.1/verify",
            "https://172.31.255.254/verify",
            "https://192.168.1.5/verify",
            "https://169.254.169.254/latest/meta-data",
            "https://[::1]/verify",
            "https://[fe80::1]/verify",
            "https://[fc00::1]/verify",
            "http://api.sawari.in/verify"
        )
        for (url in blockedUrls) {
            try {
                SawariRazorpayHelper.validateOptionalBackendUrl(url)
                fail("Expected SSRF/HTTP guard to reject: $url")
            } catch (_: IllegalArgumentException) {
                // Expected rejection
            }
        }

        // Non-private 172.32.x.x and genuine public HTTPS domain should pass
        assertFalse(SawariAntiFraudGuard.isPrivateOrInternalHost("172.32.0.1"))
        assertEquals(
            "https://api.sawari.in",
            SawariRazorpayHelper.validateOptionalBackendUrl("https://api.sawari.in/")
        )
    }
}
