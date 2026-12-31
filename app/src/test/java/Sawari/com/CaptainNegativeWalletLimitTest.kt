package Sawari.com

import Sawari.com.model.SawariCaptain
import Sawari.com.model.shouldAutoOffDutyAfterSettlement
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptainNegativeWalletLimitTest {

    private fun captainWithBalance(balanceExact: Double): SawariCaptain = SawariCaptain(
        id = "9191919191",
        userId = "9191919191",
        name = "Test Captain",
        kycStatus = "approved",
        promoWalletBalance = kotlin.math.floor(balanceExact + 1e-6).toLong(),
        promoWalletBalanceExact = balanceExact
    )

    @Test
    fun minusTwoIsAllowedOnDutyWhenLimitIsMinusHundred() {
        val captain = captainWithBalance(-2.0)
        assertTrue(captain.hasNegativeWalletBalance) // Still highlights red in wallet UI
        assertFalse(captain.isBelowNegativeWalletLimit(-100L))
        assertFalse(captain.isBelowNegativeWalletLimit(100L)) // Positive config value normalizes to -100
        assertTrue(captain.canGoOnline(maxNegativeLimitInr = -100L))
    }

    @Test
    fun exactLimitIsAllowedAndBelowLimitIsBlocked() {
        val atLimit = captainWithBalance(-100.0)
        assertFalse(atLimit.isBelowNegativeWalletLimit(-100L))
        assertTrue(atLimit.canGoOnline(maxNegativeLimitInr = -100L))
        assertFalse(shouldAutoOffDutyAfterSettlement(-100L, -100L))

        val belowLimit = captainWithBalance(-100.5)
        assertTrue(belowLimit.isBelowNegativeWalletLimit(-100L))
        assertFalse(belowLimit.canGoOnline(maxNegativeLimitInr = -100L))

        val wellBelowLimit = captainWithBalance(-102.0)
        assertTrue(wellBelowLimit.isBelowNegativeWalletLimit(-100L))
        assertFalse(wellBelowLimit.canGoOnline(maxNegativeLimitInr = -100L))
        assertTrue(shouldAutoOffDutyAfterSettlement(-102L, -100L))
    }

    @Test
    fun zeroLimitBlocksMinusTwo() {
        val captain = captainWithBalance(-2.0)
        assertTrue(captain.isBelowNegativeWalletLimit(0L))
        assertFalse(captain.canGoOnline(maxNegativeLimitInr = 0L))
    }

    @Test
    fun positiveOrZeroBalanceAlwaysAllowedWithinAnyLimit() {
        assertTrue(captainWithBalance(0.0).canGoOnline(maxNegativeLimitInr = 0L))
        assertTrue(captainWithBalance(25.0).canGoOnline(maxNegativeLimitInr = 0L))
        assertFalse(captainWithBalance(-49.0).isBelowNegativeWalletLimit(-50L))
        assertTrue(captainWithBalance(-51.0).isBelowNegativeWalletLimit(-50L))
    }
}
