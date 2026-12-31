package Sawari.com

import Sawari.com.model.CaptainChallengeProgress
import Sawari.com.model.RideChallenge
import Sawari.com.model.resolveCaptainHomeChallengeSelection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptainExpiredChallengeFilterTest {

    @Test
    fun expiredChallengeByTimestamp_isHiddenFromCaptainHome() {
        val now = 1_700_000_000_000L
        val activeChallenge = RideChallenge(
            id = "ch_exp",
            title = "Incentive Captain Ride Challenge",
            targetRides = 50L,
            isActive = true,
            createdAt = now - 10_000L
        )
        val expiredProgress = CaptainChallengeProgress(
            challengeId = "ch_exp",
            title = "Incentive Captain Ride Challenge",
            targetRides = 50L,
            completedRides = 0L,
            joinedAt = now - 9_000L,
            expiresAt = now - 1_000L,
            status = "active"
        )

        val selection = resolveCaptainHomeChallengeSelection(
            allRideChallenges = listOf(activeChallenge),
            joinedChallenges = listOf(expiredProgress),
            nowMillis = now
        )

        assertTrue(expiredProgress.isExpired(now))
        assertFalse(selection.hasVisibleCard)
        assertNull(selection.latestActiveChallenge)
        assertNull(selection.latestJoinedProgress)
    }

    @Test
    fun expiredChallengeByStatus_isHiddenEvenWithoutExpiresAt() {
        val now = 1_700_000_000_000L
        val expiredProgress = CaptainChallengeProgress(
            challengeId = "ch_status_exp",
            title = "Old Challenge",
            targetRides = 10L,
            completedRides = 2L,
            joinedAt = now - 5_000L,
            expiresAt = 0L,
            status = "expired"
        )

        val selection = resolveCaptainHomeChallengeSelection(
            allRideChallenges = emptyList(),
            joinedChallenges = listOf(expiredProgress),
            nowMillis = now
        )

        assertTrue(expiredProgress.isExpired(now))
        assertFalse(selection.hasVisibleCard)
    }

    @Test
    fun newerNonExpiredChallenge_replacesExpiredChallengeOnCaptainHome() {
        val now = 1_700_000_000_000L
        val expiredChallenge = RideChallenge(
            id = "ch_old",
            title = "Expired Challenge",
            targetRides = 50L,
            isActive = true,
            createdAt = now - 20_000L
        )
        val newChallenge = RideChallenge(
            id = "ch_new",
            title = "Fresh Weekend Challenge",
            targetRides = 15L,
            isActive = true,
            createdAt = now - 1_000L
        )
        val expiredProgress = CaptainChallengeProgress(
            challengeId = "ch_old",
            title = "Expired Challenge",
            targetRides = 50L,
            completedRides = 0L,
            joinedAt = now - 19_000L,
            expiresAt = now - 500L,
            status = "expired"
        )

        val selection = resolveCaptainHomeChallengeSelection(
            allRideChallenges = listOf(expiredChallenge, newChallenge),
            joinedChallenges = listOf(expiredProgress),
            nowMillis = now
        )

        assertTrue(selection.hasVisibleCard)
        assertEquals("ch_new", selection.latestActiveChallenge?.id)
        assertNull(selection.latestJoinedProgress)
    }

    @Test
    fun activeJoinedChallengeAndCompletedChallenge_remainVisible() {
        val now = 1_700_000_000_000L
        val activeProgress = CaptainChallengeProgress(
            challengeId = "ch_live",
            title = "Live Target",
            targetRides = 10L,
            completedRides = 4L,
            joinedAt = now - 2_000L,
            expiresAt = now + 60_000L,
            status = "active"
        )
        val activeSelection = resolveCaptainHomeChallengeSelection(
            allRideChallenges = emptyList(),
            joinedChallenges = listOf(activeProgress),
            nowMillis = now
        )
        assertTrue(activeSelection.hasVisibleCard)
        assertEquals("ch_live", activeSelection.latestJoinedProgress?.challengeId)

        val completedProgress = CaptainChallengeProgress(
            challengeId = "ch_done",
            title = "Completed Target",
            targetRides = 10L,
            completedRides = 10L,
            joinedAt = now - 10_000L,
            expiresAt = now - 500L,
            rewardedAt = now - 1_000L,
            status = "completed"
        )
        val completedSelection = resolveCaptainHomeChallengeSelection(
            allRideChallenges = emptyList(),
            joinedChallenges = listOf(completedProgress),
            nowMillis = now
        )
        assertFalse(completedProgress.isExpired(now))
        assertTrue(completedSelection.hasVisibleCard)
        assertEquals("ch_done", completedSelection.latestJoinedProgress?.challengeId)
    }

    @Test
    fun challengeRewardAndDurationLabels_areReadableInEnglishAndHindi() {
        assertEquals(
            "3 Days",
            Sawari.com.model.formatChallengeDurationPrimary(72L, isHindi = false)
        )
        assertEquals(
            "3 दिन",
            Sawari.com.model.formatChallengeDurationPrimary(72L, isHindi = true)
        )
        assertEquals(
            "2d Free Pass",
            Sawari.com.model.formatChallengeRewardPrimary(48L, rewardCashInr = 0L, isHindi = false)
        )
        assertEquals(
            "2 दिन फ्री पास",
            Sawari.com.model.formatChallengeRewardPrimary(48L, rewardCashInr = 0L, isHindi = true)
        )
        assertEquals(
            "₹100 Cash + 3d Free Pass",
            Sawari.com.model.formatChallengeRewardPrimary(72L, rewardCashInr = 100L, isHindi = false)
        )
        assertEquals(
            "48h Duty Pass",
            Sawari.com.model.formatChallengeRewardSub(48L, isHindi = false)
        )
    }
}
