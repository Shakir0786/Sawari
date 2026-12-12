package Sawari.com

import Sawari.com.model.REFERRAL_EXPIRY_WINDOW_MS
import Sawari.com.model.REFERRAL_ROLE_CAPTAIN
import Sawari.com.model.REFERRAL_STATUS_FAILED
import Sawari.com.model.REFERRAL_STATUS_PENDING
import Sawari.com.model.REFERRAL_STATUS_REWARDED
import Sawari.com.model.ReferralRecord
import Sawari.com.model.ReferralUiStatus
import Sawari.com.model.computeReferralSummary
import Sawari.com.model.isReferralEligibleForFirstRideBonus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SawariReferral15DayRuleUnitTest {

    @Test
    fun `first ride completed within 15 days is eligible for bonus`() {
        val createdAt = 1_700_000_000_000L
        val day14 = createdAt + (14L * 86_400_000L)
        val exactDay15 = createdAt + REFERRAL_EXPIRY_WINDOW_MS
        val afterDay15 = exactDay15 + 1_000L

        assertTrue(isReferralEligibleForFirstRideBonus(createdAt, 0L, day14))
        assertTrue(isReferralEligibleForFirstRideBonus(createdAt, 0L, exactDay15))
        assertFalse(isReferralEligibleForFirstRideBonus(createdAt, 0L, afterDay15))
    }

    @Test
    fun `pending referral expires to FAILED after 15 days and never counts toward bonus`() {
        val createdAt = 1_700_000_000_000L
        val pendingRecord = ReferralRecord(
            id = "9876543210",
            referrerUid = "9999999999",
            referredUid = "9876543210",
            role = REFERRAL_ROLE_CAPTAIN,
            status = REFERRAL_STATUS_PENDING,
            rewardAmountInr = 0L,
            createdAt = createdAt,
            expiresAt = createdAt + REFERRAL_EXPIRY_WINDOW_MS
        )

        val day10 = createdAt + (10L * 86_400_000L)
        assertEquals(ReferralUiStatus.PENDING, pendingRecord.effectiveStatus(day10))
        assertFalse(pendingRecord.isExpiredPending(day10))

        val day16 = createdAt + (16L * 86_400_000L)
        assertEquals(ReferralUiStatus.FAILED, pendingRecord.effectiveStatus(day16))
        assertTrue(pendingRecord.isExpiredPending(day16))
    }

    @Test
    fun `computeReferralSummary accurately separates Success, Pending, Failed and credits only Success`() {
        val now = 1_700_000_000_000L + (20L * 86_400_000L)
        val recentCreated = now - (3L * 86_400_000L)
        val expiredCreated = now - (16L * 86_400_000L)

        val records = listOf(
            ReferralRecord(
                id = "r1",
                status = REFERRAL_STATUS_REWARDED,
                rewardAmountInr = 50L,
                createdAt = expiredCreated,
                rewardedAt = expiredCreated + 86_400_000L
            ),
            ReferralRecord(
                id = "r2",
                status = REFERRAL_STATUS_PENDING,
                rewardAmountInr = 0L,
                createdAt = recentCreated
            ),
            ReferralRecord(
                id = "r3",
                status = REFERRAL_STATUS_PENDING,
                rewardAmountInr = 50L, // Even if a stale amount existed, expired pending MUST NOT count
                createdAt = expiredCreated
            ),
            ReferralRecord(
                id = "r4",
                status = REFERRAL_STATUS_FAILED,
                rewardAmountInr = 0L,
                createdAt = expiredCreated
            )
        )

        val summary = computeReferralSummary(records, nowMillis = now)
        assertEquals(4, summary.totalInvited)
        assertEquals(1, summary.rewardedCount)
        assertEquals(1, summary.pendingCount)
        assertEquals(2, summary.failedCount)
        assertEquals(50L, summary.totalEarnedInr)
    }
}
