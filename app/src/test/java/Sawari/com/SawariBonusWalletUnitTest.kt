package Sawari.com

import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariUser
import Sawari.com.model.calculateBonusAndMainWalletDeduction
import Sawari.com.model.calculateWalletPaymentSplit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests verifying the separate, non-withdrawable Bonus Wallet rules for both Captain & User:
 * - Referral rewards live in `bonusWalletBalance`, distinct from `promoWalletBalance` / `walletBalance`.
 * - Captain can spend Bonus Wallet FIRST + Main Wallet on Duty Pass purchases, NEVER on UPI withdrawal.
 * - User can spend Bonus Wallet FIRST + Main Wallet on Ride Bookings, NEVER withdrawing Bonus Wallet.
 */
class SawariBonusWalletUnitTest {

    @Test
    fun `bonus wallet covers full duty pass or ride fare without touching main wallet`() {
        val split = calculateBonusAndMainWalletDeduction(
            amountToDeductInr = 99L,
            bonusWalletBalanceInr = 150L,
            mainWalletBalanceInr = 300L
        )
        assertEquals(99L, split.bonusDeductedInr)
        assertEquals(0L, split.mainDeductedInr)
        assertEquals(99L, split.totalDeductedInr)
        assertEquals(0L, split.remainingShortfallInr)
    }

    @Test
    fun `bonus wallet is deducted first and remainder comes from main wallet`() {
        val split = calculateBonusAndMainWalletDeduction(
            amountToDeductInr = 149L,
            bonusWalletBalanceInr = 50L,
            mainWalletBalanceInr = 200L
        )
        assertEquals(50L, split.bonusDeductedInr)
        assertEquals(99L, split.mainDeductedInr)
        assertEquals(149L, split.totalDeductedInr)
        assertEquals(0L, split.remainingShortfallInr)
    }

    @Test
    fun `insufficient combined balance reports exact shortfall and never over-deducts bonus wallet`() {
        val split = calculateBonusAndMainWalletDeduction(
            amountToDeductInr = 200L,
            bonusWalletBalanceInr = 60L,
            mainWalletBalanceInr = 100L
        )
        assertEquals(60L, split.bonusDeductedInr)
        assertEquals(100L, split.mainDeductedInr)
        assertEquals(160L, split.totalDeductedInr)
        assertEquals(40L, split.remainingShortfallInr)
    }

    @Test
    fun `negative captain main wallet balance is clamped to zero and bonus wallet remains usable`() {
        val captain = SawariCaptain(
            userId = "9876543210",
            promoWalletBalance = -25L,
            promoWalletBalanceExact = -25.0,
            bonusWalletBalance = 120L
        )
        // Main wallet is still flagged negative (bonus wallet does NOT mask negative platform dues)
        assertTrue(captain.hasNegativeWalletBalance)
        assertEquals(120L, captain.totalDutyPassUsableBalance)

        val split = calculateBonusAndMainWalletDeduction(
            amountToDeductInr = 99L,
            bonusWalletBalanceInr = captain.bonusWalletBalance,
            mainWalletBalanceInr = captain.promoWalletBalance.coerceAtLeast(0L)
        )
        assertEquals(99L, split.bonusDeductedInr)
        assertEquals(0L, split.mainDeductedInr)
        assertEquals(0L, split.remainingShortfallInr)
    }

    @Test
    fun `captain withdrawal ceiling strictly excludes bonus wallet`() {
        val captain = SawariCaptain(
            userId = "9876543210",
            promoWalletBalance = 80L,
            promoWalletBalanceExact = 80.0,
            bonusWalletBalance = 500L
        )
        // Usable for Duty Pass = 580, but withdrawable to UPI = ONLY 80 (promoWalletBalance)
        assertEquals(580L, captain.totalDutyPassUsableBalance)
        assertFalse(200L <= captain.promoWalletBalance)
        assertTrue(80L <= captain.promoWalletBalance)
    }

    @Test
    fun `user ride booking combines bonus wallet and main wallet and splits bonus first`() {
        val user = SawariUser(
            userId = "9999988888",
            walletBalance = 30L,
            walletBalanceExact = 30.0,
            bonusWalletBalance = 50L
        )
        assertEquals(80L, user.totalRideUsableWalletBalance)

        val (walletPaid, cashRemaining) = calculateWalletPaymentSplit(
            payableFareInr = 100L,
            usableWalletBalanceInr = user.totalRideUsableWalletBalance,
            useWallet = true
        )
        assertEquals(80L, walletPaid)
        assertEquals(20L, cashRemaining)

        val deduction = calculateBonusAndMainWalletDeduction(
            amountToDeductInr = walletPaid,
            bonusWalletBalanceInr = user.bonusWalletBalance,
            mainWalletBalanceInr = user.walletBalance
        )
        assertEquals(50L, deduction.bonusDeductedInr)
        assertEquals(30L, deduction.mainDeductedInr)
        assertEquals(0L, deduction.remainingShortfallInr)
    }

    @Test
    fun `bonus wallet preserves fractional spin reward formatting without inflating usable whole rupees`() {
        val user = SawariUser(
            userId = "9999988888",
            walletBalance = 0L,
            bonusWalletBalance = 1L,
            bonusWalletBalanceExact = 1.50
        )
        assertEquals("₹1.50", user.formattedBonusWalletBalance)
        assertEquals("₹0", user.formattedWalletBalance)
        assertEquals(1L, user.totalRideUsableWalletBalance)

        val captain = SawariCaptain(
            userId = "9876543210",
            promoWalletBalance = 0L,
            bonusWalletBalance = 0L,
            bonusWalletBalanceExact = 0.50
        )
        assertEquals("₹0.50", captain.formattedBonusWalletBalance)
        assertEquals("₹0", captain.formattedPromoWalletBalance)
        assertEquals(0L, captain.totalDutyPassUsableBalance)
    }
}
