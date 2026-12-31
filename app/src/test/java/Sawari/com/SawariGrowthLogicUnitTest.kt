package Sawari.com

import Sawari.com.geo.BijnorGeoFence
import Sawari.com.geo.GeoPoint
import Sawari.com.model.AppSettings
import Sawari.com.model.BANNER_TARGET_BOTH
import Sawari.com.model.BANNER_TARGET_CAPTAIN
import Sawari.com.model.BANNER_TARGET_USER
import Sawari.com.model.BannerAd
import Sawari.com.model.BookingCategory
import Sawari.com.model.CaptainChallengeProgress
import Sawari.com.model.DispatchRequest
import Sawari.com.model.FAKE_PROOF_TOPUP_BLOCK_MS
import Sawari.com.model.FareSettings
import Sawari.com.model.FareSlabConfig
import Sawari.com.model.GlobalFreePassCampaign
import Sawari.com.model.MIN_CAPTAIN_WALLET_TOPUP_INR
import Sawari.com.model.OperationsSettings
import Sawari.com.model.RideChallenge
import Sawari.com.model.RideStatus
import Sawari.com.model.SETTLEMENT_MODE_FLAT
import Sawari.com.model.SETTLEMENT_MODE_PERCENT
import Sawari.com.model.SawariAppTheme
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariRide
import Sawari.com.model.SawariUser
import Sawari.com.model.SupportComplaint
import Sawari.com.model.UserPromo
import Sawari.com.model.VEHICLE_SUBTYPE_LOW_SPEED_EV
import Sawari.com.model.VEHICLE_SUBTYPE_STANDARD
import Sawari.com.model.VehicleType
import Sawari.com.model.calculateRideSettlement
import Sawari.com.model.calculateWalletPaymentSplit
import Sawari.com.model.countUnseenActiveChallenges
import Sawari.com.model.filterActiveBannerAdsForScreen
import Sawari.com.data.DATA_RETENTION_24H_MS
import Sawari.com.data.DATA_RETENTION_30D_MS
import Sawari.com.data.DATA_RETENTION_48H_MS
import Sawari.com.data.DATA_RETENTION_72H_MS
import Sawari.com.data.DATA_RETENTION_7D_MS
import Sawari.com.data.DATA_RETENTION_90D_MS
import Sawari.com.data.SawariRetentionRules
import Sawari.com.model.formatSignedInr
import Sawari.com.model.resolveOtpWalletDeduction
import Sawari.com.model.resolvePreOtpCancelWalletRefundInr
import Sawari.com.model.resolveSafeBannerActionUri
import Sawari.com.model.shouldAutoOffDutyAfterSettlement
import Sawari.com.model.validateCaptainKycSubmission
import Sawari.com.model.validateCaptainTopUpSubmission
import Sawari.com.model.validateParcelDropSubmission
import Sawari.com.model.validateParcelPickupSubmission
import Sawari.com.model.validateUserWalletTopUpSubmission
import Sawari.com.model.AnalyticsPeriod
import Sawari.com.model.FAV_TAG_HOME
import Sawari.com.model.FAV_TAG_OTHER
import Sawari.com.model.FAV_TAG_WORK
import Sawari.com.model.FavoriteLocation
import Sawari.com.model.MILLIS_PER_DAY
import Sawari.com.model.REFERRAL_ROLE_CAPTAIN
import Sawari.com.model.REFERRAL_ROLE_USER
import Sawari.com.model.REFERRAL_STATUS_PENDING
import Sawari.com.model.REFERRAL_STATUS_REWARDED
import Sawari.com.model.ReferralRecord
import Sawari.com.model.ReferralSettings
import Sawari.com.model.buildCaptainReferralShareText
import Sawari.com.model.buildPassengerReferralShareText
import Sawari.com.model.canCaptainAcceptChallenge
import Sawari.com.model.clampPassengerTipInr
import Sawari.com.model.computeCaptainPerformanceMetrics
import Sawari.com.model.computeReferralSummary
import Sawari.com.model.filterAndRankDispatchesForCaptain
import Sawari.com.model.filterCaptainRidesLastThreeDays
import Sawari.com.model.formatDisplayReferralCode
import Sawari.com.model.isCaptainWithinDispatchRadius
import Sawari.com.model.maskReferralPhone
import Sawari.com.model.normalizeReferralCode
import Sawari.com.model.validateApplyReferralCode
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.localizedName
import Sawari.com.ui.i18n.localizedTagline
import Sawari.com.ui.i18n.stringsFor
import Sawari.com.verification.CaptainFaceVerifier
import Sawari.com.viewmodel.AccountDeletionGuard
import Sawari.com.viewmodel.PersistentSessionTarget
import Sawari.com.viewmodel.resolvePersistentSessionTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SawariGrowthLogicUnitTest {

    @Test
    fun userPromo_flatAndPercentDiscount_respectsMinFareAndMaxCap() {
        val flatPromo = UserPromo(
            id = "p1",
            code = "BIJNOR20",
            discountType = "FLAT",
            discountValue = 20L,
            minRideFare = 50L,
            isActive = true
        )
        assertEquals(0L, flatPromo.calculateDiscount(40L))
        assertEquals(20L, flatPromo.calculateDiscount(100L))

        val pctPromo = UserPromo(
            id = "p2",
            code = "SAWARI10",
            discountType = "PERCENT",
            discountValue = 10L,
            maxDiscountInr = 50L,
            minRideFare = 60L,
            isActive = true
        )
        assertEquals(0L, pctPromo.calculateDiscount(50L))
        assertEquals(10L, pctPromo.calculateDiscount(100L))
        assertEquals(50L, pctPromo.calculateDiscount(800L))
    }

    @Test
    fun rideTotalFare_matchesOriginalAndDiscountSplit() {
        val ride = SawariRide(
            id = "r1",
            originalFareInr = 100L,
            discountInr = 20L,
            promoCode = "BIJNOR20",
            fareInr = 80L
        )
        assertEquals(100L, ride.totalRideFareInr)
        assertEquals(20L, ride.discountInr)
        assertEquals(80L, ride.fareInr)
    }

    @Test
    fun globalFreePassCampaign_respectsWindowAndUnlocksCaptainOnline() {
        val now = 1_700_000_000_000L
        val activeCampaign = GlobalFreePassCampaign(
            enabled = true,
            title = "Festival Free Pass",
            startTimeMillis = now - 60_000L,
            endTimeMillis = now + 60_000L
        )
        val expiredCampaign = activeCampaign.copy(endTimeMillis = now - 1_000L)
        val captainWithoutPass = SawariCaptain(
            userId = "cap1",
            kycStatus = "approved",
            dutyPassExpiresAt = 0L
        )

        assertTrue(activeCampaign.isCurrentlyActive(now))
        assertFalse(expiredCampaign.isCurrentlyActive(now))
        // Going online no longer requires an active Duty Pass; pass/campaign controls commission waiver.
        assertTrue(captainWithoutPass.canGoOnline(now, globalFreePassActive = false))
        assertTrue(captainWithoutPass.canGoOnline(now, globalFreePassActive = true))
        assertFalse(captainWithoutPass.hasDutyPassCommissionWaiver(now, globalFreePassActive = false))
        assertTrue(captainWithoutPass.hasDutyPassCommissionWaiver(now, globalFreePassActive = true))
    }

    @Test
    fun appSettings_forceUpdateEnforcedByVersionCodeAndSemver() {
        val sameVersion = AppSettings(requiredVersionName = "1.0", requiredVersionCode = 1)
        assertFalse(sameVersion.requiresForceUpdate(currentVersionCode = 1, currentVersionName = "1.0"))

        val higherCode = AppSettings(requiredVersionName = "1.0", requiredVersionCode = 2)
        assertTrue(higherCode.requiresForceUpdate(currentVersionCode = 1, currentVersionName = "1.0"))

        val higherSemver = AppSettings(requiredVersionName = "1.2.0", requiredVersionCode = 1)
        assertTrue(higherSemver.requiresForceUpdate(currentVersionCode = 1, currentVersionName = "1.0"))
        assertFalse(higherSemver.requiresForceUpdate(currentVersionCode = 1, currentVersionName = "1.2.0"))
    }

    @Test
    fun waitingTimer_freeWindowAndAutoCharge_calculatesAccurately() {
        val arrivedAt = 1_700_000_000_000L
        val ride = SawariRide(
            id = "ride_wait_1",
            status = "accepted",
            arrivedAtPickupAt = arrivedAt,
            freeWaitingMinutes = 3L,
            waitingChargeRatePerMin = 2L
        )

        // Before arrival: full 180s free window, ₹0 waiting charge
        val beforeArrival = ride.copy(arrivedAtPickupAt = 0L)
        assertEquals(180L, beforeArrival.freeWaitingRemainingSeconds(arrivedAt))
        assertEquals(0L, beforeArrival.paidWaitingOvertimeSeconds(arrivedAt))
        assertEquals(0L, beforeArrival.calculateLiveWaitingCharge(arrivedAt))

        // At 1m 30s after arrival: 90s free remaining, ₹0 waiting charge
        val at90s = arrivedAt + 90_000L
        assertEquals(90L, ride.freeWaitingRemainingSeconds(at90s))
        assertEquals(0L, ride.paidWaitingOvertimeSeconds(at90s))
        assertEquals(0L, ride.calculateLiveWaitingCharge(at90s))

        // Exactly at 3m 00s: 0s remaining, still ₹0 waiting charge
        val at3m = arrivedAt + 180_000L
        assertEquals(0L, ride.freeWaitingRemainingSeconds(at3m))
        assertEquals(0L, ride.paidWaitingOvertimeSeconds(at3m))
        assertEquals(0L, ride.calculateLiveWaitingCharge(at3m))

        // At 3m 01s: 1s overtime -> 1 started billable minute -> ₹2
        val at3m01s = arrivedAt + 181_000L
        assertEquals(1L, ride.paidWaitingOvertimeSeconds(at3m01s))
        assertEquals(2L, ride.calculateLiveWaitingCharge(at3m01s))

        // At 4m 05s: 65s overtime -> 2 started billable minutes -> ₹4 (or ₹10 with Admin ₹5/min override)
        val at4m05s = arrivedAt + 245_000L
        assertEquals(65L, ride.paidWaitingOvertimeSeconds(at4m05s))
        assertEquals(4L, ride.calculateLiveWaitingCharge(at4m05s))
        assertEquals(10L, ride.calculateLiveWaitingCharge(at4m05s, ratePerMinOverride = 5L))

        // Once ONGOING: locked waitingChargeInr is returned regardless of elapsed time
        val ongoingRide = ride.copy(status = "ongoing", waitingChargeInr = 4L)
        assertEquals(4L, ongoingRide.calculateLiveWaitingCharge(arrivedAt + 900_000L))
    }

    @Test
    fun rideInProgress_identifiesActiveStatusesForSafeSuspensionHandling() {
        assertTrue(SawariRide(status = "accepted").isRideInProgress())
        assertTrue(SawariRide(status = "arrived").isRideInProgress())
        assertTrue(SawariRide(status = "ongoing").isRideInProgress())
        assertFalse(SawariRide(status = "searching").isRideInProgress())
        assertFalse(SawariRide(status = "completed").isRideInProgress())
        assertFalse(SawariRide(status = "cancelled").isRideInProgress())
    }

    @Test
    fun suspendedCaptain_blocksOnlineAndFreezesDutyPassRemainingTime() {
        val now = 1_700_000_000_000L
        val sixHoursMs = 6L * 3_600_000L
        val suspendedCaptain = SawariCaptain(
            userId = "cap_susp",
            kycStatus = "approved",
            status = "suspended",
            isSuspended = true,
            suspendReason = "Overcharging dispute under review",
            suspendCount = 2,
            dutyPassExpiresAt = 0L,
            pausedDutyPassRemainingMs = sixHoursMs
        )
        assertTrue(suspendedCaptain.isEffectivelySuspended)
        assertFalse(suspendedCaptain.canGoOnline(now, globalFreePassActive = true))
        assertEquals(sixHoursMs, suspendedCaptain.effectiveDutyPassRemainingMs(now))

        // After Admin unsuspends, remaining time is added to currentTime
        val resumedAt = now + 24L * 3_600_000L
        val resumedCaptain = suspendedCaptain.copy(
            status = "active",
            isSuspended = false,
            suspendReason = "",
            dutyPassExpiresAt = resumedAt + suspendedCaptain.pausedDutyPassRemainingMs,
            pausedDutyPassRemainingMs = 0L
        )
        assertFalse(resumedCaptain.isEffectivelySuspended)
        assertTrue(resumedCaptain.canGoOnline(resumedAt, globalFreePassActive = false))
        assertEquals(sixHoursMs, resumedCaptain.effectiveDutyPassRemainingMs(resumedAt))

        val suspendedUser = SawariUser(userId = "u1", isSuspended = true, suspendCount = 1)
        assertTrue(suspendedUser.isEffectivelySuspended)
    }

    @Test
    fun supportComplaint_tracksOpenStatusAndDualAdminUnreadCounts() {
        val openTicket = SupportComplaint(
            id = "c1",
            ticketNumber = "#TKT-1001",
            status = "open",
            unreadForAdminFromUser = 2,
            unreadForAdminFromCaptain = 1
        )
        assertTrue(openTicket.isOpen)
        assertEquals(3, openTicket.totalAdminUnread)

        val resolvedTicket = openTicket.copy(status = "resolved")
        assertFalse(resolvedTicket.isOpen)
    }

    @Test
    fun sawariUser_lockedWelcomeBonus_tracksCountdownExpiryAndFirstRideUnlock() {
        val now = 1_700_000_000_000L
        val twoHoursMs = 2L * 3_600_000L
        val newUser = SawariUser(
            userId = "u_welcome",
            walletBalance = 0L,
            lockedBonusBalance = 50L,
            lockedBonusExpiresAt = now + twoHoursMs,
            hasCompletedFirstRide = false
        )

        // Active locked bonus before expiry
        assertTrue(newUser.hasActiveLockedBonus(now))
        assertFalse(newUser.isLockedBonusExpired(now))
        assertEquals(twoHoursMs, newUser.lockedBonusRemainingMs(now))

        // At and after expiry timestamp -> expired and no longer active
        val atExpiry = now + twoHoursMs
        assertFalse(newUser.hasActiveLockedBonus(atExpiry))
        assertTrue(newUser.isLockedBonusExpired(atExpiry))
        assertEquals(0L, newUser.lockedBonusRemainingMs(atExpiry))

        val pastExpiry = atExpiry + 60_000L
        assertFalse(newUser.hasActiveLockedBonus(pastExpiry))
        assertTrue(newUser.isLockedBonusExpired(pastExpiry))
        assertEquals(0L, newUser.lockedBonusRemainingMs(pastExpiry))

        // After 1st ride completes -> unlocked, neither active-locked nor expired
        val unlockedUser = newUser.copy(
            walletBalance = 50L,
            lockedBonusBalance = 0L,
            hasCompletedFirstRide = true
        )
        assertFalse(unlockedUser.hasActiveLockedBonus(now))
        assertFalse(unlockedUser.isLockedBonusExpired(pastExpiry))
        assertEquals(0L, unlockedUser.lockedBonusRemainingMs(now))
    }

    @Test
    fun calculateWalletPaymentSplit_deductsOnlyUsableWalletBalance() {
        // Checkbox OFF -> never deducts wallet
        assertEquals(0L to 100L, calculateWalletPaymentSplit(payableFareInr = 100L, usableWalletBalanceInr = 150L, useWallet = false))

        // Zero usable balance -> full cash
        assertEquals(0L to 100L, calculateWalletPaymentSplit(payableFareInr = 100L, usableWalletBalanceInr = 0L, useWallet = true))

        // Partial wallet coverage
        assertEquals(40L to 60L, calculateWalletPaymentSplit(payableFareInr = 100L, usableWalletBalanceInr = 40L, useWallet = true))

        // Full wallet coverage -> ₹0 cash to pay
        assertEquals(80L to 0L, calculateWalletPaymentSplit(payableFareInr = 80L, usableWalletBalanceInr = 120L, useWallet = true))

        // Exact match
        assertEquals(55L to 0L, calculateWalletPaymentSplit(payableFareInr = 55L, usableWalletBalanceInr = 55L, useWallet = true))
    }

    @Test
    fun bijnorFareEngine_appliesCustomBikeAutoPricingAndSurgeMultiplier() {
        val customSettings = FareSettings(
            bikeBaseFareInr = 25L,
            bikePerKmInr = 10L,
            autoBaseFareInr = 40L,
            autoPerKmInr = 15L,
            surgeEnabled = false,
            surgePercent = 25L
        )

        // Surge OFF: Bike = 25 + (4 * 10) = 65; Auto = 40 + (4 * 15) = 100
        assertEquals(65L, BijnorGeoFence.calculateFareInr(VehicleType.BIKE, 4.0, customSettings))
        assertEquals(100L, BijnorGeoFence.calculateFareInr(VehicleType.AUTO, 4.0, customSettings))

        // Surge ON (+25%): Bike = round(65 * 1.25) = 81; Auto = round(100 * 1.25) = 125
        val surgeSettings = customSettings.copy(surgeEnabled = true, surgePercent = 25L)
        assertEquals(81L, BijnorGeoFence.calculateFareInr(VehicleType.BIKE, 4.0, surgeSettings))
        assertEquals(125L, BijnorGeoFence.calculateFareInr(VehicleType.AUTO, 4.0, surgeSettings))
    }

    @Test
    fun rideAndDispatch_effectiveCashToPay_reflectsWalletDeduction() {
        val partialWalletRide = SawariRide(
            id = "ride_w1",
            originalFareInr = 120L,
            discountInr = 20L,
            fareInr = 100L,
            walletPaidAmount = 40L,
            cashToPay = 60L
        )
        assertEquals(60L, partialWalletRide.effectiveCashToPayInr)

        val fullWalletRide = partialWalletRide.copy(walletPaidAmount = 100L, cashToPay = 0L)
        assertEquals(0L, fullWalletRide.effectiveCashToPayInr)

        val cashOnlyRide = partialWalletRide.copy(walletPaidAmount = 0L, cashToPay = 100L)
        assertEquals(100L, cashOnlyRide.effectiveCashToPayInr)

        val dispatchWithWallet = DispatchRequest(
            id = "disp_w1",
            originalFareInr = 120L,
            discountInr = 0L,
            fareInr = 120L,
            walletPaidAmount = 50L,
            cashToPay = 70L
        )
        assertEquals(70L, dispatchWithWallet.effectiveCashToPayInr)
        assertEquals(0L, dispatchWithWallet.copy(walletPaidAmount = 120L, cashToPay = 0L).effectiveCashToPayInr)
    }

    @Test
    fun accountDeletionGuard_neverTriggersBeforeProfileLoads_andTriggersOnlyAfterDeletion() {
        val guard = AccountDeletionGuard()
        guard.reset("9876543210")

        // Initial null snapshot before profile finishes loading -> MUST NOT trigger logout
        assertFalse(guard.wasLoaded)
        assertFalse(guard.onSnapshot("9876543210", exists = false))
        assertFalse(guard.wasLoaded)

        // Live profile snapshot arrives -> marks wasLoaded = true, does not log out
        assertFalse(guard.onSnapshot("9876543210", exists = true))
        assertTrue(guard.wasLoaded)

        // Admin deletes account while active -> triggers forced logout immediately
        assertTrue(guard.onSnapshot("9876543210", exists = false))

        // Switching to a new test account UID resets wasLoaded to false
        assertFalse(guard.onSnapshot("9998887776", exists = false))
        assertFalse(guard.wasLoaded)
        assertFalse(guard.onSnapshot("9998887776", exists = true))
        assertTrue(guard.wasLoaded)
        assertTrue(guard.onSnapshot("9998887776", exists = false))
    }

    @Test
    fun locationLabels_strictlyNeverContainRawGpsCoordinates() {
        val fallbackLabel = BijnorGeoFence.formatCoordinatesLabel(29.3724, 78.3700)
        assertFalse(fallbackLabel.contains("°"))
        assertFalse(fallbackLabel.contains("29.3724"))
        assertFalse(fallbackLabel.contains("78.3700"))
        assertTrue(fallbackLabel.contains("Bijnor"))

        val legacyRaw = "Bijnor District (29.3724° N, 78.3700° E)"
        val cleanedLegacy = BijnorGeoFence.sanitizeLocationLabel(legacyRaw, 29.3724, 78.3700, isPickup = true)
        assertFalse(cleanedLegacy.contains("°"))
        assertFalse(cleanedLegacy.contains("29.3724"))
        assertTrue(cleanedLegacy.contains("Bijnor"))

        val realAddress = "Civil Lines, Bijnor, Uttar Pradesh"
        assertEquals(realAddress, BijnorGeoFence.sanitizeLocationLabel(realAddress, 29.3724, 78.1358))

        val bareCoords = "29.4426, 78.4342"
        val cleanedBare = BijnorGeoFence.sanitizeLocationLabel(bareCoords, 29.4426, 78.4342, isPickup = false)
        assertEquals("Nagina, Bijnor", cleanedBare)
    }

    @Test
    fun arrivalProximityLock_unlocksOnlyWithin200MetersOfPickup() {
        val pickupLat = 29.3724
        val pickupLng = 78.1358

        // Same point (0m) -> unlocked
        assertTrue(BijnorGeoFence.isWithinArrivalProximity(pickupLat, pickupLng, pickupLat, pickupLng))

        // ~111m North (+0.001 deg lat) -> unlocked (<= 200m)
        val nearMeters = BijnorGeoFence.calculateStraightDistanceMeters(pickupLat + 0.001, pickupLng, pickupLat, pickupLng)
        assertTrue(nearMeters in 100.0..125.0)
        assertTrue(BijnorGeoFence.isWithinArrivalProximity(pickupLat + 0.001, pickupLng, pickupLat, pickupLng))
        assertTrue(BijnorGeoFence.formatDistanceMeters(nearMeters).endsWith("m"))

        // ~556m North (+0.005 deg lat) -> locked (> 200m)
        val farMeters = BijnorGeoFence.calculateStraightDistanceMeters(pickupLat + 0.005, pickupLng, pickupLat, pickupLng)
        assertTrue(farMeters > 200.0)
        assertFalse(BijnorGeoFence.isWithinArrivalProximity(pickupLat + 0.005, pickupLng, pickupLat, pickupLng))

        // 1.5 km distance formatting
        assertEquals("1.5 km", BijnorGeoFence.formatDistanceMeters(1500.0))
    }

    @Test
    fun captainDutyPassGate_blocksOnDutyWhenExpiredAndAllowsWithActivePassOrCampaign() {
        val now = 1_700_000_000_000L
        val noPassCaptain = SawariCaptain(
            userId = "cap_gate_1",
            name = "Vikram",
            dutyPassExpiresAt = now - 60_000L,
            onlineActive = false
        )

        // Inactive pass + inactive campaign -> still allowed On-Duty (no commission waiver)
        assertTrue(noPassCaptain.canGoOnline(nowMillis = now, globalFreePassActive = false))
        assertFalse(noPassCaptain.hasDutyPassCommissionWaiver(nowMillis = now, globalFreePassActive = false))

        // Inactive pass + active global free campaign -> allowed with commission waiver
        assertTrue(noPassCaptain.canGoOnline(nowMillis = now, globalFreePassActive = true))
        assertTrue(noPassCaptain.hasDutyPassCommissionWaiver(nowMillis = now, globalFreePassActive = true))

        // Active unexpired pass -> allowed with commission waiver
        val activePassCaptain = noPassCaptain.copy(dutyPassExpiresAt = now + 3_600_000L)
        assertTrue(activePassCaptain.canGoOnline(nowMillis = now, globalFreePassActive = false))
        assertTrue(activePassCaptain.hasDutyPassCommissionWaiver(nowMillis = now, globalFreePassActive = false))

        // Suspended captain -> blocked even with active pass & campaign
        val suspendedCaptain = activePassCaptain.copy(isSuspended = true)
        assertFalse(suspendedCaptain.canGoOnline(nowMillis = now, globalFreePassActive = true))
        assertFalse(suspendedCaptain.hasDutyPassCommissionWaiver(nowMillis = now, globalFreePassActive = true))
    }

    @Test
    fun dutyPassWaiver_appliesPlatformFeeOnlyWhileNoPassChargesCommissionPlusFee() {
        val adminPercent10 = OperationsSettings(
            platformFeeInr = 2L,
            cashWalletDebitMode = Sawari.com.model.SETTLEMENT_MODE_PERCENT,
            cashWalletDebitPercent = 10.0,
            onlineWalletCreditMode = Sawari.com.model.SETTLEMENT_MODE_PERCENT,
            onlineCaptainCreditPercent = 90.0
        )

        // WITH active Duty Pass -> Platform Fee (₹2) ONLY, 0% commission
        val withPassOps = adminPercent10.forCaptainDutyPassStatus(hasActiveDutyPass = true)
        val passCash = calculateRideSettlement(
            baseFareInr = 98L, platformFeeInr = 2L, discountInr = 0L,
            walletPaidInr = 0L, cashToCollectInr = 100L, operationsSettings = withPassOps
        )
        val passOnline = calculateRideSettlement(
            baseFareInr = 98L, platformFeeInr = 2L, discountInr = 0L,
            walletPaidInr = 0L, onlinePaidInr = 100L, cashToCollectInr = 0L, operationsSettings = withPassOps
        )
        val passHybrid = calculateRideSettlement(
            baseFareInr = 98L, platformFeeInr = 2L, discountInr = 0L,
            walletPaidInr = 50L, cashToCollectInr = 50L, operationsSettings = withPassOps
        )
        assertEquals(2L, passCash.platformFeeDebitInr)
        assertEquals(98L, passOnline.walletEarningCreditInr)
        assertEquals(2L, passOnline.sawariRetainedInr)
        assertEquals(2L, passHybrid.sawariRetainedInr)

        // WITHOUT active Duty Pass -> 10% Commission (₹10) + Platform Fee (₹2) = ₹12
        val noPassOps = adminPercent10.forCaptainDutyPassStatus(hasActiveDutyPass = false)
        val noPassCash = calculateRideSettlement(
            baseFareInr = 98L, platformFeeInr = 2L, discountInr = 0L,
            walletPaidInr = 0L, cashToCollectInr = 100L, operationsSettings = noPassOps
        )
        val noPassOnline = calculateRideSettlement(
            baseFareInr = 98L, platformFeeInr = 2L, discountInr = 0L,
            walletPaidInr = 0L, onlinePaidInr = 100L, cashToCollectInr = 0L, operationsSettings = noPassOps
        )
        val noPassHybrid = calculateRideSettlement(
            baseFareInr = 98L, platformFeeInr = 2L, discountInr = 0L,
            walletPaidInr = 50L, cashToCollectInr = 50L, operationsSettings = noPassOps
        )
        assertEquals(12L, noPassCash.platformFeeDebitInr)
        assertEquals(88L, noPassOnline.walletEarningCreditInr)
        assertEquals(12L, noPassOnline.sawariRetainedInr)
        // Hybrid: 10% of ₹50 (₹5) + ₹2 + 10% of ₹50 (₹5) = ₹12 (no double flat fee)
        assertEquals(12L, noPassHybrid.sawariRetainedInr)

        // Admin FLAT_PLUS_PERCENT with 20% commission
        val admin20 = OperationsSettings(
            platformFeeInr = 3L,
            cashWalletDebitMode = Sawari.com.model.SETTLEMENT_MODE_FLAT_PLUS_PERCENT,
            cashWalletDebitFlatInr = 3L,
            cashWalletDebitPercent = 20.0,
            onlineWalletCreditMode = Sawari.com.model.SETTLEMENT_MODE_FLAT_PLUS_PERCENT,
            onlinePlatformDeductionFlatInr = 3L,
            onlineCaptainCreditPercent = 80.0
        )
        val noPass20 = admin20.forCaptainDutyPassStatus(hasActiveDutyPass = false)
        val withPass20 = admin20.forCaptainDutyPassStatus(hasActiveDutyPass = true)
        assertEquals(23L, noPass20.resolveCashRideWalletDebitInr(100L, 3L))
        assertEquals(77L, noPass20.resolveOnlineRideCaptainCreditInr(100L, 3L))
        assertEquals(3L, withPass20.resolveCashRideWalletDebitInr(100L, 3L))
        assertEquals(97L, withPass20.resolveOnlineRideCaptainCreditInr(100L, 3L))
    }

    @Test
    fun synchronizedDropPaymentAndRatingLifecycle_tracksProgressAndAutoRatingPrompt() {
        val ongoing = SawariRide(
            id = "ride_sync_1",
            status = RideStatus.ONGOING.wireValue,
            waitingChargeInr = 6L,
            fareInr = 90L,
            walletPaidAmount = 30L,
            cashToPay = 60L
        )
        assertTrue(ongoing.isRideInProgress())
        assertFalse(ongoing.needsUserRating())
        assertEquals(6L, ongoing.calculateLiveWaitingCharge())

        // Captain confirms Yes on "Reached Drop Location"
        val reachedDrop = ongoing.copy(status = RideStatus.REACHED_DROP.wireValue)
        assertTrue(reachedDrop.isRideInProgress())
        assertFalse(reachedDrop.needsUserRating())
        assertEquals(6L, reachedDrop.calculateLiveWaitingCharge())

        // Captain taps "Complete Ride" -> synchronized Payment Summary on both screens
        val awaitingPayment = reachedDrop.copy(status = RideStatus.AWAITING_PAYMENT.wireValue)
        assertTrue(awaitingPayment.isRideInProgress())
        assertFalse(awaitingPayment.needsUserRating())
        assertEquals(60L, awaitingPayment.effectiveCashToPayInr)
        assertEquals(6L, awaitingPayment.calculateLiveWaitingCharge())

        // Captain taps "Collect Amount" -> COMPLETED -> User payment box auto-dismisses into "Rate Your Captain"
        val completedUnrated = awaitingPayment.copy(status = RideStatus.COMPLETED.wireValue)
        assertFalse(completedUnrated.isRideInProgress())
        assertTrue(completedUnrated.needsUserRating())

        // User submits 5-star rating -> returns cleanly to booking screen
        val completedRated = completedUnrated.copy(rating = 5L)
        assertFalse(completedRated.needsUserRating())

        // Or User taps "Skip" -> also returns cleanly to booking screen without re-prompting
        val completedSkipped = completedUnrated.copy(ratingSkipped = true)
        assertFalse(completedSkipped.needsUserRating())
    }

    @Test
    fun adminDutyPassPauseResumeRemove_preservesTimeBlocksOnlineAndRevokesCleanly() {
        val now = 1_700_000_000_000L
        val fiveHoursMs = 5L * 3_600_000L
        val activeCaptain = SawariCaptain(
            userId = "cap_pass_admin_1",
            kycStatus = "approved",
            dutyPassExpiresAt = now + fiveHoursMs,
            dutyPassPaused = false,
            dutyPassRemainingMs = 0L,
            onlineActive = true
        )

        assertTrue(activeCaptain.hasValidDutyPass(now))
        assertTrue(activeCaptain.hasActiveOrPausedDutyPass(now))
        assertTrue(activeCaptain.canGoOnline(now, globalFreePassActive = false))
        assertEquals(fiveHoursMs, activeCaptain.effectiveDutyPassRemainingMs(now))

        // Admin taps "Pause Pass": saves remaining time, flags dutyPassPaused, blocks On Duty (even with global campaign)
        val pausedCaptain = activeCaptain.copy(
            dutyPassPaused = true,
            dutyPassRemainingMs = fiveHoursMs,
            onlineActive = false
        )
        assertFalse(pausedCaptain.hasValidDutyPass(now))
        assertTrue(pausedCaptain.hasActiveOrPausedDutyPass(now))
        assertFalse(pausedCaptain.canGoOnline(now, globalFreePassActive = false))
        assertFalse(pausedCaptain.canGoOnline(now, globalFreePassActive = true))
        assertEquals(fiveHoursMs, pausedCaptain.effectiveDutyPassRemainingMs(now + 86_400_000L))

        // Admin taps "Resume Pass" 12 hours later: restores exact remaining time from resume timestamp
        val resumeTime = now + 12L * 3_600_000L
        val resumedCaptain = pausedCaptain.copy(
            dutyPassPaused = false,
            dutyPassExpiresAt = resumeTime + pausedCaptain.dutyPassRemainingMs,
            dutyPassRemainingMs = 0L
        )
        assertTrue(resumedCaptain.hasValidDutyPass(resumeTime))
        assertTrue(resumedCaptain.hasActiveOrPausedDutyPass(resumeTime))
        assertTrue(resumedCaptain.canGoOnline(resumeTime, globalFreePassActive = false))
        assertEquals(fiveHoursMs, resumedCaptain.effectiveDutyPassRemainingMs(resumeTime))

        // Admin taps "Remove Pass": permanently clears pass & blocks On Duty until a new pass is bought
        val removedCaptain = resumedCaptain.copy(
            dutyPassExpiresAt = 0L,
            dutyPassPaused = false,
            dutyPassRemainingMs = 0L,
            onlineActive = false
        )
        assertFalse(removedCaptain.hasValidDutyPass(resumeTime))
        assertFalse(removedCaptain.hasActiveOrPausedDutyPass(resumeTime))
        assertTrue(removedCaptain.canGoOnline(resumeTime, globalFreePassActive = false))
        assertFalse(removedCaptain.hasDutyPassCommissionWaiver(resumeTime, globalFreePassActive = false))
        assertEquals(0L, removedCaptain.effectiveDutyPassRemainingMs(resumeTime))
    }

    @Test
    fun captainWalletTopUp_enforcesMin200MandatoryProofPendingLockAnd24hFakeProofBlock() {
        val now = 1_700_000_000_000L

        // Below ₹200 -> exact required error
        assertEquals(
            "Minimum wallet top-up is ₹200",
            validateCaptainTopUpSubmission(
                amount = 199L,
                utrNumber = "123456789012",
                screenshotBase64 = "data:image/jpeg;base64,abc",
                hasPendingRequest = false,
                topUpBlockedUntil = 0L,
                nowMillis = now
            )
        )

        // Missing screenshot -> rejected
        assertEquals(
            "Payment screenshot is mandatory.",
            validateCaptainTopUpSubmission(
                amount = MIN_CAPTAIN_WALLET_TOPUP_INR,
                utrNumber = "123456789012",
                screenshotBase64 = "",
                hasPendingRequest = false,
                topUpBlockedUntil = 0L,
                nowMillis = now
            )
        )

        // Incomplete 12-digit UTR -> rejected
        assertTrue(
            validateCaptainTopUpSubmission(
                amount = 300L,
                utrNumber = "12345",
                screenshotBase64 = "base64proof",
                hasPendingRequest = false,
                topUpBlockedUntil = 0L,
                nowMillis = now
            )?.contains("12-digit UTR") == true
        )

        // 1 Pending Request Lock -> blocked while pending
        assertTrue(
            validateCaptainTopUpSubmission(
                amount = 500L,
                utrNumber = "123456789012",
                screenshotBase64 = "base64proof",
                hasPendingRequest = true,
                topUpBlockedUntil = 0L,
                nowMillis = now
            )?.contains("pending") == true
        )

        // 24-hour Fake Proof Block -> blocked until expiry, unlocked after 24h
        val blockedUntil = now + FAKE_PROOF_TOPUP_BLOCK_MS
        val blockedCaptain = SawariCaptain(userId = "cap_fake", topUpBlockedUntil = blockedUntil)
        assertTrue(blockedCaptain.isTopUpBlocked(now))
        assertEquals(FAKE_PROOF_TOPUP_BLOCK_MS, blockedCaptain.topUpBlockRemainingMs(now))
        assertTrue(
            validateCaptainTopUpSubmission(
                amount = 200L,
                utrNumber = "123456789012",
                screenshotBase64 = "base64proof",
                hasPendingRequest = false,
                topUpBlockedUntil = blockedUntil,
                nowMillis = now + 60_000L
            )?.contains("24 hours") == true
        )

        // After 24h expires + valid ₹200 + 12-digit UTR + screenshot -> passes cleanly
        val afterBlock = blockedUntil + 1_000L
        assertFalse(blockedCaptain.isTopUpBlocked(afterBlock))
        assertEquals(0L, blockedCaptain.topUpBlockRemainingMs(afterBlock))
        assertEquals(
            null,
            validateCaptainTopUpSubmission(
                amount = 200L,
                utrNumber = "123456789012",
                screenshotBase64 = "base64proof",
                hasPendingRequest = false,
                topUpBlockedUntil = blockedUntil,
                nowMillis = afterBlock
            )
        )
    }

    @Test
    fun notificationsAndPrivacyPolicy_constantsAndModelFieldsAreConfigured() {
        assertEquals(
            "https://shakir0786.github.io/Sawari/privacy.html",
            Sawari.com.model.SAWARI_PRIVACY_POLICY_URL
        )
        assertEquals(
            "sawari_general_updates",
            Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL
        )
        assertEquals(
            "sawari_ride_alerts",
            Sawari.com.model.NOTIFICATION_CHANNEL_RIDE_ALERTS
        )
        assertEquals(
            "sawari_otp_alerts",
            Sawari.com.model.NOTIFICATION_CHANNEL_OTP
        )
        assertEquals("Sawari Ride OTP", Sawari.com.model.RIDE_OTP_NOTIFICATION_TITLE)
        assertEquals("Sawari Parcel OTP", Sawari.com.model.PARCEL_OTP_NOTIFICATION_TITLE)
        assertEquals("Aapka ride start OTP 4829 hai", Sawari.com.model.formatRideOtpNotificationBody("4829"))
        assertEquals("Aapka parcel pickup OTP 7315 hai", Sawari.com.model.formatParcelOtpNotificationBody("7315"))
        assertEquals(30, Sawari.com.model.INCOMING_RIDE_ALERT_TIMEOUT_SECONDS)

        val user = SawariUser(userId = "u_fcm", name = "Aarav", fcmToken = "tok_user_123")
        val captain = SawariCaptain(userId = "c_fcm", name = "Vikram", fcmToken = "tok_cap_456")
        assertEquals("tok_user_123", user.fcmToken)
        assertEquals("tok_cap_456", captain.fcmToken)
    }

    @Test
    fun rideAndParcelOtp_generationAndStrictValidationWithoutBypass() {
        val generated = List(20) { Sawari.com.model.generateFourDigitOtp() }
        assertTrue(generated.all { otp -> otp.length == 4 && otp.all { it.isDigit() } && otp.toInt() in 1000..9999 })

        // Exact 4-digit OTP succeeds (ignoring surrounding whitespace)
        assertTrue(Sawari.com.model.validateFourDigitPickupOtp("4821", "4821"))
        assertTrue(Sawari.com.model.validateFourDigitPickupOtp("4821", " 4821 "))

        // Wrong OTPs including former "0000" dev bypass MUST fail strictly
        assertFalse(Sawari.com.model.validateFourDigitPickupOtp("4821", "0000"))
        assertFalse(Sawari.com.model.validateFourDigitPickupOtp("4821", "4822"))
        assertFalse(Sawari.com.model.validateFourDigitPickupOtp("4821", "482"))
        assertFalse(Sawari.com.model.validateFourDigitPickupOtp("4821", ""))
        assertFalse(Sawari.com.model.validateFourDigitPickupOtp("", "4821"))
        assertFalse(Sawari.com.model.validateFourDigitPickupOtp("0000", "0000").not())
    }

    @Test
    fun threeTierSlabPricing_calculatesAllSixCategoriesAndSharingSeatsAccurately() {
        val defaults = FareSettings()

        // 1. Bike Taxi: <=3km -> ₹20, 3-15km -> ₹3/km, >15km -> ₹6/km
        assertEquals(20L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.BIKE_TAXI, 2.5, 1, defaults))
        assertEquals(20L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.BIKE_TAXI, 3.0, 1, defaults))
        // 10 km -> 20 + (7 * 3) = 41
        assertEquals(41L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.BIKE_TAXI, 10.0, 1, defaults))
        // 20 km -> 20 + (12 * 3) + (5 * 6) = 20 + 36 + 30 = 86
        assertEquals(86L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.BIKE_TAXI, 20.0, 1, defaults))

        // 2. E-Rickshaw (Sharing - Per Seat): <=4km -> ₹15, 4-15km -> ₹1.5/km, >15km -> ₹2.5/km
        assertEquals(15L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.E_RICKSHAW_SHARING, 4.0, 1, defaults))
        assertEquals(45L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.E_RICKSHAW_SHARING, 4.0, 3, defaults))
        // 10 km -> 15 + (6 * 1.5) = 24; 4 seats -> 96
        assertEquals(24L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.E_RICKSHAW_SHARING, 10.0, 1, defaults))
        assertEquals(96L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.E_RICKSHAW_SHARING, 10.0, 4, defaults))
        // 19 km -> 15 + (11 * 1.5) + (4 * 2.5) = 15 + 16.5 + 10 = 41.5 -> round to 42; 2 seats -> 83
        assertEquals(42L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.E_RICKSHAW_SHARING, 19.0, 1, defaults))
        assertEquals(83L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.E_RICKSHAW_SHARING, 19.0, 2, defaults))

        // 3. E-Rickshaw (Full - Reserve): <=4km -> ₹50, 4-15km -> ₹6/km, >15km -> ₹10/km
        assertEquals(50L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.E_RICKSHAW_FULL, 3.2, 1, defaults))
        // 10 km -> 50 + (6 * 6) = 86
        assertEquals(86L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.E_RICKSHAW_FULL, 10.0, 1, defaults))
        // 20 km -> 50 + (11 * 6) + (5 * 10) = 50 + 66 + 50 = 166
        assertEquals(166L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.E_RICKSHAW_FULL, 20.0, 1, defaults))

        // 4. Auto (Sharing - Per Seat): <=4km -> ₹15, 4-15km -> ₹2/km, >15km -> ₹3.5/km (1-3 seats)
        assertEquals(15L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.AUTO_SHARING, 4.0, 1, defaults))
        assertEquals(45L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.AUTO_SHARING, 4.0, 3, defaults))
        // Seats clamped to max 3 for Auto Sharing even if 4 passed
        assertEquals(45L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.AUTO_SHARING, 4.0, 4, defaults))
        // 17 km -> 15 + (11 * 2) + (2 * 3.5) = 15 + 22 + 7 = 44; 2 seats -> 88
        assertEquals(88L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.AUTO_SHARING, 17.0, 2, defaults))

        // 5. Auto (Full - Reserve): <=3km -> ₹40, 3-15km -> ₹7/km, >15km -> ₹12/km
        assertEquals(40L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.AUTO_FULL, 2.0, 1, defaults))
        // 18 km -> 40 + (12 * 7) + (3 * 12) = 40 + 84 + 36 = 160
        assertEquals(160L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.AUTO_FULL, 18.0, 1, defaults))

        // 6. Car / Taxi (Full 4-Seater): <=3km -> ₹80, 3-15km -> ₹12/km, >15km -> ₹15/km
        assertEquals(80L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.CAR_TAXI, 3.0, 1, defaults))
        // 10 km -> 80 + (7 * 12) = 164
        assertEquals(164L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.CAR_TAXI, 10.0, 1, defaults))
        // 20 km -> 80 + (12 * 12) + (5 * 15) = 80 + 144 + 75 = 299
        assertEquals(299L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.CAR_TAXI, 20.0, 1, defaults))

        // Custom Admin slab + surge (+20%) -> Car Taxi 3km base ₹100 * 1.2 = ₹120
        val customSurge = defaults.copy(
            carTaxiSlab = FareSlabConfig(3.0, 100.0, 15.0, 14.0, 18.0),
            surgeEnabled = true,
            surgePercent = 20L
        )
        assertEquals(120L, BijnorGeoFence.calculateSlabFareInr(BookingCategory.CAR_TAXI, 2.5, 1, customSurge))
    }

    @Test
    fun captainKycValidation_supportsStandardBikeCarTaxiAndLowSpeedEvRules() {
        // Low-Speed EV Bike: DL & RC are optional; requires Aadhaar + PAN + (Chassis OR Purchase Bill) + Captain-with-EV photo + Selfie
        val evValidWithChassis = validateCaptainKycSubmission(
            vehicleType = VehicleType.BIKE.name,
            vehicleSubType = VEHICLE_SUBTYPE_LOW_SPEED_EV,
            vehicleNumber = "",
            aadhaarNumber = "123456789012",
            panNumber = "ABCDE1234F",
            dlNumber = "",
            chassisNumber = "EVCHASSIS90210",
            aadhaarFront = "af",
            aadhaarBack = "ab",
            panPhoto = "pan",
            dlFront = "",
            dlBack = "",
            rcPhoto = "",
            evPurchaseBill = "",
            captainWithEvPhoto = "cap_ev",
            selfie = "selfie"
        )
        assertEquals(null, evValidWithChassis)

        // Low-Speed EV missing PAN -> rejected
        val evMissingPan = validateCaptainKycSubmission(
            vehicleType = VehicleType.BIKE.name,
            vehicleSubType = VEHICLE_SUBTYPE_LOW_SPEED_EV,
            vehicleNumber = "",
            aadhaarNumber = "123456789012",
            panNumber = "",
            dlNumber = "",
            chassisNumber = "EVCHASSIS90210",
            aadhaarFront = "af",
            aadhaarBack = "ab",
            panPhoto = "",
            dlFront = "",
            dlBack = "",
            rcPhoto = "",
            evPurchaseBill = "bill",
            captainWithEvPhoto = "cap_ev",
            selfie = "selfie"
        )
        assertTrue(evMissingPan?.contains("PAN") == true)

        // Low-Speed EV missing both chassis & bill -> rejected
        val evMissingProof = validateCaptainKycSubmission(
            vehicleType = VehicleType.BIKE.name,
            vehicleSubType = VEHICLE_SUBTYPE_LOW_SPEED_EV,
            vehicleNumber = "",
            aadhaarNumber = "123456789012",
            panNumber = "ABCDE1234F",
            dlNumber = "",
            chassisNumber = "",
            aadhaarFront = "af",
            aadhaarBack = "ab",
            panPhoto = "pan",
            dlFront = "",
            dlBack = "",
            rcPhoto = "",
            evPurchaseBill = "",
            captainWithEvPhoto = "cap_ev",
            selfie = "selfie"
        )
        assertTrue(evMissingProof?.contains("Purchase Bill") == true || evMissingProof?.contains("Chassis") == true)

        // Car / Taxi requires PAN + DL + RC + Vehicle Number + Selfie
        val carMissingPan = validateCaptainKycSubmission(
            vehicleType = VehicleType.MINI_CAB.name,
            vehicleSubType = VEHICLE_SUBTYPE_STANDARD,
            vehicleNumber = "UP20AB1234",
            aadhaarNumber = "123456789012",
            panNumber = "",
            dlNumber = "UP2020220001",
            chassisNumber = "",
            aadhaarFront = "af",
            aadhaarBack = "ab",
            panPhoto = "",
            dlFront = "df",
            dlBack = "db",
            rcPhoto = "rc",
            evPurchaseBill = "",
            captainWithEvPhoto = "",
            selfie = "selfie"
        )
        assertTrue(carMissingPan?.contains("PAN") == true)

        val carComplete = validateCaptainKycSubmission(
            vehicleType = VehicleType.MINI_CAB.name,
            vehicleSubType = VEHICLE_SUBTYPE_STANDARD,
            vehicleNumber = "UP20AB1234",
            aadhaarNumber = "123456789012",
            panNumber = "ABCDE1234F",
            dlNumber = "UP2020220001",
            chassisNumber = "",
            aadhaarFront = "af",
            aadhaarBack = "ab",
            panPhoto = "pan",
            dlFront = "df",
            dlBack = "db",
            rcPhoto = "rc",
            evPurchaseBill = "",
            captainWithEvPhoto = "",
            selfie = "selfie"
        )
        assertEquals(null, carComplete)

        // Missing Captain Full Name when supplied -> rejected
        val missingNameError = validateCaptainKycSubmission(
            vehicleType = VehicleType.BIKE.name,
            vehicleSubType = VEHICLE_SUBTYPE_LOW_SPEED_EV,
            vehicleNumber = "",
            aadhaarNumber = "123456789012",
            panNumber = "ABCDE1234F",
            dlNumber = "",
            chassisNumber = "EVCHASSIS90210",
            aadhaarFront = "af",
            aadhaarBack = "ab",
            panPhoto = "pan",
            dlFront = "",
            dlBack = "",
            rcPhoto = "",
            evPurchaseBill = "",
            captainWithEvPhoto = "cap_ev",
            selfie = "selfie",
            captainName = " "
        )
        assertTrue(missingNameError?.contains("name", ignoreCase = true) == true)

        // Low-Speed EV Captain has vehicleType = "BIKE" so it matches Bike Taxi rides automatically
        val evCaptain = SawariCaptain(
            userId = "ev_cap_1",
            vehicleType = VehicleType.BIKE.name,
            vehicleSubType = VEHICLE_SUBTYPE_LOW_SPEED_EV
        )
        assertTrue(evCaptain.isLowSpeedEv)
        assertEquals(BookingCategory.BIKE_TAXI.captainVehicleType.name, evCaptain.vehicleType)
    }

    @Test
    fun captainFaceVerifier_evaluatesMatchThresholdsAndLivenessAccurately() {
        val vecA = floatArrayOf(0.5f, 0.5f, 0.5f, 0.5f)
        val vecSame = floatArrayOf(0.5f, 0.5f, 0.5f, 0.5f)
        val vecOpposite = floatArrayOf(-0.5f, -0.5f, -0.5f, -0.5f)

        assertEquals(1.0, CaptainFaceVerifier.computeCosineSimilarity(vecA, vecSame), 0.001)
        assertEquals(0.0, CaptainFaceVerifier.computeCosineSimilarity(vecA, vecOpposite), 0.001)

        // Zero-mean cosine similarity must reject orthogonal / opposing patterns cleanly at 0.0
        val patA = floatArrayOf(1f, -1f, 1f, -1f)
        val patSame = floatArrayOf(2f, -2f, 2f, -2f)
        val patOrth = floatArrayOf(1f, 1f, -1f, -1f)
        assertEquals(1.0, CaptainFaceVerifier.computeZeroMeanCosineSimilarity(patA, patSame), 0.001)
        assertEquals(0.0, CaptainFaceVerifier.computeZeroMeanCosineSimilarity(patA, patOrth), 0.001)

        val geoSame = CaptainFaceVerifier.computeLandmarkGeometrySimilarity(
            floatArrayOf(0.45f, 0.50f, 0.52f, 0.72f, 0.48f, 0.42f),
            floatArrayOf(0.46f, 0.50f, 0.51f, 0.73f, 0.48f, 0.43f)
        )
        assertTrue((geoSame ?: 0.0) > 0.9)

        val (matchedOk, matchedScore) = CaptainFaceVerifier.evaluateFaceMatchDecision(
            cropSimilarity = 0.86,
            landmarkSimilarity = 0.88,
            livenessPassed = true
        )
        assertTrue(matchedOk)
        assertTrue(matchedScore >= 0.75)

        // Different face in borderline 0.60-0.70 range must be strictly rejected
        val (borderlineOk, _) = CaptainFaceVerifier.evaluateFaceMatchDecision(
            cropSimilarity = 0.66,
            landmarkSimilarity = 0.68,
            livenessPassed = true
        )
        assertFalse(borderlineOk)

        // High crop score with weak landmark match (or vice-versa) must fail both-gate requirement
        val (splitFailOk, _) = CaptainFaceVerifier.evaluateFaceMatchDecision(
            cropSimilarity = 0.90,
            landmarkSimilarity = 0.55,
            livenessPassed = true
        )
        assertFalse(splitFailOk)

        // Missing landmarks must fail strictly
        val (nullLandmarkOk, nullLandmarkScore) = CaptainFaceVerifier.evaluateFaceMatchDecision(
            cropSimilarity = 0.92,
            landmarkSimilarity = null,
            livenessPassed = true
        )
        assertFalse(nullLandmarkOk)
        assertEquals(0.0, nullLandmarkScore, 0.0001)

        val (diffOk, diffScore) = CaptainFaceVerifier.evaluateFaceMatchDecision(
            cropSimilarity = 0.35,
            landmarkSimilarity = 0.40,
            livenessPassed = true
        )
        assertFalse(diffOk)
        assertTrue(diffScore < 0.5)

        val (liveFailOk, liveFailScore) = CaptainFaceVerifier.evaluateFaceMatchDecision(
            cropSimilarity = 0.95,
            landmarkSimilarity = 0.95,
            livenessPassed = false
        )
        assertFalse(liveFailOk)
        assertEquals(0.0, liveFailScore, 0.0001)
        assertEquals(
            "Face verification failed. Only the registered Captain can go On-Duty.",
            CaptainFaceVerifier.FAILURE_USER_MESSAGE
        )
    }

    @Test
    fun persistentSessionResolver_restoresUserCaptainAndDirectLoginSessionsAcrossRestarts() {
        // Real Firebase Phone Auth User session -> restores User directly
        assertEquals(
            PersistentSessionTarget.User("9876543210"),
            resolvePersistentSessionTarget(
                firebaseUserPhone = "+919876543210",
                lastActiveRole = "USER",
                savedUserUid = "9876543210",
                savedCaptainUid = null,
                isDirectLoginSession = false
            )
        )

        // Real Firebase Phone Auth Captain session -> restores Captain directly
        assertEquals(
            PersistentSessionTarget.Captain("9988776655"),
            resolvePersistentSessionTarget(
                firebaseUserPhone = "+919988776655",
                lastActiveRole = "CAPTAIN",
                savedUserUid = "9876543210",
                savedCaptainUid = "9988776655",
                isDirectLoginSession = false
            )
        )

        // Direct Phone Login Captain session -> restores Captain when isDirectLoginSession = true
        assertEquals(
            PersistentSessionTarget.Captain("9123456789"),
            resolvePersistentSessionTarget(
                firebaseUserPhone = null,
                lastActiveRole = "CAPTAIN",
                savedUserUid = null,
                savedCaptainUid = "9123456789",
                isDirectLoginSession = true
            )
        )

        // Logged out (no Firebase user & no active direct login session) -> None (stays on Landing)
        assertEquals(
            PersistentSessionTarget.None,
            resolvePersistentSessionTarget(
                firebaseUserPhone = null,
                lastActiveRole = "USER",
                savedUserUid = "9876543210",
                savedCaptainUid = null,
                isDirectLoginSession = false
            )
        )
    }

    @Test
    fun captainChallenges_unseenBadgeCountAndProgressTrackingWorkAccurately() {
        val now = 1_700_000_000_000L
        val challenges = listOf(
            RideChallenge(id = "ch_new_1", title = "Weekend Sprint", isActive = true, createdAt = now + 10_000L),
            RideChallenge(id = "ch_new_2", title = "Morning Rush", isActive = true, createdAt = now + 20_000L),
            RideChallenge(id = "ch_old", title = "Old Challenge", isActive = true, createdAt = now - 50_000L),
            RideChallenge(id = "ch_inactive", title = "Paused", isActive = false, createdAt = now + 30_000L)
        )

        // Before joining any: 2 new active challenges after lastSeenTimestamp = now
        assertEquals(
            2,
            countUnseenActiveChallenges(
                allChallenges = challenges,
                joinedChallengeIds = emptySet(),
                lastSeenTimestamp = now
            )
        )

        // After joining ch_new_1 -> only 1 unseen left
        assertEquals(
            1,
            countUnseenActiveChallenges(
                allChallenges = challenges,
                joinedChallengeIds = setOf("ch_new_1"),
                lastSeenTimestamp = now
            )
        )

        // After opening notification bell (lastSeenTimestamp updated past newest) -> 0 unseen
        assertEquals(
            0,
            countUnseenActiveChallenges(
                allChallenges = challenges,
                joinedChallengeIds = setOf("ch_new_1"),
                lastSeenTimestamp = now + 25_000L
            )
        )

        // CaptainChallengeProgress live progress, expiry & completion checks
        val inProgress = CaptainChallengeProgress(
            challengeId = "ch_new_1",
            title = "Weekend Sprint",
            targetRides = 10L,
            completedRides = 4L,
            joinedAt = now,
            expiresAt = now + 3_600_000L,
            status = "active"
        )
        assertEquals(0.4f, inProgress.progressFraction(), 0.001f)
        assertFalse(inProgress.isCompleted)
        assertFalse(inProgress.isExpired(now + 1_000L))
        assertEquals(3_599_000L, inProgress.remainingMs(now + 1_000L))
        assertTrue(inProgress.isExpired(now + 4_000_000L))
        assertEquals(0L, inProgress.remainingMs(now + 4_000_000L))

        val completed = inProgress.copy(completedRides = 10L, rewardedAt = now + 1_800_000L, status = "completed")
        assertEquals(1.0f, completed.progressFraction(), 0.001f)
        assertTrue(completed.isCompleted)
        assertFalse(completed.isExpired(now + 10_000_000L))
    }

    @Test
    fun transparentPlatformFeeSettlement_handlesCashOnlineAndHybridRidesAccurately() {
        // 1. Cash Ride: Base Fare ₹50 + ₹2 Platform Fee = ₹52 Total Collected by Captain
        // -> Captain keeps ₹50 earning; ₹2 adjusted (debited) from Captain wallet
        val cashSettlement = calculateRideSettlement(
            baseFareInr = 50L,
            platformFeeInr = 2L,
            discountInr = 0L,
            walletPaidInr = 0L,
            cashToCollectInr = 52L
        )
        assertEquals(50L, cashSettlement.captainBaseEarningInr)
        assertEquals(2L, cashSettlement.platformFeeInr)
        assertEquals(52L, cashSettlement.cashCollectedByCaptainInr)
        assertTrue(cashSettlement.isPureCashRide)
        assertEquals(0L, cashSettlement.walletEarningCreditInr)
        assertEquals(2L, cashSettlement.platformFeeDebitInr)
        assertEquals(-2L, cashSettlement.captainNetWalletDeltaInr)

        // 2. Pure User Wallet / Online Ride: Base Fare ₹50 + ₹2 Platform Fee = ₹52 paid from User Wallet
        // -> Captain collects ₹0 cash, receives full ₹50 credit directly to Captain wallet (₹0 debit), ₹2 platform revenue
        val onlineSettlement = calculateRideSettlement(
            baseFareInr = 50L,
            platformFeeInr = 2L,
            discountInr = 0L,
            walletPaidInr = 52L,
            cashToCollectInr = 0L
        )
        assertEquals(50L, onlineSettlement.captainBaseEarningInr)
        assertEquals(2L, onlineSettlement.platformFeeInr)
        assertEquals(0L, onlineSettlement.cashCollectedByCaptainInr)
        assertTrue(onlineSettlement.isPureWalletRide)
        assertEquals(50L, onlineSettlement.walletEarningCreditInr)
        assertEquals(0L, onlineSettlement.platformFeeDebitInr)
        assertEquals(50L, onlineSettlement.captainNetWalletDeltaInr)

        // 3. Hybrid Ride (₹20 Promo + ₹10 User Wallet + ₹22 Cash): Base ₹50 + ₹2 Fee = ₹52
        // -> Captain gets ₹20 promo + ₹10 wallet credited, and ₹2 platform fee adjusted since Captain collects cash
        val hybridSettlement = calculateRideSettlement(
            baseFareInr = 50L,
            platformFeeInr = 2L,
            discountInr = 20L,
            walletPaidInr = 10L,
            cashToCollectInr = 22L
        )
        assertEquals(50L, hybridSettlement.captainBaseEarningInr)
        assertEquals(22L, hybridSettlement.cashCollectedByCaptainInr)
        assertEquals(10L, hybridSettlement.walletEarningCreditInr)
        assertEquals(20L, hybridSettlement.promoCreditInr)
        assertEquals(2L, hybridSettlement.platformFeeDebitInr)
        assertEquals(28L, hybridSettlement.captainNetWalletDeltaInr)
    }

    @Test
    fun strictNegativeWalletGate_andAutoOffDutyThreshold_enforceLimitsCleanly() {
        val now = 1_700_000_000_000L
        val activePassCaptain = SawariCaptain(
            userId = "cap_fee_gate",
            kycStatus = "approved",
            dutyPassExpiresAt = now + 86_400_000L,
            promoWalletBalance = -2L
        )
        // -₹2 highlights negative in UI, stays allowed within default -₹50 limit, and is blocked only when below limit (e.g. limit 0 or -₹52 < -₹50)
        assertTrue(activePassCaptain.hasNegativeWalletBalance)
        assertTrue(activePassCaptain.canGoOnline(now, globalFreePassActive = false, maxNegativeLimitInr = -50L))
        assertTrue(activePassCaptain.canGoOnline(now, globalFreePassActive = true, maxNegativeLimitInr = -50L))
        assertFalse(activePassCaptain.canGoOnline(now, globalFreePassActive = false, maxNegativeLimitInr = 0L))
        assertFalse(activePassCaptain.copy(promoWalletBalance = -52L).canGoOnline(now, globalFreePassActive = false, maxNegativeLimitInr = -50L))
        assertEquals("-₹2", formatSignedInr(-2L))
        assertEquals("₹0", formatSignedInr(0L))
        assertEquals("₹250", formatSignedInr(250L))

        // Clearing balance to ₹0 or positive unlocks On-Duty even when limit is 0
        val clearedZero = activePassCaptain.copy(promoWalletBalance = 0L)
        assertFalse(clearedZero.hasNegativeWalletBalance)
        assertTrue(clearedZero.canGoOnline(now, globalFreePassActive = false, maxNegativeLimitInr = 0L))

        // Auto Off-Duty threshold: default -₹50 (at -₹50 stays On-Duty; below -₹50 e.g. -₹52 triggers Auto Off-Duty)
        val defaults = OperationsSettings()
        assertEquals(2L, defaults.effectivePlatformFeeInr)
        assertEquals(-50L, defaults.effectiveMaxNegativeLimitInr)
        assertFalse(shouldAutoOffDutyAfterSettlement(newCaptainWalletBalanceInr = -48L, maxNegativeLimitInr = -50L))
        assertFalse(shouldAutoOffDutyAfterSettlement(newCaptainWalletBalanceInr = -50L, maxNegativeLimitInr = -50L))
        assertTrue(shouldAutoOffDutyAfterSettlement(newCaptainWalletBalanceInr = -52L, maxNegativeLimitInr = -50L))

        // Admin enters positive 50 by mistake -> normalized safely to -50
        val normalizedOps = OperationsSettings(captainWalletMaxNegativeLimitInr = 50L)
        assertEquals(-50L, normalizedOps.effectiveMaxNegativeLimitInr)
        assertTrue(shouldAutoOffDutyAfterSettlement(newCaptainWalletBalanceInr = -51L, maxNegativeLimitInr = normalizedOps.effectiveMaxNegativeLimitInr))
    }

    @Test
    fun localBannerAds_defaultHiddenSmartScreenFilteringAndSafeUriValidation() {
        val defaultAd = BannerAd(id = "ad_default", title = "Local Sweets", imageUrl = "https://example.com/ad.jpg")
        // Default MUST be hidden (isActive = false)
        assertFalse(defaultAd.isActive)

        val userAd = BannerAd(
            id = "ad_user",
            title = "Bijnor Bakery",
            imageUrl = "https://example.com/bakery.jpg",
            targetScreen = BANNER_TARGET_USER,
            isActive = true
        )
        val captainAd = BannerAd(
            id = "ad_captain",
            title = "EV Servicing",
            imageBase64 = "data:image/jpeg;base64,abc",
            targetScreen = BANNER_TARGET_CAPTAIN,
            isActive = true
        )
        val bothAd = BannerAd(
            id = "ad_both",
            title = "Sawari Festival",
            imageUrl = "https://example.com/fest.jpg",
            targetScreen = BANNER_TARGET_BOTH,
            isActive = true
        )
        val brokenNoImageAd = BannerAd(
            id = "ad_no_img",
            title = "Empty Image",
            targetScreen = BANNER_TARGET_BOTH,
            isActive = true
        )

        val allAds = listOf(defaultAd, userAd, captainAd, bothAd, brokenNoImageAd)
        val userVisible = filterActiveBannerAdsForScreen(allAds, BANNER_TARGET_USER)
        assertEquals(listOf("ad_user", "ad_both"), userVisible.map { it.id })

        val captainVisible = filterActiveBannerAdsForScreen(allAds, BANNER_TARGET_CAPTAIN)
        assertEquals(listOf("ad_captain", "ad_both"), captainVisible.map { it.id })

        // When all ads are OFF -> empty list (0dp hidden slot)
        assertTrue(filterActiveBannerAdsForScreen(listOf(defaultAd), BANNER_TARGET_USER).isEmpty())

        // Safe URI validation (allows https, tel, wa.me, phone numbers; rejects javascript:/file:/content:)
        assertEquals("https://wa.me/919876543210", resolveSafeBannerActionUri("https://wa.me/919876543210"))
        assertEquals("tel:+919876543210", resolveSafeBannerActionUri("+919876543210"))
        assertEquals("https://sawari-bijnor.in", resolveSafeBannerActionUri("sawari-bijnor.in"))
        assertEquals(null, resolveSafeBannerActionUri("javascript:alert(1)"))
        assertEquals(null, resolveSafeBannerActionUri("file:///etc/passwd"))
        assertEquals(null, resolveSafeBannerActionUri("content://secret/data"))
        assertEquals(null, resolveSafeBannerActionUri("   "))
    }

    @Test
    fun strictOnDutyChallengeAcceptance_blocksOfflineCaptains() {
        assertFalse(canCaptainAcceptChallenge(captainOnlineActive = false))
        assertTrue(canCaptainAcceptChallenge(captainOnlineActive = true))
    }

    @Test
    fun transparentDetailedSlabFare_calculatesBaseDistanceWaitingPlatformFeeAndDiscount() {
        val defaultFare = FareSettings()

        // Slab 1 (Base only): Bike Taxi 2.5 km (<= 3 km) -> Base ₹20, Distance ₹0, +₹2 Platform Fee = ₹22
        val baseOnly = BijnorGeoFence.calculateDetailedSlabFare(
            category = BookingCategory.BIKE_TAXI,
            distanceKm = 2.5,
            seatsCount = 1,
            fareSettings = defaultFare,
            waitingChargeInr = 0L,
            platformFeeInr = 2L,
            discountInr = 0L
        )
        assertEquals(20L, baseOnly.baseFareInr)
        assertEquals(0L, baseOnly.distanceChargeInr)
        assertEquals(20L, baseOnly.rideSubtotalInr)
        assertEquals(2L, baseOnly.platformFeeInr)
        assertEquals(22L, baseOnly.totalPayableInr)

        // Slab 2 (Mid-range): Auto Full 10 km -> Base ₹40 (3 km) + 7 km * ₹7 = ₹49 -> Subtotal ₹89
        // + ₹5 waiting + ₹2 platform fee - ₹10 promo = ₹86
        val midRange = BijnorGeoFence.calculateDetailedSlabFare(
            category = BookingCategory.AUTO_FULL,
            distanceKm = 10.0,
            seatsCount = 1,
            fareSettings = defaultFare,
            waitingChargeInr = 5L,
            platformFeeInr = 2L,
            discountInr = 10L
        )
        assertEquals(40L, midRange.baseFareInr)
        assertEquals(49L, midRange.slab2ChargeInr)
        assertEquals(0L, midRange.slab3ChargeInr)
        assertEquals(49L, midRange.distanceChargeInr)
        assertEquals(89L, midRange.rideSubtotalInr)
        assertEquals(5L, midRange.waitingChargeInr)
        assertEquals(10L, midRange.discountInr)
        assertEquals(86L, midRange.totalPayableInr)

        // Slab 3 (Long-range) + Sharing seats: E-Rickshaw Sharing 20 km, 2 seats
        // Single: Base ₹15 (4 km) + 11 km * ₹1.5 (₹16.5) + 5 km * ₹2.5 (₹12.5) = ₹44 -> 2 seats = ₹88
        val longSharing = BijnorGeoFence.calculateDetailedSlabFare(
            category = BookingCategory.E_RICKSHAW_SHARING,
            distanceKm = 20.0,
            seatsCount = 2,
            fareSettings = defaultFare,
            waitingChargeInr = 0L,
            platformFeeInr = 2L,
            discountInr = 0L
        )
        assertEquals(2, longSharing.seatsCount)
        assertEquals(30L, longSharing.baseFareInr)
        assertEquals(33L, longSharing.slab2ChargeInr)
        assertEquals(25L, longSharing.slab3ChargeInr)
        assertEquals(58L, longSharing.distanceChargeInr)
        assertEquals(88L, longSharing.rideSubtotalInr)
        assertEquals(90L, longSharing.totalPayableInr)
    }

    @Test
    fun autoDispatchRadius_filtersOutOfRangeAndRanksNearestFirst() {
        val opsDefault = OperationsSettings()
        assertEquals(5.0, opsDefault.effectiveDispatchRadiusKm, 0.001)
        assertEquals(1.0, OperationsSettings(autoDispatchRadiusKm = 0.2).effectiveDispatchRadiusKm, 0.001)
        assertEquals(30.0, OperationsSettings(autoDispatchRadiusKm = 99.0).effectiveDispatchRadiusKm, 0.001)

        val captain = SawariCaptain(
            userId = "cap_1",
            vehicleType = VehicleType.AUTO.name,
            lat = 29.3724,
            lng = 78.3700
        )

        val reqNear = DispatchRequest(
            id = "req_near",
            vehicleType = VehicleType.AUTO.name,
            pickupLat = 29.3750,
            pickupLng = 78.3720 // ~0.35 km away
        )
        val reqMedium = DispatchRequest(
            id = "req_med",
            vehicleType = VehicleType.AUTO.name,
            pickupLat = 29.3950,
            pickupLng = 78.3850 // ~2.9 km away
        )
        val reqFar = DispatchRequest(
            id = "req_far",
            vehicleType = VehicleType.AUTO.name,
            pickupLat = 29.4600,
            pickupLng = 78.4200 // ~10.8 km away (outside 5 km)
        )
        val reqWrongVehicle = DispatchRequest(
            id = "req_bike",
            vehicleType = VehicleType.BIKE.name,
            pickupLat = 29.3730,
            pickupLng = 78.3705
        )
        val reqClaimed = DispatchRequest(
            id = "req_claimed",
            vehicleType = VehicleType.AUTO.name,
            pickupLat = 29.3728,
            pickupLng = 78.3702,
            claimedBy = "cap_other"
        )
        val reqRejected = DispatchRequest(
            id = "req_rejected",
            vehicleType = VehicleType.AUTO.name,
            pickupLat = 29.3729,
            pickupLng = 78.3703,
            rejectedBy = listOf("cap_1")
        )

        val ranked = filterAndRankDispatchesForCaptain(
            requests = listOf(reqMedium, reqFar, reqWrongVehicle, reqClaimed, reqRejected, reqNear),
            captain = captain,
            configuredRadiusKm = 5.0
        )
        assertEquals(listOf("req_near", "req_med"), ranked.map { it.first.id })
        assertTrue(ranked[0].second < ranked[1].second)
        assertTrue(isCaptainWithinDispatchRadius(captain.lat, captain.lng, reqNear.pickupLat, reqNear.pickupLng, 5.0))
        assertFalse(isCaptainWithinDispatchRadius(captain.lat, captain.lng, reqFar.pickupLat, reqFar.pickupLng, 5.0))

        // Expanding radius to 15 km includes reqFar cleanly
        val expanded = filterAndRankDispatchesForCaptain(
            requests = listOf(reqMedium, reqFar, reqNear),
            captain = captain,
            configuredRadiusKm = 15.0
        )
        assertEquals(listOf("req_near", "req_med", "req_far"), expanded.map { it.first.id })
    }

    @Test
    fun captainAnalyticsAndThreeDayHistory_computePeriodsTipsAndStrictWindow() {
        val now = 1_750_000_000_000L
        val rideToday = SawariRide(
            id = "r_today",
            status = RideStatus.COMPLETED.wireValue,
            fareInr = 100L,
            captainEarningInr = 100L,
            tipInr = 20L,
            distanceKm = 5.0,
            updatedAt = now - (2L * 3_600_000L) // 2 hours ago
        )
        val rideTwoDaysAgo = SawariRide(
            id = "r_2d",
            status = RideStatus.COMPLETED.wireValue,
            fareInr = 80L,
            captainEarningInr = 80L,
            tipInr = 10L,
            distanceKm = 4.0,
            updatedAt = now - (2L * MILLIS_PER_DAY)
        )
        val rideFiveDaysAgo = SawariRide(
            id = "r_5d",
            status = RideStatus.COMPLETED.wireValue,
            fareInr = 150L,
            captainEarningInr = 150L,
            tipInr = 0L,
            distanceKm = 8.0,
            updatedAt = now - (5L * MILLIS_PER_DAY)
        )
        val rideTwentyDaysAgo = SawariRide(
            id = "r_20d",
            status = RideStatus.COMPLETED.wireValue,
            fareInr = 200L,
            captainEarningInr = 200L,
            tipInr = 50L,
            distanceKm = 12.0,
            updatedAt = now - (20L * MILLIS_PER_DAY)
        )
        val rideFortyDaysAgo = SawariRide(
            id = "r_40d",
            status = RideStatus.COMPLETED.wireValue,
            fareInr = 300L,
            captainEarningInr = 300L,
            tipInr = 0L,
            distanceKm = 18.0,
            updatedAt = now - (40L * MILLIS_PER_DAY)
        )
        val rideCancelledToday = SawariRide(
            id = "r_cancel",
            status = RideStatus.CANCELLED.wireValue,
            fareInr = 90L,
            updatedAt = now - 60_000L
        )

        val allRides = listOf(rideToday, rideTwoDaysAgo, rideFiveDaysAgo, rideTwentyDaysAgo, rideFortyDaysAgo, rideCancelledToday)
        val metrics = computeCaptainPerformanceMetrics(allRides, nowMillis = now)

        val daily = metrics.getValue(AnalyticsPeriod.DAILY)
        assertEquals(1, daily.completedRides)
        assertEquals(120L, daily.totalEarningsInr) // 100 + 20 tip
        assertEquals(20L, daily.tipsInr)

        val weekly = metrics.getValue(AnalyticsPeriod.WEEKLY)
        assertEquals(3, weekly.completedRides) // today + 2d + 5d
        assertEquals(360L, weekly.totalEarningsInr) // 120 + 90 + 150

        val monthly = metrics.getValue(AnalyticsPeriod.MONTHLY)
        assertEquals(4, monthly.completedRides) // + 20d
        assertEquals(610L, monthly.totalEarningsInr) // 360 + 250

        val allTime = metrics.getValue(AnalyticsPeriod.ALL_TIME)
        assertEquals(5, allTime.completedRides) // + 40d (excludes cancelled)
        assertEquals(910L, allTime.totalEarningsInr)
        assertEquals(80L, allTime.tipsInr)

        // Strict last-3-days ride history excludes 5d, 20d, and 40d rides
        val lastThreeDays = filterCaptainRidesLastThreeDays(allRides, nowMillis = now)
        assertEquals(listOf("r_cancel", "r_today", "r_2d"), lastThreeDays.map { it.id })
    }

    @Test
    fun passengerTipClamping_andFavoriteLocationTagNormalization() {
        assertEquals(0L, clampPassengerTipInr(-25L))
        assertEquals(0L, clampPassengerTipInr(0L))
        assertEquals(50L, clampPassengerTipInr(50L))
        assertEquals(500L, clampPassengerTipInr(9999L))

        assertEquals(FAV_TAG_HOME, FavoriteLocation(tag = "home").normalizedTag)
        assertEquals(FAV_TAG_WORK, FavoriteLocation(tag = " Work ").normalizedTag)
        assertEquals(FAV_TAG_OTHER, FavoriteLocation(tag = "gym").normalizedTag)
    }

    @Test
    fun bilingualLocalization_englishAndHindiStringsCompleteAndDistinct() {
        assertEquals(SawariLanguage.HINDI, SawariLanguage.ENGLISH.toggled())
        assertEquals(SawariLanguage.ENGLISH, SawariLanguage.HINDI.toggled())
        assertEquals(SawariLanguage.HINDI, SawariLanguage.fromCode("hi"))
        assertEquals(SawariLanguage.ENGLISH, SawariLanguage.fromCode("unknown"))

        val en = stringsFor(SawariLanguage.ENGLISH)
        val hi = stringsFor(SawariLanguage.HINDI)

        val pairs = listOf(
            // Landing & Admin header/modal
            en.appTagline to hi.appTagline,
            en.admin to hi.admin,
            en.heroSubtitle to hi.heroSubtitle,
            en.chooseYourMode to hi.chooseYourMode,
            en.passengerUserTitle to hi.passengerUserTitle,
            en.captainPartnerTitle to hi.captainPartnerTitle,
            en.adminLoginTitle to hi.adminLoginTitle,
            en.adminOwnerPortalTitle to hi.adminOwnerPortalTitle,
            en.adminStaffPortalTitle to hi.adminStaffPortalTitle,
            // Authentication (User & Captain)
            en.userLoginTitle to hi.userLoginTitle,
            en.userSignUpTitle to hi.userSignUpTitle,
            en.captainLoginTitle to hi.captainLoginTitle,
            en.captainSignUpTitle to hi.captainSignUpTitle,
            en.fullNameLabel to hi.fullNameLabel,
            en.mobileNumberLabel to hi.mobileNumberLabel,
            en.sendLoginOtp to hi.sendLoginOtp,
            en.sendSignupOtp to hi.sendSignupOtp,
            en.verifyAndContinue to hi.verifyAndContinue,
            en.privacyPolicy to hi.privacyPolicy,
            // Captain KYC & Status
            en.captainKycTitle to hi.captainKycTitle,
            en.submitKycButton to hi.submitKycButton,
            en.applicationStatusTitle to hi.applicationStatusTitle,
            en.kycPendingTitle to hi.kycPendingTitle,
            en.kycApprovedTitle to hi.kycApprovedTitle,
            en.kycRejectedTitle to hi.kycRejectedTitle,
            // Passenger Home, Booking, Active Ride & Rating
            en.whereToGo to hi.whereToGo,
            en.pickupPoint to hi.pickupPoint,
            en.dropDestination to hi.dropDestination,
            en.bookRideCta to hi.bookRideCta,
            en.transparentFareTitle to hi.transparentFareTitle,
            en.addTipTitle to hi.addTipTitle,
            en.favoritesTitle to hi.favoritesTitle,
            en.captainArriving to hi.captainArriving,
            en.rideInProgress to hi.rideInProgress,
            en.paymentSummaryTitle to hi.paymentSummaryTitle,
            en.rateYourCaptainTitle to hi.rateYourCaptainTitle,
            en.sosTitle to hi.sosTitle,
            // Captain Dashboard, Active Ride, Challenges, Analytics & Selfie
            en.captainOnDuty to hi.captainOnDuty,
            en.captainOffline to hi.captainOffline,
            en.incomingRideTitle to hi.incomingRideTitle,
            en.acceptRide to hi.acceptRide,
            en.rejectRide to hi.rejectRide,
            en.arrivedAtPickupCta to hi.arrivedAtPickupCta,
            en.completeRideCta to hi.completeRideCta,
            en.collectAmountCta to hi.collectAmountCta,
            en.negativeWalletTitle to hi.negativeWalletTitle,
            en.allChallengesTab to hi.allChallengesTab,
            en.myChallengesTab to hi.myChallengesTab,
            en.analyticsTitle to hi.analyticsTitle,
            en.selfieVerificationTitle to hi.selfieVerificationTitle,
            // Referral Program (Passenger & Captain)
            en.referAndEarnTitle to hi.referAndEarnTitle,
            en.passengerReferralHeroHeadline to hi.passengerReferralHeroHeadline,
            en.captainReferralHeroHeadline to hi.captainReferralHeroHeadline,
            en.copyCodeAction to hi.copyCodeAction,
            en.shareInviteAction to hi.shareInviteAction,
            en.howItWorksTitle to hi.howItWorksTitle,
            en.yourReferralsTitle to hi.yourReferralsTitle,
            en.referralStatusRewarded to hi.referralStatusRewarded,
            en.referralStatusPending to hi.referralStatusPending
        )
        pairs.forEach { (english, hindi) ->
            assertTrue("English string must not be blank", english.isNotBlank())
            assertTrue("Hindi string must not be blank", hindi.isNotBlank())
            assertNotEquals("Hindi translation must differ from English: $english", english, hindi)
        }

        // VehicleType & BookingCategory localized names/taglines
        VehicleType.entries.forEach { type ->
            val enName = type.localizedName(SawariLanguage.ENGLISH)
            val hiName = type.localizedName(SawariLanguage.HINDI)
            assertTrue(enName.isNotBlank() && hiName.isNotBlank())
            assertNotEquals(enName, hiName)
        }
        BookingCategory.entries.forEach { category ->
            val enName = category.localizedName(SawariLanguage.ENGLISH)
            val hiName = category.localizedName(SawariLanguage.HINDI)
            val enTagline = category.localizedTagline(SawariLanguage.ENGLISH)
            val hiTagline = category.localizedTagline(SawariLanguage.HINDI)
            assertTrue(enName.isNotBlank() && hiName.isNotBlank())
            assertTrue(enTagline.isNotBlank() && hiTagline.isNotBlank())
            assertNotEquals(enName, hiName)
            assertNotEquals(enTagline, hiTagline)
        }
    }

    @Test
    fun referralProgram_normalizationValidationSummaryAndShareText() {
        // Code normalization & privacy masking
        assertEquals("9876543210", normalizeReferralCode("+91 98765-43210"))
        assertEquals("9876543210", normalizeReferralCode("SAW-9876543210"))
        assertEquals("9876543210", formatDisplayReferralCode("+919876543210"))
        assertEquals("+91 98*** **210", maskReferralPhone("9876543210"))

        // Post-signup referral validation rules
        assertEquals(
            null,
            validateApplyReferralCode(
                currentUid = "9876543210",
                currentReferredBy = "",
                hasCompletedFirstRide = false,
                inputCode = "9123456789"
            )
        )
        assertTrue(
            validateApplyReferralCode(
                currentUid = "9876543210",
                currentReferredBy = "",
                hasCompletedFirstRide = false,
                inputCode = "9876543210"
            )?.contains("own referral code") == true
        )
        assertTrue(
            validateApplyReferralCode(
                currentUid = "9876543210",
                currentReferredBy = "9111111111",
                hasCompletedFirstRide = false,
                inputCode = "9123456789"
            )?.contains("already linked") == true
        )
        assertTrue(
            validateApplyReferralCode(
                currentUid = "9876543210",
                currentReferredBy = "",
                hasCompletedFirstRide = true,
                inputCode = "9123456789"
            )?.contains("1st completed ride") == true
        )

        // Passenger & Captain referral summary aggregation
        val passengerRecords = listOf(
            ReferralRecord(id = "u1", role = REFERRAL_ROLE_USER, status = REFERRAL_STATUS_REWARDED, rewardAmountInr = 25L),
            ReferralRecord(id = "u2", role = REFERRAL_ROLE_USER, status = REFERRAL_STATUS_REWARDED, rewardAmountInr = 25L),
            ReferralRecord(id = "u3", role = REFERRAL_ROLE_USER, status = REFERRAL_STATUS_PENDING, rewardAmountInr = 0L)
        )
        val userSummary = computeReferralSummary(passengerRecords)
        assertEquals(3, userSummary.totalInvited)
        assertEquals(1, userSummary.pendingCount)
        assertEquals(2, userSummary.rewardedCount)
        assertEquals(50L, userSummary.totalEarnedInr)

        val captainRecords = listOf(
            ReferralRecord(id = "c1", role = REFERRAL_ROLE_CAPTAIN, status = REFERRAL_STATUS_REWARDED, rewardAmountInr = 75L),
            ReferralRecord(id = "c2", role = REFERRAL_ROLE_CAPTAIN, status = REFERRAL_STATUS_PENDING, rewardAmountInr = 0L)
        )
        val captainSummary = computeReferralSummary(captainRecords)
        assertEquals(2, captainSummary.totalInvited)
        assertEquals(1, captainSummary.pendingCount)
        assertEquals(1, captainSummary.rewardedCount)
        assertEquals(75L, captainSummary.totalEarnedInr)

        // Independent Passenger & Captain toggles + exact reward amounts + share text in English & Hindi
        val settings = ReferralSettings(
            enabled = true,
            passengerReferralEnabled = true,
            passengerRewardAmount = 30L,
            captainReferralEnabled = false,
            captainRewardAmount = 75L,
            welcomeBonusAmount = 50L
        )
        assertTrue(settings.passengerReferralEnabled)
        assertFalse(settings.captainReferralEnabled)
        assertEquals(30L, settings.effectivePassengerRewardInr)
        assertEquals(75L, settings.effectiveCaptainRewardInr)

        val enUserShare = buildPassengerReferralShareText("Aarav", "9876543210", settings, isHindi = false)
        val hiUserShare = buildPassengerReferralShareText("Aarav", "9876543210", settings, isHindi = true)
        assertTrue(enUserShare.contains("9876543210") && enUserShare.contains("₹50") && enUserShare.contains("₹30"))
        assertTrue(enUserShare.contains("https://play.google.com/store/apps/details?id=com.sawari.bijnor&referrer=9876543210"))
        assertTrue(hiUserShare.contains("9876543210") && hiUserShare.contains("₹50") && hiUserShare.contains("₹30"))
        assertTrue(hiUserShare.contains("https://play.google.com/store/apps/details?id=com.sawari.bijnor&referrer=9876543210"))

        val enCapShare = buildCaptainReferralShareText("Vikram", "9988776655", settings, isHindi = false)
        val hiCapShare = buildCaptainReferralShareText("Vikram", "9988776655", settings, isHindi = true)
        assertTrue(enCapShare.contains("9988776655") && enCapShare.contains("₹75"))
        assertTrue(enCapShare.contains("https://play.google.com/store/apps/details?id=com.sawari.bijnor&referrer=9988776655"))
        assertTrue(hiCapShare.contains("9988776655") && hiCapShare.contains("₹75"))

        val customUrlSettings = settings.copy(appDownloadUrl = "https://sawariapp.in/download")
        val customShare = buildPassengerReferralShareText("Aarav", "9876543210", customUrlSettings, isHindi = false)
        assertTrue(customShare.contains("https://sawariapp.in/download"))
    }

    @Test
    fun supportComplaint_initialNodeNestsChatWithoutAncestorPathConflict() {
        val complaintPayload = mapOf<String, Any?>(
            "ticketNumber" to "SWR-1042",
            "status" to "open",
            "reporterRole" to "CAPTAIN"
        )
        val initialChatPayload = mapOf<String, Any?>(
            "senderUid" to "9876543210",
            "senderRole" to "CAPTAIN",
            "text" to "[Payment Issue] Fare mismatch"
        )
        val node = Sawari.com.data.SupportComplaintRepository.buildInitialComplaintNode(
            complaintPayload = complaintPayload,
            initialChatChannel = "captainChat",
            initialMsgKey = "msg_init_1",
            initialChatPayload = initialChatPayload
        )
        assertEquals("SWR-1042", node["ticketNumber"])
        assertEquals("open", node["status"])
        @Suppress("UNCHECKED_CAST")
        val nestedChannel = node["captainChat"] as? Map<String, Any?>
        assertTrue(nestedChannel != null)
        @Suppress("UNCHECKED_CAST")
        val nestedMsg = nestedChannel?.get("msg_init_1") as? Map<String, Any?>
        assertEquals("[Payment Issue] Fare mismatch", nestedMsg?.get("text"))
        assertFalse(node.keys.any { it.contains("/") })
    }

    @Test
    fun multiThemeEngine_resolvesThemesPalettesAndNeonGlowAccurately() {
        // Wire value parsing with graceful fallback to STANDARD_LIGHT
        assertEquals(SawariAppTheme.STANDARD_LIGHT, SawariAppTheme.fromWireValue(null))
        assertEquals(SawariAppTheme.STANDARD_LIGHT, SawariAppTheme.fromWireValue(""))
        assertEquals(SawariAppTheme.STANDARD_LIGHT, SawariAppTheme.fromWireValue("unknown_theme"))
        assertEquals(SawariAppTheme.DARK_NEON_GAMING, SawariAppTheme.fromWireValue("dark_neon_gaming"))
        assertEquals(SawariAppTheme.DARK_NEON_GAMING, SawariAppTheme.fromWireValue("DARK_NEON_GAMING"))
        assertEquals(SawariAppTheme.MIDNIGHT_ROYAL_GOLD, SawariAppTheme.fromWireValue("midnight_royal_gold"))
        assertEquals(SawariAppTheme.FOREST_EMERALD_PRO, SawariAppTheme.fromWireValue("forest_emerald_pro"))
        assertEquals(SawariAppTheme.SUNSET_CORAL_MODERN, SawariAppTheme.fromWireValue("sunset_coral_modern"))

        // AppSettings resolvedAppTheme syncs cleanly
        assertEquals(SawariAppTheme.STANDARD_LIGHT, AppSettings().resolvedAppTheme)
        assertEquals(
            SawariAppTheme.DARK_NEON_GAMING,
            AppSettings(appTheme = "dark_neon_gaming").resolvedAppTheme
        )

        // Dark Neon Gaming has dark canvas, glowing borders, sharper gaming corners, and distinct neon cyan/magenta accents
        val neonPalette = Sawari.com.ui.theme.paletteFor(SawariAppTheme.DARK_NEON_GAMING)
        val lightPalette = Sawari.com.ui.theme.paletteFor(SawariAppTheme.STANDARD_LIGHT)
        assertTrue(neonPalette.isDark)
        assertTrue(neonPalette.hasNeonGlow)
        assertFalse(lightPalette.isDark)
        assertFalse(lightPalette.hasNeonGlow)
        assertNotEquals(neonPalette.obsidianBg, lightPalette.obsidianBg)
        assertNotEquals(neonPalette.neonBorderPrimary, neonPalette.neonBorderSecondary)
        assertTrue(neonPalette.cardCornerRadiusDp < lightPalette.cardCornerRadiusDp)

        // All 5 themes have unique wire values and distinct primary canvas/accent palettes
        val allThemes = SawariAppTheme.entries
        assertEquals(5, allThemes.size)
        assertEquals(5, allThemes.map { it.wireValue }.toSet().size)
        assertEquals(5, allThemes.map { Sawari.com.ui.theme.paletteFor(it).obsidianBg }.toSet().size)
    }

    @Test
    fun safetyRadarSystem_detectsRouteDeviationKmlExitLongStopAndBuildsPayloads() {
        val pickup = GeoPoint(29.3724, 78.1358) // Bijnor City
        val drop = GeoPoint(29.3724, 78.2000)   // Straight east inside Bijnor
        val route = listOf(pickup, drop)
        val t0 = 1_750_000_000_000L

        // 1. On planned route -> no alert
        val onRouteEval = Sawari.com.safety.SafetyRadarEngine.evaluateSample(
            rideId = "ride_safe_1",
            currentPoint = GeoPoint(29.3725, 78.1600),
            plannedRoute = route,
            pickupPoint = pickup,
            dropPoint = drop,
            nowMs = t0,
            previousState = Sawari.com.safety.SafetyRadarTrackerState()
        )
        assertEquals(null, onRouteEval.triggeredAlertType)
        assertTrue(onRouteEval.deviationMeters < 50.0)

        // 2. Route deviation (> 500 meters off route, still inside Bijnor KML boundary)
        val deviatedPoint = GeoPoint(29.3800, 78.1600) // ~840m north of route
        val deviationEval = Sawari.com.safety.SafetyRadarEngine.evaluateSample(
            rideId = "ride_safe_1",
            currentPoint = deviatedPoint,
            plannedRoute = route,
            pickupPoint = pickup,
            dropPoint = drop,
            nowMs = t0 + 10_000L,
            previousState = onRouteEval.nextState
        )
        assertEquals(Sawari.com.safety.SAFETY_ALERT_ROUTE_DEVIATION, deviationEval.triggeredAlertType)
        assertTrue(deviationEval.deviationMeters > Sawari.com.safety.ROUTE_DEVIATION_THRESHOLD_METERS)

        // 3. KML service area boundary exit (outside Bijnor District polygon)
        val outsideKmlPoint = GeoPoint(28.6139, 77.2090) // New Delhi — far outside Bijnor KML
        val kmlExitEval = Sawari.com.safety.SafetyRadarEngine.evaluateSample(
            rideId = "ride_safe_1",
            currentPoint = outsideKmlPoint,
            plannedRoute = route,
            pickupPoint = pickup,
            dropPoint = drop,
            nowMs = t0 + 20_000L,
            previousState = onRouteEval.nextState
        )
        assertEquals(Sawari.com.safety.SAFETY_ALERT_KML_BOUNDARY_EXIT, kmlExitEval.triggeredAlertType)

        // 4. Unusual Long Stop (< 20m movement for > 3 minutes)
        val stopAnchor = GeoPoint(29.3724, 78.1700)
        val stopStart = Sawari.com.safety.SafetyRadarEngine.evaluateSample(
            rideId = "ride_stop_1",
            currentPoint = stopAnchor,
            plannedRoute = route,
            pickupPoint = pickup,
            dropPoint = drop,
            nowMs = t0,
            previousState = Sawari.com.safety.SafetyRadarTrackerState()
        )
        assertEquals(null, stopStart.triggeredAlertType)

        // 2 minutes stationary (< 3 min) -> still no alert
        val atTwoMins = Sawari.com.safety.SafetyRadarEngine.evaluateSample(
            rideId = "ride_stop_1",
            currentPoint = GeoPoint(29.37245, 78.17005), // ~7m drift (< 20m)
            plannedRoute = route,
            pickupPoint = pickup,
            dropPoint = drop,
            nowMs = t0 + 120_000L,
            previousState = stopStart.nextState
        )
        assertEquals(null, atTwoMins.triggeredAlertType)

        // 3 minutes 5 seconds stationary -> triggers Long Stop
        val atThreeMins = Sawari.com.safety.SafetyRadarEngine.evaluateSample(
            rideId = "ride_stop_1",
            currentPoint = GeoPoint(29.37246, 78.17006),
            plannedRoute = route,
            pickupPoint = pickup,
            dropPoint = drop,
            nowMs = t0 + 185_000L,
            previousState = atTwoMins.nextState
        )
        assertEquals(Sawari.com.safety.SAFETY_ALERT_LONG_STOP, atThreeMins.triggeredAlertType)

        // User taps "Yes, I'm Safe" -> resets anchor and suppresses duplicate Long Stop during cooldown
        val safeState = Sawari.com.safety.SafetyRadarEngine.recordSafeConfirmation(
            state = atThreeMins.nextState,
            alertType = Sawari.com.safety.SAFETY_ALERT_LONG_STOP,
            currentPoint = GeoPoint(29.37246, 78.17006),
            nowMs = t0 + 186_000L
        )
        val afterSafe = Sawari.com.safety.SafetyRadarEngine.evaluateSample(
            rideId = "ride_stop_1",
            currentPoint = GeoPoint(29.37246, 78.17006),
            plannedRoute = route,
            pickupPoint = pickup,
            dropPoint = drop,
            nowMs = t0 + 195_000L,
            previousState = safeState
        )
        assertEquals(null, afterSafe.triggeredAlertType)

        // 5. Firebase /safetyAlerts/{alertId} schema completeness
        val alert = Sawari.com.safety.SafetyAlert(
            id = "alert_1",
            rideId = "ride_999",
            alertType = Sawari.com.safety.SAFETY_ALERT_SOS,
            triggeredBy = Sawari.com.safety.SAFETY_TRIGGER_PASSENGER,
            passengerName = "Aarav",
            passengerPhone = "9876543210",
            captainName = "Vikram",
            captainPhone = "9988776655",
            vehicleNumber = "UP20AB1234",
            latitude = 29.3724,
            longitude = 78.1358,
            timestamp = t0,
            status = Sawari.com.safety.SAFETY_STATUS_ACTIVE
        )
        val payload = Sawari.com.safety.SafetyRadarEngine.buildSafetyAlertPayload(alert, t0)
        val expectedKeys = setOf(
            "rideId", "alertType", "triggeredBy", "passengerName", "passengerPhone",
            "captainName", "captainPhone", "vehicleNumber", "latitude", "longitude",
            "timestamp", "status"
        )
        assertEquals(expectedKeys, payload.keys)
        assertTrue(alert.isActive)

        // 6. WhatsApp live ride share message contains Google Maps link, Captain name, Vehicle number, and Ride ID
        val ride = SawariRide(
            id = "ride_999",
            captainName = "Vikram Singh",
            captainVehicleNumber = "UP20AB1234",
            pickupAddress = "Civil Lines",
            dropAddress = "Bijnor Station"
        )
        val waMessage = Sawari.com.safety.SafetyRadarEngine.buildWhatsAppLiveRideMessage(
            ride = ride,
            latitude = 29.3724,
            longitude = 78.1358,
            isCaptain = false
        )
        assertTrue(waMessage.contains("https://maps.google.com/?q=29.3724,78.1358"))
        assertTrue(waMessage.contains("Vikram Singh"))
        assertTrue(waMessage.contains("UP20AB1234"))
        assertTrue(waMessage.contains("ride_999"))
    }

    @Test
    fun directLoginAccountResolver_routesUserCaptainAndUnregisteredCorrectly() {
        val sampleUser = SawariUser(id = "9876543210", userId = "9876543210", name = "Aarav", phone = "9876543210")
        val sampleCaptain = SawariCaptain(id = "9988776655", userId = "9988776655", name = "Vikram", phone = "9988776655")
        val sampleKyc = Sawari.com.model.KycRequest(captainId = "9111222333", name = "Rohan", phone = "9111222333")

        // Registered User logging in from User screen -> UserAccount
        assertEquals(
            Sawari.com.model.DirectLoginLookupResult.UserAccount(sampleUser),
            Sawari.com.model.resolveDirectLoginAccount(
                user = sampleUser,
                captain = null,
                kyc = null,
                preferCaptain = false
            )
        )

        // Registered Captain attempting to log in from User screen -> aborted with WrongPortalUseCaptain
        assertEquals(
            Sawari.com.model.DirectLoginLookupResult.WrongPortalUseCaptain,
            Sawari.com.model.resolveDirectLoginAccount(
                user = null,
                captain = sampleCaptain,
                kyc = null,
                preferCaptain = false
            )
        )

        // Registered Captain KYC applicant attempting to log in from User screen -> aborted with WrongPortalUseCaptain
        assertEquals(
            Sawari.com.model.DirectLoginLookupResult.WrongPortalUseCaptain,
            Sawari.com.model.resolveDirectLoginAccount(
                user = null,
                captain = null,
                kyc = sampleKyc,
                preferCaptain = false
            )
        )

        // Registered User attempting to log in from Captain screen -> aborted with WrongPortalUseUser
        assertEquals(
            Sawari.com.model.DirectLoginLookupResult.WrongPortalUseUser,
            Sawari.com.model.resolveDirectLoginAccount(
                user = sampleUser,
                captain = null,
                kyc = null,
                preferCaptain = true
            )
        )

        // Registered Captain KYC applicant logging in on Captain screen -> CaptainKycApplication
        assertEquals(
            Sawari.com.model.DirectLoginLookupResult.CaptainKycApplication(sampleKyc),
            Sawari.com.model.resolveDirectLoginAccount(
                user = null,
                captain = null,
                kyc = sampleKyc,
                preferCaptain = true
            )
        )

        // Dual-role number respects the screen the user logged in from
        assertEquals(
            Sawari.com.model.DirectLoginLookupResult.UserAccount(sampleUser),
            Sawari.com.model.resolveDirectLoginAccount(
                user = sampleUser,
                captain = sampleCaptain,
                kyc = null,
                preferCaptain = false
            )
        )
        assertEquals(
            Sawari.com.model.DirectLoginLookupResult.CaptainApproved(sampleCaptain),
            Sawari.com.model.resolveDirectLoginAccount(
                user = sampleUser,
                captain = sampleCaptain,
                kyc = null,
                preferCaptain = true
            )
        )

        // Unregistered number -> NotRegistered
        assertEquals(
            Sawari.com.model.DirectLoginLookupResult.NotRegistered,
            Sawari.com.model.resolveDirectLoginAccount(
                user = null,
                captain = null,
                kyc = null,
                preferCaptain = false
            )
        )

        // Verify English & Hindi direct-login and wrong-portal strings
        val en = Sawari.com.ui.i18n.stringsFor(Sawari.com.ui.i18n.SawariLanguage.ENGLISH)
        val hi = Sawari.com.ui.i18n.stringsFor(Sawari.com.ui.i18n.SawariLanguage.HINDI)
        assertFalse(en.userLoginDesc.contains("OTP", ignoreCase = true))
        assertFalse(en.captainLoginDesc.contains("OTP", ignoreCase = true))
        assertFalse(hi.userLoginDesc.contains("OTP", ignoreCase = true))
        assertFalse(hi.captainLoginDesc.contains("OTP", ignoreCase = true))
        assertTrue(en.numberNotRegisteredError.contains("not registered", ignoreCase = true))
        assertTrue(hi.numberNotRegisteredError.isNotBlank())
        assertTrue(en.wrongPortalUseUserError.contains("User screen", ignoreCase = true))
        assertTrue(en.wrongPortalUseCaptainError.contains("Captain screen", ignoreCase = true))
        assertTrue(hi.wrongPortalUseUserError.isNotBlank() && hi.wrongPortalUseCaptainError.isNotBlank())
        assertTrue(en.submitLogin.isNotBlank() && hi.submitLogin.isNotBlank())
        assertTrue(en.signUpNowAction.isNotBlank() && hi.signUpNowAction.isNotBlank())
        assertTrue(en.goToUserLoginAction.isNotBlank() && hi.goToUserLoginAction.isNotBlank())
        assertTrue(en.goToCaptainLoginAction.isNotBlank() && hi.goToCaptainLoginAction.isNotBlank())
    }

    @Test
    fun mercatorMapProjection_roundTripsCoordinatesAndComputesVisibleTiles() {
        val bijnor = GeoPoint(29.3724, 78.1358)
        val tileSize = 512.0
        val zoom = 13.0
        val world = Sawari.com.geo.MercatorMapProjection.latLngToWorldPx(
            bijnor.latitude,
            bijnor.longitude,
            zoom,
            tileSize
        )
        val roundTrip = Sawari.com.geo.MercatorMapProjection.worldPxToLatLng(
            world.x,
            world.y,
            zoom,
            tileSize
        )
        assertEquals(bijnor.latitude, roundTrip.latitude, 1e-5)
        assertEquals(bijnor.longitude, roundTrip.longitude, 1e-5)

        val cam = Sawari.com.geo.CameraPosition(bijnor.latitude, bijnor.longitude, zoom)
        val centerFromScreen = Sawari.com.geo.MercatorMapProjection.screenToLatLng(
            screenX = 540f,
            screenY = 400f,
            viewportWidthPx = 1080f,
            viewportHeightPx = 800f,
            camera = cam,
            tileSizePx = tileSize
        )
        assertEquals(bijnor.latitude, centerFromScreen.latitude, 1e-5)
        assertEquals(bijnor.longitude, centerFromScreen.longitude, 1e-5)

        val tiles = Sawari.com.geo.MercatorMapProjection.visibleTiles(
            camera = cam,
            viewportWidthPx = 1080f,
            viewportHeightPx = 800f,
            tileSizePx = tileSize
        )
        assertTrue(tiles.isNotEmpty())
        assertTrue(tiles.all { it.z == 13 && it.x >= 0 && it.y >= 0 })

        val fitted = Sawari.com.geo.MercatorMapProjection.computeFitBoundsCamera(
            points = listOf(GeoPoint(29.3724, 78.1358), GeoPoint(29.4500, 78.3400)),
            viewportWidthPx = 1080f,
            viewportHeightPx = 800f,
            tileSizePx = tileSize
        )
        assertTrue(fitted != null)
        assertTrue(fitted!!.zoom in Sawari.com.geo.MercatorMapProjection.MIN_ZOOM..14.5)
    }

    @Test
    fun razorpayGatewayPurpose_formatsExactInrPaiseAndPhoneWithoutStaticUpiVpa() {
        val ride = SawariRide(
            id = "ride_rzp_1234",
            passengerUid = "user_1",
            passengerName = "Rohan",
            passengerPhone = "9876543210",
            fareInr = 200L
        )
        val user = Sawari.com.model.SawariUser(
            userId = "user_1",
            name = "Rohan",
            phone = "9876543210"
        )
        val purpose = Sawari.com.payment.RazorpayCheckoutPurpose.UserRideOnlinePayment(
            ride = ride,
            user = user,
            amountInr = 200L
        )
        assertEquals(20_000L, Sawari.com.payment.SawariRazorpayHelper.toRazorpayAmountPaise(purpose.amountInr))
        assertEquals("RIDE_ONLINE_PAYMENT", purpose.purposeTag)
        assertEquals("ride_rzp_1234", purpose.referenceId)
        assertEquals("+919876543210", Sawari.com.payment.SawariRazorpayHelper.normalizeIndianPhoneForRazorpay(purpose.prefillPhone))
        assertNull(Sawari.com.payment.SawariRazorpayHelper.validatePurposeAmount(purpose))
        assertFalse(purpose.description.contains("sawariapp@axl"))
    }

    @Test
    fun spinAndWin_weightedProbabilitiesQuotaWheelAlignmentAndFormattingWorkAccurately() {
        val segments = Sawari.com.model.SAWARI_SPIN_WHEEL_SEGMENTS
        assertEquals(8, segments.size)
        assertEquals(
            listOf("50 पैसे", "₹1", "₹1.50", "₹2", "₹5", "₹10", "₹20", "Better luck next time"),
            segments.map { it.label }
        )
        assertEquals(
            listOf(0.50, 1.0, 1.50, 2.0, 5.0, 10.0, 20.0, 0.0),
            segments.map { it.amountInr }
        )
        assertTrue(segments.last().isNoReward)
        assertTrue(segments.dropLast(1).none { it.isNoReward })

        // Verify exact AdMob IDs & quota/paid spin constants
        assertEquals(
            "ca-app-pub-6790585358479864~1789501374",
            Sawari.com.model.SAWARI_ADMOB_APP_ID
        )
        assertEquals(
            "ca-app-pub-6790585358479864/5521309937",
            Sawari.com.model.SAWARI_SPIN_REWARDED_AD_UNIT_ID
        )
        assertEquals(3, Sawari.com.model.SPIN_FREE_DAILY_QUOTA)
        assertEquals(2.0, Sawari.com.model.SPIN_PAID_COST_INR, 0.0001)

        // Weighted probability check across 10,000 deterministic draws: lower rewards & no-reward dominate
        val seededRandom = kotlin.random.Random(42)
        val counts = IntArray(segments.size)
        val draws = 10_000
        repeat(draws) {
            val picked = Sawari.com.model.selectWeightedSpinSegment(
                randomRoll = seededRandom.nextDouble(),
                segments = segments
            )
            counts[picked.index]++
        }
        val lowTierAndNoRewardFraction = (counts[0] + counts[1] + counts[2] + counts[7]).toDouble() / draws
        val topJackpotFraction = counts[6].toDouble() / draws
        assertTrue("Expected lower tiers + better luck > 80%, got $lowTierAndNoRewardFraction", lowTierAndNoRewardFraction > 0.80)
        assertTrue("Expected ₹20 jackpot < 2%, got $topJackpotFraction", topJackpotFraction < 0.02)
        assertTrue(counts[0] > counts[1] && counts[1] > counts[2] && counts[2] > counts[3])
        assertTrue("Expected 'Better luck next time' to occur regularly", counts[7] > 2000)

        // 3 free spins every 24h window calculation & auto-reset
        val t0 = 1_700_000_000_000L
        val freshState = Sawari.com.model.UserSpinState()
        assertEquals(3, freshState.effectiveFreeSpinsRemaining(t0))
        assertEquals(0L, freshState.nextResetRemainingMs(t0))

        val usedTwoState = Sawari.com.model.UserSpinState(
            windowStartAt = t0,
            freeSpinsUsedInWindow = 2
        )
        assertEquals(1, usedTwoState.effectiveFreeSpinsRemaining(t0 + 60_000L))
        assertFalse(usedTwoState.isWindowExpired(t0 + 60_000L))

        val exhaustedState = usedTwoState.copy(freeSpinsUsedInWindow = 3)
        assertEquals(0, exhaustedState.effectiveFreeSpinsRemaining(t0 + 3_600_000L))
        // After 24h expires -> automatically resets to 3 free spins
        val after24h = t0 + Sawari.com.model.SPIN_RESET_WINDOW_MS
        assertTrue(exhaustedState.isWindowExpired(after24h))
        assertEquals(3, exhaustedState.effectiveFreeSpinsRemaining(after24h))

        // Wheel target rotation always aligns winning segment center under 12 o'clock (-90°)
        val sweep = 360f / segments.size.toFloat()
        segments.forEach { seg ->
            val targetDeg = Sawari.com.model.computeSpinTargetRotationDeg(
                currentRotationDeg = 135f,
                winningIndex = seg.index,
                segmentCount = segments.size,
                fullRotations = 6
            )
            val sliceCenterLocal = seg.index * sweep + (sweep / 2f)
            val finalAngleMod = ((sliceCenterLocal + targetDeg) % 360f + 360f) % 360f
            val distanceToTop = kotlin.math.min(finalAngleMod, 360f - finalAngleMod)
            assertTrue("Segment ${seg.label} misaligned by $distanceToTop deg", distanceToTop < 0.05f)
        }

        // Exact fractional INR wallet formatting
        assertEquals("₹0", Sawari.com.model.formatWalletInr(0.0))
        assertEquals("₹0.50", Sawari.com.model.formatWalletInr(0.5))
        assertEquals("₹1.50", Sawari.com.model.formatWalletInr(1.5))
        assertEquals("₹10", Sawari.com.model.formatWalletInr(10.0))
        assertEquals("₹12.50", Sawari.com.model.formatWalletInr(12.5))
    }

    @Test
    fun adMobRemoteConfig_validatesOverridesAndFallsBackSafely() {
        // Valid remote IDs updated via Admin Panel override defaults cleanly
        val remote = Sawari.com.model.resolveAdMobConfig(
            remoteAppId = "  ca-app-pub-1111222233334444~9999888877  ",
            remoteRewardedAdUnitId = "ca-app-pub-1111222233334444/5555666677",
            remoteBannerAdUnitId = "ca-app-pub-1111222233334444/1111222233",
            remoteInterstitialAdUnitId = "ca-app-pub-1111222233334444/2222333344",
            remoteAppOpenAdUnitId = "ca-app-pub-1111222233334444/3333444455",
            remoteNativeAdUnitId = "ca-app-pub-1111222233334444/4444555566",
            updatedAt = 1_750_000_000_000L
        )
        assertEquals("ca-app-pub-1111222233334444~9999888877", remote.effectiveAppId)
        assertEquals("ca-app-pub-1111222233334444/5555666677", remote.effectiveRewardedAdUnitId)
        assertEquals("ca-app-pub-1111222233334444/1111222233", remote.effectiveBannerAdUnitId)
        assertEquals("ca-app-pub-1111222233334444/2222333344", remote.effectiveInterstitialAdUnitId)
        assertEquals("ca-app-pub-1111222233334444/3333444455", remote.effectiveAppOpenAdUnitId)
        assertEquals("ca-app-pub-1111222233334444/4444555566", remote.effectiveNativeAdUnitId)

        // Blank or malformed remote IDs safely fall back to Sawari defaults without crashing
        val fallback = Sawari.com.model.resolveAdMobConfig(
            remoteAppId = "not-a-valid-app-id",
            remoteRewardedAdUnitId = "",
            remoteBannerAdUnitId = "invalid"
        )
        assertEquals(Sawari.com.model.SAWARI_ADMOB_APP_ID, fallback.effectiveAppId)
        assertEquals(Sawari.com.model.SAWARI_SPIN_REWARDED_AD_UNIT_ID, fallback.effectiveRewardedAdUnitId)
        assertEquals("", fallback.effectiveBannerAdUnitId)

        // Format validators distinguish App ID (~) vs Ad Unit ID (/)
        assertTrue(Sawari.com.model.isValidAdMobAppId("ca-app-pub-6790585358479864~1789501374"))
        assertFalse(Sawari.com.model.isValidAdMobAppId("ca-app-pub-6790585358479864/5521309937"))
        assertTrue(Sawari.com.model.isValidAdMobUnitId("ca-app-pub-6790585358479864/5521309937"))
        assertFalse(Sawari.com.model.isValidAdMobUnitId("ca-app-pub-6790585358479864~1789501374"))
    }

    @Test
    fun captainSpinAndWinFlagAndWalletFormatting_respectsOverridesAndDefaultsFalse() {
        // Strictly false when unset in Firebase
        assertFalse(
            Sawari.com.model.resolveCaptainSpinAndWinEnabled(
                captainConfigDirect = null,
                captainSpinNode = null,
                captainSettingsFlag = null,
                captainRootFlag = null,
                sharedSpinAndWinEnabled = null
            )
        )

        // Falls back to shared spin_and_win_enabled when no dedicated captain flag is set
        assertTrue(
            Sawari.com.model.resolveCaptainSpinAndWinEnabled(
                captainConfigDirect = null,
                captainSpinNode = null,
                captainSettingsFlag = null,
                captainRootFlag = null,
                sharedSpinAndWinEnabled = true
            )
        )

        // Dedicated captain_spin_and_win_enabled = false strictly disables Captain even if User is enabled
        assertFalse(
            Sawari.com.model.resolveCaptainSpinAndWinEnabled(
                captainConfigDirect = false,
                captainSpinNode = true,
                captainSettingsFlag = true,
                captainRootFlag = true,
                sharedSpinAndWinEnabled = true
            )
        )

        // Dedicated captain_spin_and_win_enabled = true enables Captain even if User is disabled
        assertTrue(
            Sawari.com.model.resolveCaptainSpinAndWinEnabled(
                captainConfigDirect = null,
                captainSpinNode = true,
                captainSettingsFlag = null,
                captainRootFlag = null,
                sharedSpinAndWinEnabled = false
            )
        )

        // Captain fractional promoWalletBalance formatting (50 पैसे, ₹1.50, negative due)
        val capPositive = SawariCaptain(
            userId = "cap_spin_1",
            promoWalletBalance = 12L,
            promoWalletBalanceExact = 12.50
        )
        assertEquals("₹12.50", capPositive.formattedPromoWalletBalance)
        assertFalse(capPositive.hasNegativeWalletBalance)

        val capHalfRupee = capPositive.copy(promoWalletBalance = 0L, promoWalletBalanceExact = 0.50)
        assertEquals("₹0.50", capHalfRupee.formattedPromoWalletBalance)
        assertFalse(capHalfRupee.hasNegativeWalletBalance)

        val capNegative = capPositive.copy(promoWalletBalance = -6L, promoWalletBalanceExact = -5.50)
        assertEquals("-₹5.50", capNegative.formattedPromoWalletBalance)
        assertTrue(capNegative.hasNegativeWalletBalance)
    }

    @Test
    fun adMobPlacementSettings_strictlyIsolateUserAndCaptainFlagsAndDefaultFalse() {
        // Default AdMobSettings keeps every User & Captain placement strictly disabled
        val defaults = Sawari.com.model.AdMobSettings()
        assertFalse(defaults.user.canShowHomeBanner)
        assertFalse(defaults.user.canShowRideCompleteInterstitial)
        assertFalse(defaults.user.canShowHistoryNativeAd)
        assertFalse(defaults.user.canShowStartupAppOpen)
        assertFalse(defaults.user.anyPlacementEnabled)
        assertFalse(defaults.captain.canShowHomeBanner)
        assertFalse(defaults.captain.canShowRideCompleteInterstitial)
        assertFalse(defaults.captain.canShowHistoryNativeAd)
        assertFalse(defaults.captain.canShowStartupAppOpen)
        assertFalse(defaults.captain.anyPlacementEnabled)

        // Independent flags & separate Ad Unit IDs for User vs Captain
        val userCfg = Sawari.com.model.resolveAdMobInterfaceSettings(
            audience = Sawari.com.model.AdMobAudience.USER,
            remoteAppId = "ca-app-pub-1111222233334444~1000000001",
            bannerEnabled = true,
            remoteBannerAdUnitId = "ca-app-pub-1111222233334444/1000000011",
            interstitialEnabled = false,
            remoteInterstitialAdUnitId = "ca-app-pub-1111222233334444/1000000012",
            nativeEnabled = true,
            remoteNativeAdUnitId = "ca-app-pub-1111222233334444/1000000013",
            appOpenEnabled = false,
            remoteAppOpenAdUnitId = "ca-app-pub-1111222233334444/1000000014"
        )
        val captainCfg = Sawari.com.model.resolveAdMobInterfaceSettings(
            audience = Sawari.com.model.AdMobAudience.CAPTAIN,
            remoteAppId = "ca-app-pub-1111222233334444~2000000002",
            bannerEnabled = false,
            remoteBannerAdUnitId = "ca-app-pub-1111222233334444/2000000021",
            interstitialEnabled = true,
            remoteInterstitialAdUnitId = "ca-app-pub-1111222233334444/2000000022",
            nativeEnabled = false,
            remoteNativeAdUnitId = "ca-app-pub-1111222233334444/2000000023",
            appOpenEnabled = true,
            remoteAppOpenAdUnitId = "",
            fallbackAppOpenAdUnitId = "ca-app-pub-1111222233334444/9999999999"
        )

        val settings = Sawari.com.model.AdMobSettings(user = userCfg, captain = captainCfg)

        // User: Banner ON, Interstitial OFF, Native ON, App Open OFF
        assertTrue(settings.user.canShowHomeBanner)
        assertFalse(settings.user.canShowRideCompleteInterstitial)
        assertTrue(settings.user.canShowHistoryNativeAd)
        assertFalse(settings.user.canShowStartupAppOpen)
        assertEquals("ca-app-pub-1111222233334444/1000000011", settings.user.effectiveBannerAdUnitId)
        assertEquals("ca-app-pub-1111222233334444/1000000013", settings.user.effectiveNativeAdUnitId)

        // Captain: Banner OFF, Interstitial ON, Native OFF, App Open ON (with shared fallback unit ID)
        assertFalse(settings.captain.canShowHomeBanner)
        assertTrue(settings.captain.canShowRideCompleteInterstitial)
        assertFalse(settings.captain.canShowHistoryNativeAd)
        assertTrue(settings.captain.canShowStartupAppOpen)
        assertEquals("ca-app-pub-1111222233334444/2000000022", settings.captain.effectiveInterstitialAdUnitId)
        assertEquals("ca-app-pub-1111222233334444/9999999999", settings.captain.effectiveAppOpenAdUnitId)

        // Flag enabled=true with invalid/blank unit ID still safely stays disabled
        val missingIdCfg = Sawari.com.model.resolveAdMobInterfaceSettings(
            audience = Sawari.com.model.AdMobAudience.USER,
            remoteAppId = null,
            bannerEnabled = true,
            remoteBannerAdUnitId = "invalid-id",
            interstitialEnabled = true,
            remoteInterstitialAdUnitId = "",
            nativeEnabled = true,
            remoteNativeAdUnitId = null,
            appOpenEnabled = true,
            remoteAppOpenAdUnitId = "ca-app-pub-111~222" // App ID instead of Ad Unit ID
        )
        assertFalse(missingIdCfg.canShowHomeBanner)
        assertFalse(missingIdCfg.canShowWalletBanner)
        assertFalse(missingIdCfg.canShowHistoryBanner)
        assertFalse(missingIdCfg.canShowRideCompleteInterstitial)
        assertFalse(missingIdCfg.canShowHistoryNativeAd)
        assertFalse(missingIdCfg.canShowStartupAppOpen)
        assertFalse(missingIdCfg.anyPlacementEnabled)

        // Independent Wallet & History Banner toggles fall back cleanly to shared bannerAdUnitId when placement unit ID omitted
        val walletHistoryCfg = Sawari.com.model.resolveAdMobInterfaceSettings(
            audience = Sawari.com.model.AdMobAudience.USER,
            remoteAppId = "ca-app-pub-1111222233334444~1000000001",
            bannerEnabled = false,
            remoteBannerAdUnitId = "ca-app-pub-1111222233334444/1000000011",
            interstitialEnabled = false,
            remoteInterstitialAdUnitId = null,
            nativeEnabled = false,
            remoteNativeAdUnitId = null,
            appOpenEnabled = false,
            remoteAppOpenAdUnitId = null,
            walletBannerEnabled = true,
            remoteWalletBannerAdUnitId = "",
            historyBannerEnabled = true,
            remoteHistoryBannerAdUnitId = "ca-app-pub-1111222233334444/1000000099"
        )
        assertFalse(walletHistoryCfg.canShowHomeBanner)
        assertTrue(walletHistoryCfg.canShowWalletBanner)
        assertEquals("ca-app-pub-1111222233334444/1000000011", walletHistoryCfg.effectiveWalletBannerAdUnitId)
        assertTrue(walletHistoryCfg.canShowHistoryBanner)
        assertEquals("ca-app-pub-1111222233334444/1000000099", walletHistoryCfg.effectiveHistoryBannerAdUnitId)
        assertTrue(walletHistoryCfg.anyPlacementEnabled)

        // Captain Wallet & History Banner toggles are completely independent of User flags
        val captainWalletHistoryCfg = Sawari.com.model.resolveAdMobInterfaceSettings(
            audience = Sawari.com.model.AdMobAudience.CAPTAIN,
            remoteAppId = "ca-app-pub-1111222233334444~2000000002",
            bannerEnabled = false,
            remoteBannerAdUnitId = "ca-app-pub-1111222233334444/2000000022",
            interstitialEnabled = false,
            remoteInterstitialAdUnitId = null,
            nativeEnabled = false,
            remoteNativeAdUnitId = null,
            appOpenEnabled = false,
            remoteAppOpenAdUnitId = null,
            walletBannerEnabled = false,
            remoteWalletBannerAdUnitId = "",
            historyBannerEnabled = true,
            remoteHistoryBannerAdUnitId = null
        )
        val combinedIndependent = Sawari.com.model.AdMobSettings(
            user = walletHistoryCfg,
            captain = captainWalletHistoryCfg
        )
        assertTrue(combinedIndependent.user.canShowWalletBanner)
        assertFalse(combinedIndependent.captain.canShowWalletBanner)
        assertTrue(combinedIndependent.user.canShowHistoryBanner)
        assertTrue(combinedIndependent.captain.canShowHistoryBanner)
        assertEquals("ca-app-pub-1111222233334444/2000000022", combinedIndependent.captain.effectiveHistoryBannerAdUnitId)
    }

    @Test
    fun dutyPassQueue_activatesFirstPassImmediatelyAndQueuesSubsequentPurchasesInFifoStandbyOrder() {
        val t0 = 1_750_000_000_000L
        val dailyPlan = Sawari.com.model.DutyPassPlan(id = "plan_1d", name = "Daily Pass", durationHours = 24L, offerPrice = 49L, isActive = true)
        val weeklyPlan = Sawari.com.model.DutyPassPlan(id = "plan_7d", name = "Weekly Pass", durationHours = 168L, offerPrice = 249L, isActive = true)
        val monthlyPlan = Sawari.com.model.DutyPassPlan(id = "plan_30d", name = "Monthly Pass", durationHours = 720L, offerPrice = 799L, isActive = true)

        // 1. First purchase with no active pass -> activates immediately
        val first = Sawari.com.model.planDutyPassPurchase(
            currentActive = null,
            legacyExpiresAt = 0L,
            queuedPasses = emptyList(),
            isPaused = false,
            newPassId = "pass_1",
            plan = dailyPlan,
            nowMillis = t0
        )
        assertFalse(first.wasQueued)
        assertEquals(0, first.queuePosition)
        assertEquals("active", first.newEntry.status)
        assertEquals(t0 + 24L * 3_600_000L, first.effectiveExpiresAt)
        assertTrue(first.resultingQueue.isEmpty())

        // 2. Second purchase while first is still active -> queued in standby #1, active pass expiry unchanged
        val t1 = t0 + 2L * 3_600_000L
        val second = Sawari.com.model.planDutyPassPurchase(
            currentActive = first.resultingActivePass,
            legacyExpiresAt = first.effectiveExpiresAt,
            queuedPasses = first.resultingQueue,
            isPaused = false,
            newPassId = "pass_2",
            plan = weeklyPlan,
            nowMillis = t1
        )
        assertTrue(second.wasQueued)
        assertEquals(1, second.queuePosition)
        assertEquals("queued", second.newEntry.status)
        assertEquals(first.effectiveExpiresAt, second.effectiveExpiresAt)
        assertEquals(listOf("pass_2"), second.resultingQueue.map { it.id })

        // 3. Third purchase while first is still active -> queued in standby #2 (FIFO)
        val t2 = t1 + 1_000L
        val third = Sawari.com.model.planDutyPassPurchase(
            currentActive = second.resultingActivePass,
            legacyExpiresAt = second.effectiveExpiresAt,
            queuedPasses = second.resultingQueue,
            isPaused = false,
            newPassId = "pass_3",
            plan = monthlyPlan,
            nowMillis = t2
        )
        assertTrue(third.wasQueued)
        assertEquals(2, third.queuePosition)
        assertEquals(listOf("pass_2", "pass_3"), third.resultingQueue.map { it.id })
    }

    @Test
    fun dutyPassQueue_autoActivatesNextStandbyPassInFifoOrderUponExpirationAndRespectsAdminPause() {
        val t0 = 1_750_000_000_000L
        val hourMs = 3_600_000L
        val activePass = Sawari.com.model.CaptainDutyPassEntry(
            id = "pass_1",
            planId = "plan_1d",
            planName = "Daily Pass",
            durationHours = 24L,
            durationMs = 24L * hourMs,
            priceInr = 49L,
            status = Sawari.com.model.DutyPassEntryStatus.ACTIVE.wireValue,
            purchasedAt = t0,
            activatedAt = t0,
            expiresAt = t0 + 24L * hourMs
        )
        val queuedFirst = Sawari.com.model.CaptainDutyPassEntry(
            id = "pass_2",
            planId = "plan_7d",
            planName = "Weekly Pass",
            durationHours = 168L,
            durationMs = 168L * hourMs,
            priceInr = 249L,
            status = Sawari.com.model.DutyPassEntryStatus.QUEUED.wireValue,
            purchasedAt = t0 + 10_000L
        )
        val queuedSecond = Sawari.com.model.CaptainDutyPassEntry(
            id = "pass_3",
            planId = "plan_3d",
            planName = "3-Day Pass",
            durationHours = 72L,
            durationMs = 72L * hourMs,
            priceInr = 129L,
            status = Sawari.com.model.DutyPassEntryStatus.QUEUED.wireValue,
            purchasedAt = t0 + 20_000L
        )

        val captain = SawariCaptain(
            userId = "cap_queue_test",
            kycStatus = "approved",
            dutyPassExpiresAt = activePass.expiresAt,
            activeDutyPass = activePass,
            queuedDutyPasses = listOf(queuedSecond, queuedFirst) // Intentionally out-of-order to verify FIFO sort
        )

        // Before expiry: active pass stays active, queue untouched
        assertFalse(captain.needsQueuedPassAutoActivation(t0 + 12L * hourMs))
        assertEquals(listOf("pass_2", "pass_3"), captain.sortedQueuedDutyPasses.map { it.id })
        val midCheck = Sawari.com.model.resolveDutyPassQueueState(
            currentActive = activePass,
            legacyExpiresAt = activePass.expiresAt,
            queuedPasses = captain.queuedDutyPasses,
            isPaused = false,
            nowMillis = t0 + 12L * hourMs
        )
        assertFalse(midCheck.changed)
        assertEquals(null, midCheck.newlyActivatedPass)
        assertEquals("pass_1", midCheck.activePass?.id)

        // If Admin paused the pass: expiration timestamp does NOT consume queued passes
        val pausedCheck = Sawari.com.model.resolveDutyPassQueueState(
            currentActive = activePass,
            legacyExpiresAt = activePass.expiresAt,
            queuedPasses = captain.queuedDutyPasses,
            isPaused = true,
            nowMillis = activePass.expiresAt + 5_000L
        )
        assertFalse(pausedCheck.changed)
        assertEquals(null, pausedCheck.newlyActivatedPass)
        assertEquals(2, pausedCheck.remainingQueue.size)

        // Immediately upon expiration (not paused): pass_2 activates automatically, pass_3 remains next up
        val expiryMoment = activePass.expiresAt + 1_000L
        assertTrue(captain.needsQueuedPassAutoActivation(expiryMoment))
        val afterFirstExpiry = Sawari.com.model.resolveDutyPassQueueState(
            currentActive = activePass,
            legacyExpiresAt = activePass.expiresAt,
            queuedPasses = captain.queuedDutyPasses,
            isPaused = false,
            nowMillis = expiryMoment
        )
        assertTrue(afterFirstExpiry.changed)
        assertEquals("pass_2", afterFirstExpiry.newlyActivatedPass?.id)
        assertEquals("active", afterFirstExpiry.activePass?.status)
        assertEquals(expiryMoment + 168L * hourMs, afterFirstExpiry.effectiveExpiresAt)
        assertEquals(listOf("pass_3"), afterFirstExpiry.remainingQueue.map { it.id })

        // When pass_2 later expires: pass_3 activates automatically and queue becomes empty
        val secondExpiryMoment = afterFirstExpiry.effectiveExpiresAt + 1_000L
        val afterSecondExpiry = Sawari.com.model.resolveDutyPassQueueState(
            currentActive = afterFirstExpiry.activePass,
            legacyExpiresAt = afterFirstExpiry.effectiveExpiresAt,
            queuedPasses = afterFirstExpiry.remainingQueue,
            isPaused = false,
            nowMillis = secondExpiryMoment
        )
        assertTrue(afterSecondExpiry.changed)
        assertEquals("pass_3", afterSecondExpiry.newlyActivatedPass?.id)
        assertEquals(secondExpiryMoment + 72L * hourMs, afterSecondExpiry.effectiveExpiresAt)
        assertTrue(afterSecondExpiry.remainingQueue.isEmpty())
    }

    @Test
    fun dutyPassQueue_legacyCaptainWithOnlyExpiresAtQueuesNewPurchaseSafely() {
        val now = 1_750_000_000_000L
        val legacyExpiry = now + 10L * 3_600_000L
        val dailyPlan = Sawari.com.model.DutyPassPlan(id = "plan_1d", name = "Daily Pass", durationHours = 24L, offerPrice = 49L, isActive = true)

        val legacyCaptain = SawariCaptain(
            userId = "cap_legacy",
            dutyPassExpiresAt = legacyExpiry,
            activeDutyPass = null,
            queuedDutyPasses = emptyList()
        )
        assertTrue(legacyCaptain.hasValidDutyPass(now))
        assertEquals("Active Duty Pass", legacyCaptain.effectiveActiveDutyPass(now)?.planName)

        val purchase = Sawari.com.model.planDutyPassPurchase(
            currentActive = null,
            legacyExpiresAt = legacyExpiry,
            queuedPasses = emptyList(),
            isPaused = false,
            newPassId = "pass_new_queued",
            plan = dailyPlan,
            nowMillis = now
        )
        assertTrue(purchase.wasQueued)
        assertEquals(1, purchase.queuePosition)
        assertEquals(legacyExpiry, purchase.effectiveExpiresAt)
        assertEquals(listOf("pass_new_queued"), purchase.resultingQueue.map { it.id })
    }

    @Test
    fun sawariSixFeatures_parcelPricingGoalProgressHotspotsLiveShareAndReceiptsWorkAccurately() {
        // 1. Central Firebase Feature Config defaults
        val config = Sawari.com.model.SawariFeatureConfig()
        assertTrue(config.liveTripShareEnabled)
        assertTrue(config.scheduledRidesEnabled)
        assertTrue(config.parcelDeliveryEnabled)
        assertTrue(config.rentalsOutstationEnabled)
        assertTrue(config.captainDemandAlertsEnabled)
        assertTrue(config.rideReceiptsEnabled)
        assertTrue(config.activeRentalPackages.size >= 3)
        assertTrue(config.activeOutstationRoutes.size >= 4)
        assertTrue(config.activeDemandHotspots.size >= 4)

        // 2. Parcel delivery fare calculation (direct Base ₹25 + Total km × ₹6/km)
        // 2 km -> 25 + 2*6 = 37
        assertEquals(37L, Sawari.com.model.calculateParcelDeliveryFareInr(distanceKm = 2.0, weightKg = 2))
        // 6 km -> 25 + 6*6 = 61
        assertEquals(61L, Sawari.com.model.calculateParcelDeliveryFareInr(distanceKm = 6.0, weightKg = 5))
        // 6 km, 8 kg -> direct Base + Per-km (no hidden weight surcharge) = 61
        assertEquals(61L, Sawari.com.model.calculateParcelDeliveryFareInr(distanceKm = 6.0, weightKg = 8))

        // 3. Captain Daily Earnings Goal tracker
        val startOfToday = 1_760_000_000_000L
        val rides = listOf(
            SawariRide(
                id = "r1",
                status = RideStatus.COMPLETED.wireValue,
                fareInr = 120L,
                captainEarningInr = 118L,
                tipInr = 20L,
                updatedAt = startOfToday + 3_600_000L
            ),
            SawariRide(
                id = "r2",
                status = RideStatus.COMPLETED.wireValue,
                fareInr = 300L,
                captainEarningInr = 300L,
                tipInr = 0L,
                updatedAt = startOfToday + 7_200_000L
            ),
            // Yesterday's ride must NOT be counted in today's goal
            SawariRide(
                id = "r_old",
                status = RideStatus.COMPLETED.wireValue,
                fareInr = 500L,
                captainEarningInr = 500L,
                updatedAt = startOfToday - 3_600_000L
            )
        )
        val progress = Sawari.com.model.computeCaptainDailyGoalProgress(
            captainRides = rides,
            goalInr = 500L,
            startOfTodayMillis = startOfToday
        )
        assertEquals(438L, progress.todayEarningsInr)
        assertEquals(2, progress.todayCompletedRides)
        assertEquals(62L, progress.remainingInr)
        assertFalse(progress.isGoalReached)

        val reached = Sawari.com.model.computeCaptainDailyGoalProgress(
            captainRides = rides,
            goalInr = 400L,
            startOfTodayMillis = startOfToday
        )
        assertTrue(reached.isGoalReached)
        assertEquals(0L, reached.remainingInr)

        // 4. Live Demand Hotspots ranking merges live open dispatches cleanly
        val station = config.activeDemandHotspots.first { it.id == "hs_station" }
        val openRequests = listOf(
            DispatchRequest(id = "d1", pickupLat = station.lat + 0.001, pickupLng = station.lng),
            DispatchRequest(id = "d2", pickupLat = station.lat - 0.001, pickupLng = station.lng),
            DispatchRequest(id = "d3", pickupLat = station.lat, pickupLng = station.lng + 0.001)
        )
        val rankedHotspots = Sawari.com.model.rankLiveDemandHotspots(
            hotspots = config.activeDemandHotspots,
            openRequests = openRequests
        )
        assertEquals("hs_station", rankedHotspots.first().config.id)
        assertEquals("SURGE", rankedHotspots.first().demandBadge)
        assertEquals(3, rankedHotspots.first().liveOpenRequestsNearby)

        // 5. WhatsApp Live Ride Share message & Ride Receipt text formatting
        val sampleRide = SawariRide(
            id = "ride_test_9911",
            passengerName = "Rahul",
            captainName = "Amit Kumar",
            captainPhone = "9876543210",
            captainVehicleNumber = "UP20AB4321",
            vehicleType = VehicleType.AUTO.name,
            pickupAddress = "Shakti Chowk, Bijnor",
            dropAddress = "Bijnor Railway Station",
            pickupLat = 29.3761,
            pickupLng = 78.1362,
            distanceKm = 4.2,
            fareInr = 65L,
            originalFareInr = 65L,
            cashToPay = 65L,
            status = RideStatus.ONGOING.wireValue,
            createdAt = startOfToday + 1000L
        )
        val shareText = Sawari.com.util.buildLiveRideShareMessage(sampleRide, 29.3750, 78.1350)
        assertTrue(shareText.contains("Amit Kumar"))
        assertTrue(shareText.contains("UP20AB4321"))
        assertTrue(shareText.contains("https://maps.google.com/?q=29.375,78.135"))
        assertTrue(shareText.contains("Bijnor Railway Station"))

        val receiptText = Sawari.com.util.buildRideReceiptText(sampleRide)
        assertTrue(receiptText.contains("SAWARI RIDE RECEIPT"))
        assertTrue(receiptText.contains("₹65"))
        assertTrue(receiptText.contains("Amit Kumar"))
    }

    @Test
    fun bookingUxUpdates_comprehensiveOutstationRoutesCustomParcelWeightAndDropAddressWorkAccurately() {
        // 1. Default Outstation dropdown provides comprehensive list (20+ destinations sorted by distance)
        val defaults = Sawari.com.model.SawariFeatureConfig()
        assertTrue(defaults.activeOutstationRoutes.size >= 20)
        assertTrue(defaults.activeOutstationRoutes.any { it.destinationCity == "Meerut" })
        assertTrue(defaults.activeOutstationRoutes.any { it.destinationCity == "Dehradun" })
        assertTrue(defaults.activeOutstationRoutes.any { it.destinationCity.contains("New Delhi") })
        assertEquals(
            defaults.activeOutstationRoutes.map { it.distanceKm }.sorted(),
            defaults.activeOutstationRoutes.map { it.distanceKm }
        )

        // 2. Firebase partial config merges cleanly: custom fare overrides default, inactive city stays hidden, rest remain
        val firebasePartial = Sawari.com.model.SawariFeatureConfig(
            outstationRoutes = listOf(
                Sawari.com.model.OutstationRouteConfig(
                    id = "out_meerut",
                    destinationCity = "Meerut",
                    distanceKm = 75,
                    oneWayFareInr = 1099L,
                    roundTripFareInr = 1899L,
                    isActive = true
                ),
                Sawari.com.model.OutstationRouteConfig(
                    id = "out_agra",
                    destinationCity = "Agra",
                    distanceKm = 295,
                    oneWayFareInr = 3799L,
                    roundTripFareInr = 6299L,
                    isActive = false
                )
            )
        )
        val merged = firebasePartial.activeOutstationRoutes
        assertEquals(1099L, merged.first { it.destinationCity == "Meerut" }.oneWayFareInr)
        assertFalse(merged.any { it.destinationCity == "Agra" })
        assertTrue(merged.any { it.destinationCity == "Haridwar" })
        assertTrue(merged.size >= 19)

        // 3. Direct Base + (Total km × Per-km) calculation regardless of parcel weight inside tier
        // 4 km, default Bike (Base ₹25 + 4 × ₹6 = 49)
        assertEquals(49L, Sawari.com.model.calculateParcelDeliveryFareInr(distanceKm = 4.0, weightKg = 7))
        assertEquals(49L, Sawari.com.model.calculateParcelDeliveryFareInr(distanceKm = 4.0, weightKg = 28))
        // Exact real-world check: 17.3 km, Base ₹25 + ₹8/km, 30 kg -> 25 + 138.4 = 163.4 -> ₹164
        assertEquals(
            164L,
            Sawari.com.model.calculateParcelDeliveryFareInr(
                distanceKm = 17.3,
                weightGrams = 30_000L,
                vehicleType = Sawari.com.model.ParcelVehicleType.BIKE,
                baseFareInr = 25L,
                perKmInr = 8L
            )
        )

        // 4. RentalOutstationBooking persists both pickupAddress and dropAddress
        val booking = Sawari.com.model.RentalOutstationBooking(
            id = "rent_ux_1",
            pickupAddress = "Shakti Chowk, Bijnor",
            dropAddress = "Meerut Cantt Railway Station",
            destinationCity = "Meerut"
        )
        assertEquals("Shakti Chowk, Bijnor", booking.pickupAddress)
        assertEquals("Meerut Cantt Railway Station", booking.dropAddress)
    }

    @Test
    fun parcelUnlimitedGramsVehicles_hourlyDistinctRates_andDynamicManualOutstationFaresWorkAccurately() {
        // 1. Parcel weight parsing & formatting starting from 1 gram with NO upper limit
        assertEquals(1L, Sawari.com.model.parseParcelWeightToGrams("1", Sawari.com.model.ParcelWeightUnit.GRAMS))
        assertEquals(250L, Sawari.com.model.parseParcelWeightToGrams("250", Sawari.com.model.ParcelWeightUnit.GRAMS))
        assertEquals(1_500L, Sawari.com.model.parseParcelWeightToGrams("1.5", Sawari.com.model.ParcelWeightUnit.KILOGRAMS))
        assertEquals(5_000_000L, Sawari.com.model.parseParcelWeightToGrams("5000", Sawari.com.model.ParcelWeightUnit.KILOGRAMS))
        assertEquals(null, Sawari.com.model.parseParcelWeightToGrams("0", Sawari.com.model.ParcelWeightUnit.GRAMS))
        assertEquals("250 g", Sawari.com.model.formatParcelWeightLabel(250L))
        assertEquals("1.5 kg", Sawari.com.model.formatParcelWeightLabel(1_500L))
        assertEquals("5000 kg", Sawari.com.model.formatParcelWeightLabel(5_000_000L))

        // 2. Parcel vehicle pricing: strictly progressive Bike < E-Ricksha < Mini-Truck using direct Base + (km × Per-km)
        val bikeLight = Sawari.com.model.calculateParcelDeliveryFareInr(4.0, 250L, Sawari.com.model.ParcelVehicleType.BIKE)
        val erickLight = Sawari.com.model.calculateParcelDeliveryFareInr(4.0, 250L, Sawari.com.model.ParcelVehicleType.E_RICKSHAW)
        val truckLight = Sawari.com.model.calculateParcelDeliveryFareInr(4.0, 250L, Sawari.com.model.ParcelVehicleType.MINI_TRUCK)
        assertTrue(bikeLight < erickLight && erickLight < truckLight)
        // 500 kg by Mini-Truck (4 km) -> direct Base ₹200 + 4 × ₹18 = ₹272
        assertEquals(
            272L,
            Sawari.com.model.calculateParcelDeliveryFareInr(4.0, 500_000L, Sawari.com.model.ParcelVehicleType.MINI_TRUCK)
        )

        // 3. Hourly Rental distinct rates for E-Ricksha, Auto, and Car
        val twoHrPkg = Sawari.com.model.defaultRentalPackages().first()
        val erickRental = Sawari.com.model.calculateHourlyRentalQuote(twoHrPkg, VehicleType.E_RICKSHAW)
        val autoRental = Sawari.com.model.calculateHourlyRentalQuote(twoHrPkg, VehicleType.AUTO)
        val carRental = Sawari.com.model.calculateHourlyRentalQuote(twoHrPkg, VehicleType.MINI_CAB)
        assertTrue(erickRental.packageFareInr < autoRental.packageFareInr)
        assertTrue(autoRental.packageFareInr < carRental.packageFareInr)
        assertTrue(erickRental.extraKmRateInr < autoRental.extraKmRateInr)
        assertTrue(autoRental.extraKmRateInr < carRental.extraKmRateInr)
        assertTrue(erickRental.extraHourRateInr < autoRental.extraHourRateInr)
        assertTrue(autoRental.extraHourRateInr < carRental.extraHourRateInr)

        // 4. Dynamic Outstation fare for manual drop location without dropdown selection
        val routes = Sawari.com.model.defaultOutstationRoutes()
        // Known city typed manually ("Nainital Mall Road") -> 165 km Car One-Way
        val nainitalQuote = Sawari.com.model.calculateDynamicOutstationQuote(
            selectedRoute = null,
            manualDropAddress = "Nainital Mall Road",
            manualDistanceKm = 60,
            availableRoutes = routes,
            vehicleType = VehicleType.MINI_CAB,
            isRoundTrip = false
        )
        assertTrue(nainitalQuote != null)
        assertEquals("Nainital", nainitalQuote!!.destinationLabel)
        assertEquals(165, nainitalQuote.oneWayDistanceKm)
        assertFalse(nainitalQuote.isCustomManualEstimate)
        assertTrue(nainitalQuote.fareInr > 2500L)

        // Unlisted manual drop address ("Shivalik Farmhouse, Highway 74") -> uses custom distance dynamically & activates confirmation
        val customQuote = Sawari.com.model.calculateDynamicOutstationQuote(
            selectedRoute = null,
            manualDropAddress = "Shivalik Farmhouse, Highway 74",
            manualDistanceKm = 85,
            availableRoutes = routes,
            vehicleType = VehicleType.AUTO,
            isRoundTrip = true
        )
        assertTrue(customQuote != null)
        assertEquals("Shivalik Farmhouse", customQuote!!.destinationLabel)
        assertEquals(85, customQuote.oneWayDistanceKm)
        assertEquals(170, customQuote.billableDistanceKm)
        assertTrue(customQuote.isCustomManualEstimate)
        assertTrue(customQuote.fareInr >= 1800L)
    }

    @Test
    fun parcelAutoDistance_dimensions_tieredVehicles_andProgressivePricingWorkAccurately() {
        // 1. Automatic fallback distance calculation between Bijnor towns & local streets
        val bijnorToNajibabad = BijnorGeoFence.estimateParcelDistanceFallbackKm("Shakti Chowk, Bijnor", "Najibabad Bus Stand")
        assertTrue(bijnorToNajibabad >= 30.0)
        val localStreetDist = BijnorGeoFence.estimateParcelDistanceFallbackKm("Mohalla Khatriyan Gate 2", "Subhash Nagar Main Market")
        assertTrue(localStreetDist in 1.5..6.5)

        // 2. Dimension parsing & formatting for both centimeters and inches
        val bikeMaxCm = Sawari.com.model.parseParcelDimensions("45", "35", "35", Sawari.com.model.ParcelDimensionUnit.CM)!!
        assertEquals("45 × 35 × 35 cm", bikeMaxCm.formatLabel())
        val bikeMaxIn = Sawari.com.model.parseParcelDimensions("18", "14", "14", Sawari.com.model.ParcelDimensionUnit.INCHES)!!
        assertEquals("18 × 14 × 14 in", bikeMaxIn.formatLabel())
        assertEquals(null, Sawari.com.model.parseParcelDimensions("0", "20", "20", Sawari.com.model.ParcelDimensionUnit.CM))

        // 3. Tier 1: Bike ONLY when weight <= 40 kg AND dimensions <= 45x35x35 cm (or 18x14x14 in), orientation-agnostic
        val bikeRotatedCm = Sawari.com.model.parseParcelDimensions("35", "45", "35", Sawari.com.model.ParcelDimensionUnit.CM)!!
        assertEquals(
            Sawari.com.model.ParcelVehicleType.BIKE,
            Sawari.com.model.resolveParcelVehicleTier(40_000L, bikeRotatedCm).eligibleVehicle
        )
        assertEquals(
            Sawari.com.model.ParcelVehicleType.BIKE,
            Sawari.com.model.resolveParcelVehicleTier(40_000L, bikeMaxIn).eligibleVehicle
        )

        // 4. Tier 2: E-Ricksha ONLY when exceeding Bike weight (>40 kg) OR Bike dimensions, up to 120 kg & 100x90x90 cm (39x35x35 in)
        assertEquals(
            Sawari.com.model.ParcelVehicleType.E_RICKSHAW,
            Sawari.com.model.resolveParcelVehicleTier(40_100L, bikeMaxCm).eligibleVehicle
        )
        val overBikeDimCm = Sawari.com.model.parseParcelDimensions("46", "35", "35", Sawari.com.model.ParcelDimensionUnit.CM)!!
        assertEquals(
            Sawari.com.model.ParcelVehicleType.E_RICKSHAW,
            Sawari.com.model.resolveParcelVehicleTier(5_000L, overBikeDimCm).eligibleVehicle
        )
        val overBikeDimIn = Sawari.com.model.parseParcelDimensions("19", "14", "14", Sawari.com.model.ParcelDimensionUnit.INCHES)!!
        assertEquals(
            Sawari.com.model.ParcelVehicleType.E_RICKSHAW,
            Sawari.com.model.resolveParcelVehicleTier(2_000L, overBikeDimIn).eligibleVehicle
        )
        val erickMaxCm = Sawari.com.model.parseParcelDimensions("100", "90", "90", Sawari.com.model.ParcelDimensionUnit.CM)!!
        assertEquals(
            Sawari.com.model.ParcelVehicleType.E_RICKSHAW,
            Sawari.com.model.resolveParcelVehicleTier(120_000L, erickMaxCm).eligibleVehicle
        )
        val erickMaxIn = Sawari.com.model.parseParcelDimensions("39", "35", "35", Sawari.com.model.ParcelDimensionUnit.INCHES)!!
        assertEquals(
            Sawari.com.model.ParcelVehicleType.E_RICKSHAW,
            Sawari.com.model.resolveParcelVehicleTier(120_000L, erickMaxIn).eligibleVehicle
        )

        // 5. Tier 3: Mini-Truck ONLY when exceeding E-Ricksha weight (>120 kg) OR dimensions (>100x90x90 cm / >39x35x35 in)
        assertEquals(
            Sawari.com.model.ParcelVehicleType.MINI_TRUCK,
            Sawari.com.model.resolveParcelVehicleTier(120_100L, bikeMaxCm).eligibleVehicle
        )
        val overErickDimCm = Sawari.com.model.parseParcelDimensions("101", "90", "90", Sawari.com.model.ParcelDimensionUnit.CM)!!
        assertEquals(
            Sawari.com.model.ParcelVehicleType.MINI_TRUCK,
            Sawari.com.model.resolveParcelVehicleTier(10_000L, overErickDimCm).eligibleVehicle
        )
        val overErickDimIn = Sawari.com.model.parseParcelDimensions("40", "35", "35", Sawari.com.model.ParcelDimensionUnit.INCHES)!!
        assertEquals(
            Sawari.com.model.ParcelVehicleType.MINI_TRUCK,
            Sawari.com.model.resolveParcelVehicleTier(10_000L, overErickDimIn).eligibleVehicle
        )

        // 6. Strictly progressive pricing: Bike < E-Ricksha < Mini-Truck across all distances & weights
        val distances = listOf(2.0, 10.0, 30.0)
        val weights = listOf(250L, 40_000L, 120_000L, 500_000L)
        distances.forEach { km ->
            weights.forEach { grams ->
                val bike = Sawari.com.model.calculateParcelDeliveryFareInr(km, grams, Sawari.com.model.ParcelVehicleType.BIKE)
                val erick = Sawari.com.model.calculateParcelDeliveryFareInr(km, grams, Sawari.com.model.ParcelVehicleType.E_RICKSHAW)
                val truck = Sawari.com.model.calculateParcelDeliveryFareInr(km, grams, Sawari.com.model.ParcelVehicleType.MINI_TRUCK)
                assertTrue("Expected Bike ($bike) < E-Ricksha ($erick) at $km km, $grams g", bike < erick)
                assertTrue("Expected E-Ricksha ($erick) < Mini-Truck ($truck) at $km km, $grams g", erick < truck)
            }
        }
        // Monotonic across tier transitions
        assertTrue(
            Sawari.com.model.calculateParcelDeliveryFareInr(8.0, 40_000L, Sawari.com.model.ParcelVehicleType.BIKE) <
                Sawari.com.model.calculateParcelDeliveryFareInr(8.0, 41_000L, Sawari.com.model.ParcelVehicleType.E_RICKSHAW)
        )
        assertTrue(
            Sawari.com.model.calculateParcelDeliveryFareInr(8.0, 120_000L, Sawari.com.model.ParcelVehicleType.E_RICKSHAW) <
                Sawari.com.model.calculateParcelDeliveryFareInr(8.0, 121_000L, Sawari.com.model.ParcelVehicleType.MINI_TRUCK)
        )
    }

    @Test
    fun parcelFeatureSettingsSync_appliesAdminRatesWeightsDimensionsAndAvailabilityDynamically() {
        // 1. Nested Firebase featureSettings/parcelVehicles payload from Admin Panel
        val adminNestedFeatureMap: Map<String, Any?> = mapOf(
            "parcelVehicles" to mapOf(
                "bike" to mapOf(
                    "enabled" to true,
                    "baseFareInr" to 35L,
                    "perKmInr" to 8L,
                    "maxWeightKg" to 25.0,
                    "maxLengthCm" to 40.0,
                    "maxWidthCm" to 30.0,
                    "maxHeightCm" to 30.0,
                    "maxLengthIn" to 15.0,
                    "maxWidthIn" to 12.0,
                    "maxHeightIn" to 12.0
                ),
                "eRickshaw" to mapOf(
                    "enabled" to true,
                    "baseFareInr" to 85L,
                    "perKmInr" to 14L,
                    "maxWeightKg" to 90.0,
                    "maxLengthCm" to 85.0,
                    "maxWidthCm" to 75.0,
                    "maxHeightCm" to 75.0,
                    "maxLengthIn" to 33.0,
                    "maxWidthIn" to 29.0,
                    "maxHeightIn" to 29.0
                ),
                "miniTruck" to mapOf(
                    "enabled" to true,
                    "baseFareInr" to 240L,
                    "perKmInr" to 22L,
                    "maxWeightKg" to 600.0,
                    "maxLengthCm" to 220.0,
                    "maxWidthCm" to 150.0,
                    "maxHeightCm" to 150.0,
                    "maxLengthIn" to 86.0,
                    "maxWidthIn" to 59.0,
                    "maxHeightIn" to 59.0
                )
            )
        )
        val synced = Sawari.com.model.resolveParcelSettingsFromMaps(listOf(adminNestedFeatureMap))

        // Verify parsed Admin rates & limits
        assertEquals(35L, synced.bike.baseFareInr)
        assertEquals(8L, synced.bike.perKmInr)
        assertEquals(25.0, synced.bike.maxWeightKg, 0.001)
        assertEquals(85L, synced.eRickshaw.baseFareInr)
        assertEquals(14L, synced.eRickshaw.perKmInr)
        assertEquals(90.0, synced.eRickshaw.maxWeightKg, 0.001)
        assertEquals(240L, synced.miniTruck.baseFareInr)
        assertEquals(22L, synced.miniTruck.perKmInr)
        assertEquals(600.0, synced.miniTruck.maxWeightKg, 0.001)

        // Verify Admin base fares & per-km rates apply directly (6 km -> Base + 6 × Per-km)
        // Bike: 35 + 6*8 = 83 | E-Ricksha: 85 + 6*14 = 169 | Mini-Truck: 240 + 6*22 = 372
        assertEquals(83L, Sawari.com.model.calculateParcelDeliveryFareInr(6.0, 2_000L, Sawari.com.model.ParcelVehicleType.BIKE, synced))
        assertEquals(169L, Sawari.com.model.calculateParcelDeliveryFareInr(6.0, 2_000L, Sawari.com.model.ParcelVehicleType.E_RICKSHAW, synced))
        assertEquals(372L, Sawari.com.model.calculateParcelDeliveryFareInr(6.0, 2_000L, Sawari.com.model.ParcelVehicleType.MINI_TRUCK, synced))

        // Verify dynamic Admin thresholds immediately shift vehicle tiers (cm & in & weight)
        val cm30 = Sawari.com.model.parseParcelDimensions("40", "30", "30", Sawari.com.model.ParcelDimensionUnit.CM)!!
        assertEquals(Sawari.com.model.ParcelVehicleType.BIKE, Sawari.com.model.resolveParcelVehicleTier(25_000L, cm30, synced).eligibleVehicle)
        // 26 kg exceeds Admin Bike 25 kg cap -> upgrades to E-Ricksha
        assertEquals(Sawari.com.model.ParcelVehicleType.E_RICKSHAW, Sawari.com.model.resolveParcelVehicleTier(26_000L, cm30, synced).eligibleVehicle)
        // 16x10x10 in exceeds Admin Bike 15 in cap -> upgrades to E-Ricksha
        val in16 = Sawari.com.model.parseParcelDimensions("16", "10", "10", Sawari.com.model.ParcelDimensionUnit.INCHES)!!
        assertEquals(Sawari.com.model.ParcelVehicleType.E_RICKSHAW, Sawari.com.model.resolveParcelVehicleTier(5_000L, in16, synced).eligibleVehicle)
        // 34x25x25 in exceeds Admin E-Ricksha 33 in cap -> upgrades to Mini-Truck
        val in34 = Sawari.com.model.parseParcelDimensions("34", "25", "25", Sawari.com.model.ParcelDimensionUnit.INCHES)!!
        assertEquals(Sawari.com.model.ParcelVehicleType.MINI_TRUCK, Sawari.com.model.resolveParcelVehicleTier(10_000L, in34, synced).eligibleVehicle)
        // 650 kg exceeds Admin Mini-Truck 600 kg cap -> unavailable (null)
        assertEquals(null, Sawari.com.model.resolveParcelVehicleTier(650_000L, cm30, synced).eligibleVehicle)

        // 2. Flat keys & vehicle disablement from Admin Panel
        val flatAdminMap: Map<String, Any?> = mapOf(
            "parcelBikeEnabled" to false,
            "parcelERickshaBaseFareInr" to 95L,
            "parcelERickshaPerKmInr" to 15L,
            "parcelERickshaMaxWeightKg" to 110.0,
            "parcelMiniTruckBaseFareInr" to 260L,
            "parcelMiniTruckPerKmInr" to 25L
        )
        val flatSynced = Sawari.com.model.resolveParcelSettingsFromMaps(listOf(flatAdminMap))
        assertFalse(flatSynced.bike.enabled)
        assertEquals(95L, flatSynced.eRickshaw.baseFareInr)
        assertEquals(15L, flatSynced.eRickshaw.perKmInr)
        assertEquals(260L, flatSynced.miniTruck.baseFareInr)
        // With Bike disabled by Admin, even a 1 kg small parcel cascades directly to E-Ricksha
        assertEquals(
            Sawari.com.model.ParcelVehicleType.E_RICKSHAW,
            Sawari.com.model.resolveParcelVehicleTier(1_000L, cm30, flatSynced).eligibleVehicle
        )
    }

    @Test
    fun incomingParcelDispatch_matchesEligibleCaptainsAndExcludesRejectedOrClaimedOrders() {
        val bikeCaptain = SawariCaptain(userId = "cap_bike", vehicleType = VehicleType.BIKE.name, onlineActive = true)
        val eRickCaptain = SawariCaptain(userId = "cap_erick", vehicleType = VehicleType.E_RICKSHAW.name, onlineActive = true)
        val miniTruckCaptain = SawariCaptain(userId = "cap_truck", vehicleType = VehicleType.MINI_TRUCK.name, onlineActive = true)
        val autoCaptain = SawariCaptain(userId = "cap_auto", vehicleType = VehicleType.AUTO.name, onlineActive = true)
        val carCaptain = SawariCaptain(userId = "cap_car", vehicleType = VehicleType.MINI_CAB.name, onlineActive = true)

        val bikeParcel = Sawari.com.model.ParcelDeliveryOrder(
            id = "p_bike",
            vehicleType = Sawari.com.model.ParcelVehicleType.BIKE.wireValue,
            status = Sawari.com.model.ServiceBookingStatus.OPEN.wireValue,
            createdAt = 200L
        )
        val erickParcel = Sawari.com.model.ParcelDeliveryOrder(
            id = "p_erick",
            vehicleType = Sawari.com.model.ParcelVehicleType.E_RICKSHAW.wireValue,
            status = Sawari.com.model.ServiceBookingStatus.OPEN.wireValue,
            createdAt = 300L
        )
        val truckParcel = Sawari.com.model.ParcelDeliveryOrder(
            id = "p_truck",
            vehicleType = Sawari.com.model.ParcelVehicleType.MINI_TRUCK.wireValue,
            status = Sawari.com.model.ServiceBookingStatus.OPEN.wireValue,
            createdAt = 400L
        )
        val rejectedByBike = bikeParcel.copy(id = "p_rejected", rejectedBy = listOf("cap_bike"), createdAt = 500L)
        val alreadyAccepted = bikeParcel.copy(
            id = "p_claimed",
            status = Sawari.com.model.ServiceBookingStatus.ACCEPTED.wireValue,
            captainUid = "cap_other",
            createdAt = 600L
        )

        val allOrders = listOf(bikeParcel, erickParcel, truckParcel, rejectedByBike, alreadyAccepted)

        // Strict 1-to-1 matching:
        // Bike parcel -> ONLY Bike Captain (excluding rejected/claimed)
        assertEquals(listOf("p_bike"), Sawari.com.model.filterIncomingParcelsForCaptain(allOrders, bikeCaptain).map { it.id })
        // E-Ricksha parcel -> ONLY E-Ricksha Captain (never Bike or Mini-Truck)
        assertEquals(listOf("p_erick"), Sawari.com.model.filterIncomingParcelsForCaptain(allOrders, eRickCaptain).map { it.id })
        // Mini-Truck parcel -> ONLY Mini-Truck Captain (never Bike or E-Ricksha)
        assertEquals(listOf("p_truck"), Sawari.com.model.filterIncomingParcelsForCaptain(allOrders, miniTruckCaptain).map { it.id })
        // Auto & Car Captains do NOT receive Bike / E-Ricksha / Mini-Truck parcels
        assertTrue(Sawari.com.model.filterIncomingParcelsForCaptain(allOrders, autoCaptain).isEmpty())
        assertTrue(Sawari.com.model.filterIncomingParcelsForCaptain(allOrders, carCaptain).isEmpty())

        // Visible Parcels tab filtering also enforces strict 1-to-1 matching
        assertEquals(listOf("p_erick"), Sawari.com.model.filterVisibleParcelsForCaptain(allOrders, eRickCaptain).map { it.id })
        assertEquals(listOf("p_truck"), Sawari.com.model.filterVisibleParcelsForCaptain(allOrders, miniTruckCaptain).map { it.id })

        // Rentals/Outstation tab filtering also matches Captain vehicle strictly
        val carRental = Sawari.com.model.RentalOutstationBooking(
            id = "r_car",
            vehicleType = VehicleType.MINI_CAB.name,
            status = Sawari.com.model.ServiceBookingStatus.OPEN.wireValue
        )
        val erickRental = Sawari.com.model.RentalOutstationBooking(
            id = "r_erick",
            vehicleType = VehicleType.E_RICKSHAW.name,
            status = Sawari.com.model.ServiceBookingStatus.OPEN.wireValue
        )
        assertEquals(listOf("r_erick"), Sawari.com.model.filterVisibleRentalsForCaptain(listOf(carRental, erickRental), eRickCaptain).map { it.id })
        assertEquals(listOf("r_car"), Sawari.com.model.filterVisibleRentalsForCaptain(listOf(carRental, erickRental), carCaptain).map { it.id })
    }

    @Test
    fun parcelCashSettlement_deductsBaseFareFromCaptainWalletAndLeavesPerKmEarning() {
        // User's exact 17.3 km Bike scenario: Base ₹25 + 17.3 km × ₹8/km = ceil(163.4) = ₹164
        val adminSettings = Sawari.com.model.ParcelSettingsConfig(
            bike = Sawari.com.model.defaultParcelBikeConfig().copy(baseFareInr = 25L, perKmInr = 8L),
            eRickshaw = Sawari.com.model.defaultParcelERickshawConfig().copy(baseFareInr = 70L, perKmInr = 12L),
            miniTruck = Sawari.com.model.defaultParcelMiniTruckConfig().copy(baseFareInr = 200L, perKmInr = 20L)
        )
        val totalFare = Sawari.com.model.calculateParcelDeliveryFareInr(
            distanceKm = 17.3,
            weightGrams = 30_000L,
            vehicleType = Sawari.com.model.ParcelVehicleType.BIKE,
            parcelSettings = adminSettings
        )
        assertEquals(164L, totalFare)

        val settlement = Sawari.com.model.calculateParcelCashSettlement(
            totalFareInr = totalFare,
            baseFareInr = adminSettings.bike.baseFareInr
        )
        assertEquals(164L, settlement.totalCashCollectedInr)
        assertEquals(25L, settlement.platformBaseFareDebitInr)
        assertEquals(-25L, settlement.captainNetWalletDeltaInr)
        assertEquals(139L, settlement.captainPerKmEarningInr)

        // Legacy parcel order without stored baseFareInr falls back to live Admin tier base fare
        val legacyERickParcel = Sawari.com.model.ParcelDeliveryOrder(
            id = "p_legacy_erick",
            vehicleType = Sawari.com.model.ParcelVehicleType.E_RICKSHAW.wireValue,
            fareInr = 190L,
            baseFareInr = 0L
        )
        assertEquals(70L, legacyERickParcel.effectiveBaseFareInr(adminSettings))
        assertEquals(120L, legacyERickParcel.effectiveCaptainEarningInr(adminSettings))

        // Stored booking-time baseFareInr takes precedence over later Admin config edits
        val lockedTruckParcel = Sawari.com.model.ParcelDeliveryOrder(
            id = "p_locked_truck",
            vehicleType = Sawari.com.model.ParcelVehicleType.MINI_TRUCK.wireValue,
            fareInr = 450L,
            baseFareInr = 180L
        )
        assertEquals(180L, lockedTruckParcel.effectiveBaseFareInr(adminSettings))
        assertEquals(270L, lockedTruckParcel.effectiveCaptainEarningInr(adminSettings))

        // Safety clamp: wallet deduction never exceeds total cash collected
        val clamped = Sawari.com.model.calculateParcelCashSettlement(totalFareInr = 20L, baseFareInr = 50L)
        assertEquals(20L, clamped.platformBaseFareDebitInr)
        assertEquals(-20L, clamped.captainNetWalletDeltaInr)
        assertEquals(0L, clamped.captainPerKmEarningInr)
    }

    @Test
    fun formatIndianDialNumber_normalizesIndianMobileNumbersWithoutParentheses() {
        assertEquals("+919760900125", Sawari.com.model.formatIndianDialNumber("9760900125"))
        assertEquals("+919760900125", Sawari.com.model.formatIndianDialNumber("(976) 090-0125"))
        assertEquals("+919760900125", Sawari.com.model.formatIndianDialNumber("09760900125"))
        assertEquals("+919760900125", Sawari.com.model.formatIndianDialNumber("919760900125"))
        assertEquals("+919760900125", Sawari.com.model.formatIndianDialNumber("+91 97609-00125"))
        assertEquals("112", Sawari.com.model.formatIndianDialNumber("112"))
        assertEquals("", Sawari.com.model.formatIndianDialNumber("   "))
    }

    @Test
    fun captainActiveOrderLock_locksAcrossAllServiceTypesAndIgnoresCompletedOrOpen() {
        val capUid = "cap_101"
        val openParcel = Sawari.com.model.ParcelDeliveryOrder(
            id = "p_open",
            status = Sawari.com.model.ServiceBookingStatus.OPEN.wireValue,
            captainUid = "",
            fareInr = 164L
        )
        val deliveredParcel = Sawari.com.model.ParcelDeliveryOrder(
            id = "p_done",
            status = Sawari.com.model.ServiceBookingStatus.DELIVERED.wireValue,
            captainUid = capUid,
            fareInr = 164L
        )
        val completedRide = SawariRide(
            id = "r_done",
            captainUid = capUid,
            status = RideStatus.COMPLETED.wireValue
        )

        // No active order -> unlocked
        assertEquals(
            null,
            Sawari.com.model.resolveCaptainActiveOrderLock(
                captainUid = capUid,
                rides = listOf(completedRide),
                parcels = listOf(openParcel, deliveredParcel),
                scheduledRides = emptyList(),
                rentals = emptyList()
            )
        )

        // Active accepted/picked_up parcel -> locks to PARCEL (tab 1)
        val activeParcel = Sawari.com.model.ParcelDeliveryOrder(
            id = "p_active",
            status = Sawari.com.model.ServiceBookingStatus.PICKED_UP.wireValue,
            captainUid = capUid,
            fareInr = 313L,
            pickupAddress = "Bijnor Bus Stand",
            dropAddress = "Chandpur"
        )
        val parcelLock = Sawari.com.model.resolveCaptainActiveOrderLock(
            captainUid = capUid,
            rides = listOf(completedRide),
            parcels = listOf(openParcel, activeParcel),
            scheduledRides = emptyList(),
            rentals = emptyList()
        )
        assertEquals(Sawari.com.model.CaptainActiveOrderKind.PARCEL, parcelLock?.kind)
        assertEquals("p_active", parcelLock?.orderId)
        assertEquals(1, parcelLock?.kind?.serviceTabIndex)

        // Active scheduled ride -> locks to SCHEDULED_RIDE (tab 0)
        val activeScheduled = Sawari.com.model.ScheduledRideBooking(
            id = "s_active",
            status = Sawari.com.model.ServiceBookingStatus.ACCEPTED.wireValue,
            assignedCaptainUid = capUid,
            estimatedFareInr = 250L
        )
        val schedLock = Sawari.com.model.resolveCaptainActiveOrderLock(
            captainUid = capUid,
            rides = emptyList(),
            parcels = listOf(openParcel),
            scheduledRides = listOf(activeScheduled),
            rentals = emptyList()
        )
        assertEquals(Sawari.com.model.CaptainActiveOrderKind.SCHEDULED_RIDE, schedLock?.kind)
        assertEquals(0, schedLock?.kind?.serviceTabIndex)

        // Active rental -> locks to RENTAL_OUTSTATION (tab 2)
        val activeRental = Sawari.com.model.RentalOutstationBooking(
            id = "rent_active",
            status = Sawari.com.model.ServiceBookingStatus.ACCEPTED.wireValue,
            captainUid = capUid,
            packageTitle = "2 Hr / 20 km",
            fareInr = 450L
        )
        val rentalLock = Sawari.com.model.resolveCaptainActiveOrderLock(
            captainUid = capUid,
            rides = emptyList(),
            parcels = emptyList(),
            scheduledRides = emptyList(),
            rentals = listOf(activeRental)
        )
        assertEquals(Sawari.com.model.CaptainActiveOrderKind.RENTAL_OUTSTATION, rentalLock?.kind)
        assertEquals(2, rentalLock?.kind?.serviceTabIndex)

        // Active regular ride takes priority -> REGULAR_RIDE (tab null -> Dashboard active ride screen)
        val activeRide = SawariRide(
            id = "ride_live",
            captainUid = capUid,
            status = RideStatus.ACCEPTED.wireValue,
            fareInr = 95L
        )
        val rideLock = Sawari.com.model.resolveCaptainActiveOrderLock(
            captainUid = capUid,
            rides = listOf(activeRide),
            parcels = listOf(activeParcel),
            scheduledRides = listOf(activeScheduled),
            rentals = listOf(activeRental)
        )
        assertEquals(Sawari.com.model.CaptainActiveOrderKind.REGULAR_RIDE, rideLock?.kind)
        assertEquals("ride_live", rideLock?.orderId)
    }

    @Test
    fun captainBatteryProtection_pausesNewOrdersBelow15PercentUnlessCharging() {
        assertEquals(15, Sawari.com.model.MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS)

        // Unplugged below 15% -> blocked
        assertFalse(Sawari.com.model.isCaptainBatteryEligibleForOrders(levelPercent = 14, isCharging = false))
        assertFalse(Sawari.com.model.isCaptainBatteryEligibleForOrders(levelPercent = 5, isCharging = false))
        assertTrue(Sawari.com.model.CaptainBatteryState(levelPercent = 10, isCharging = false).isLowBatteryBlocked)

        // Unplugged at 15% or above -> allowed
        assertTrue(Sawari.com.model.isCaptainBatteryEligibleForOrders(levelPercent = 15, isCharging = false))
        assertTrue(Sawari.com.model.isCaptainBatteryEligibleForOrders(levelPercent = 80, isCharging = false))
        assertFalse(Sawari.com.model.CaptainBatteryState(levelPercent = 15, isCharging = false).isLowBatteryBlocked)

        // Plugged into charger even at 5% -> allowed
        assertTrue(Sawari.com.model.isCaptainBatteryEligibleForOrders(levelPercent = 5, isCharging = true))
        assertTrue(Sawari.com.model.CaptainBatteryState(levelPercent = 5, isCharging = true).canReceiveNewOrders)
    }

    @Test
    fun moreSawariServicesVisibility_respectsIndividualFlagsAndCollapsesContainerWhenAllFalse() {
        // Boolean / Number / String parsing
        assertEquals(true, Sawari.com.model.parseOptionalServiceFlagValue(true))
        assertEquals(false, Sawari.com.model.parseOptionalServiceFlagValue(false))
        assertEquals(false, Sawari.com.model.parseOptionalServiceFlagValue(0L))
        assertEquals(true, Sawari.com.model.parseOptionalServiceFlagValue(1))
        assertEquals(false, Sawari.com.model.parseOptionalServiceFlagValue("false"))
        assertEquals(true, Sawari.com.model.parseOptionalServiceFlagValue("enabled"))
        assertEquals(null, Sawari.com.model.parseOptionalServiceFlagValue(null))

        // Explicit snake_case flag (`schedule_ride_enabled = false`) MUST override auto-seeded camelCase `true`
        assertFalse(
            Sawari.com.model.resolveServiceToggleFlag(
                explicitSnakeCaseValues = listOf(null, false),
                legacyCamelCaseValues = listOf(true),
                default = true
            )
        )
        // Falls back to legacy camelCase when no snake_case flag exists
        assertFalse(
            Sawari.com.model.resolveServiceToggleFlag(
                explicitSnakeCaseValues = listOf(null, null),
                legacyCamelCaseValues = listOf(false),
                default = true
            )
        )
        // Defaults to true when neither exists
        assertTrue(
            Sawari.com.model.resolveServiceToggleFlag(
                explicitSnakeCaseValues = listOf(null),
                legacyCamelCaseValues = listOf(null),
                default = true
            )
        )

        // Individual card visibility & parent container collapse when all three are false
        val onlySchedule = Sawari.com.model.SawariFeatureConfig(
            scheduledRidesEnabled = true,
            parcelDeliveryEnabled = false,
            rentalsOutstationEnabled = false
        )
        assertTrue(onlySchedule.hasAnyMoreSawariServiceEnabled)

        val onlyParcel = Sawari.com.model.SawariFeatureConfig(
            scheduledRidesEnabled = false,
            parcelDeliveryEnabled = true,
            rentalsOutstationEnabled = false
        )
        assertTrue(onlyParcel.hasAnyMoreSawariServiceEnabled)

        val onlyRentals = Sawari.com.model.SawariFeatureConfig(
            scheduledRidesEnabled = false,
            parcelDeliveryEnabled = false,
            rentalsOutstationEnabled = true
        )
        assertTrue(onlyRentals.hasAnyMoreSawariServiceEnabled)

        val allDisabled = Sawari.com.model.SawariFeatureConfig(
            scheduledRidesEnabled = false,
            parcelDeliveryEnabled = false,
            rentalsOutstationEnabled = false
        )
        assertFalse(allDisabled.hasAnyMoreSawariServiceEnabled)
    }

    @Test
    fun deferredWalletPayment_deductsOnlyOnOtpVerificationAndNeverSpamsRefundOnPreOtpCancel() {
        // 1. New deferred ride cancelled BEFORE OTP -> ₹0 refund needed (nothing was deducted at booking)
        assertEquals(
            0L,
            resolvePreOtpCancelWalletRefundInr(
                walletPaidAmountInr = 52L,
                walletDeducted = false,
                walletRefunded = false
            )
        )

        // 2. Legacy pre-deducted ride cancelled BEFORE OTP -> safely refunds full amount once
        assertEquals(
            52L,
            resolvePreOtpCancelWalletRefundInr(
                walletPaidAmountInr = 52L,
                walletDeducted = true,
                walletRefunded = false
            )
        )
        assertEquals(
            0L,
            resolvePreOtpCancelWalletRefundInr(
                walletPaidAmountInr = 52L,
                walletDeducted = true,
                walletRefunded = true
            )
        )

        // 3. OTP verified on deferred full-wallet ride (₹52 fare, ₹52 live wallet balance)
        val fullWalletOtp = resolveOtpWalletDeduction(
            updatedFinalFareInr = 52L,
            plannedWalletPaidAmountInr = 52L,
            useWallet = true,
            alreadyDeducted = false,
            liveUsableWalletBalanceInr = 52L
        )
        assertTrue(fullWalletOtp.shouldDeductNow)
        assertEquals(52L, fullWalletOtp.walletPaidAmountInr)
        assertEquals(0L, fullWalletOtp.cashToPayInr)
        assertTrue(fullWalletOtp.walletDeductedAfterOtp)

        // 4. OTP verified after ₹6 waiting fee added (total ₹58), user has ₹52 wallet -> deducts ₹52, ₹6 cash
        val waitingFeeOtp = resolveOtpWalletDeduction(
            updatedFinalFareInr = 58L,
            plannedWalletPaidAmountInr = 52L,
            useWallet = true,
            alreadyDeducted = false,
            liveUsableWalletBalanceInr = 52L
        )
        assertTrue(waitingFeeOtp.shouldDeductNow)
        assertEquals(52L, waitingFeeOtp.walletPaidAmountInr)
        assertEquals(6L, waitingFeeOtp.cashToPayInr)
        assertTrue(waitingFeeOtp.walletDeductedAfterOtp)

        // 5. User wallet balance dropped to ₹20 before OTP -> deducts only ₹20, remaining ₹32 cash (never negative)
        val reducedBalanceOtp = resolveOtpWalletDeduction(
            updatedFinalFareInr = 52L,
            plannedWalletPaidAmountInr = 52L,
            useWallet = true,
            alreadyDeducted = false,
            liveUsableWalletBalanceInr = 20L
        )
        assertTrue(reducedBalanceOtp.shouldDeductNow)
        assertEquals(20L, reducedBalanceOtp.walletPaidAmountInr)
        assertEquals(32L, reducedBalanceOtp.cashToPayInr)
        assertTrue(reducedBalanceOtp.walletDeductedAfterOtp)

        // 6. Legacy pre-deducted ride -> OTP start must NEVER double-deduct
        val legacyOtp = resolveOtpWalletDeduction(
            updatedFinalFareInr = 58L,
            plannedWalletPaidAmountInr = 52L,
            useWallet = true,
            alreadyDeducted = true,
            liveUsableWalletBalanceInr = 100L
        )
        assertFalse(legacyOtp.shouldDeductNow)
        assertEquals(52L, legacyOtp.walletPaidAmountInr)
        assertEquals(6L, legacyOtp.cashToPayInr)
        assertTrue(legacyOtp.walletDeductedAfterOtp)

        // 7. Cash-only ride -> OTP start does not touch wallet
        val cashOtp = resolveOtpWalletDeduction(
            updatedFinalFareInr = 52L,
            plannedWalletPaidAmountInr = 0L,
            useWallet = false,
            alreadyDeducted = false,
            liveUsableWalletBalanceInr = 100L
        )
        assertFalse(cashOtp.shouldDeductNow)
        assertEquals(0L, cashOtp.walletPaidAmountInr)
        assertEquals(52L, cashOtp.cashToPayInr)
        assertFalse(cashOtp.walletDeductedAfterOtp)
    }

    @Test
    fun parcelPickupAndDropPhotos_areStrictlyMandatoryBeforeStatusChange() {
        // Pickup requires BOTH live photo and 4-digit OTP
        assertNotNull(validateParcelPickupSubmission(enteredOtp = "1234", pickupPhotoBase64 = ""))
        assertNotNull(validateParcelPickupSubmission(enteredOtp = "12", pickupPhotoBase64 = "base64_photo"))
        assertNull(validateParcelPickupSubmission(enteredOtp = "1234", pickupPhotoBase64 = "base64_photo"))

        // Drop requires live photo
        assertNotNull(validateParcelDropSubmission(dropPhotoBase64 = ""))
        assertNotNull(validateParcelDropSubmission(dropPhotoBase64 = "   "))
        assertNull(validateParcelDropSubmission(dropPhotoBase64 = "base64_drop_photo"))
    }

    @Test
    fun sawariRetentionRules_enforcesAllSeven24HourCleanupPoliciesWithoutTouchingPermanentData() {
        val now = 1_800_000_000_000L
        val olderThan24h = now - DATA_RETENTION_24H_MS - 1_000L
        val fresh10h = now - (10L * 3_600_000L)

        // 1. Approved Top-Up Screenshots (only approved + >24h; pending/fresh untouched)
        assertTrue(SawariRetentionRules.shouldClearApprovedTopUpScreenshot("approved", "imgB64", olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldClearApprovedTopUpScreenshot("approved", "imgB64", fresh10h, now))
        assertFalse(SawariRetentionRules.shouldClearApprovedTopUpScreenshot("pending", "imgB64", olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldClearApprovedTopUpScreenshot("approved", "", olderThan24h, now))

        // 2. Captain Duty-On Selfie logs > 24h
        assertTrue(SawariRetentionRules.shouldClearDutyOnSelfie("selfieB64", olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldClearDutyOnSelfie("selfieB64", fresh10h, now))
        assertFalse(SawariRetentionRules.shouldClearDutyOnSelfie("", olderThan24h, now))
        assertTrue(SawariRetentionRules.shouldDeleteDutySelfieLog(matched = false, livenessPassed = true, createdAtMillis = fresh10h, nowMillis = now))
        assertTrue(SawariRetentionRules.shouldDeleteDutySelfieLog(matched = true, livenessPassed = false, createdAtMillis = fresh10h, nowMillis = now))
        assertTrue(SawariRetentionRules.shouldDeleteDutySelfieLog(matched = true, livenessPassed = true, createdAtMillis = olderThan24h, nowMillis = now))
        assertTrue(SawariRetentionRules.shouldDeleteDutySelfieLog(matched = true, livenessPassed = true, createdAtMillis = fresh10h, nowMillis = now, expiresAtMillis = now - 1L))
        assertFalse(SawariRetentionRules.shouldDeleteDutySelfieLog(matched = true, livenessPassed = true, createdAtMillis = fresh10h, nowMillis = now, expiresAtMillis = now + 10_000L))

        // 3. Completed/Cancelled Parcel Pickup & Drop Photos > 24h (keeps order bill!)
        assertTrue(SawariRetentionRules.shouldClearParcelProofPhotos("delivered", "p1", "d1", olderThan24h, now))
        assertTrue(SawariRetentionRules.shouldClearParcelProofPhotos("cancelled", "p1", "", olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldClearParcelProofPhotos("picked_up", "p1", "", olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldClearParcelProofPhotos("delivered", "p1", "d1", fresh10h, now))

        // 4. Cancelled & Expired Ride/Parcel Requests > 24h (never deletes completed rides or paid parcel bills)
        assertTrue(SawariRetentionRules.shouldDeleteExpiredDispatchRequest(olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldDeleteExpiredDispatchRequest(fresh10h, now))
        assertTrue(SawariRetentionRules.shouldDeleteCancelledOrExpiredRide("cancelled", olderThan24h, now))
        assertTrue(SawariRetentionRules.shouldDeleteCancelledOrExpiredRide("searching", olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldDeleteCancelledOrExpiredRide("completed", olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldDeleteCancelledOrExpiredRide("cancelled", fresh10h, now))
        assertTrue(SawariRetentionRules.shouldDeleteCancelledOrExpiredParcelRequest("open", false, olderThan24h, now))
        assertTrue(SawariRetentionRules.shouldDeleteCancelledOrExpiredParcelRequest("cancelled", false, olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldDeleteCancelledOrExpiredParcelRequest("delivered", true, olderThan24h, now))

        // 5. Live GPS tracking coordinates / route breadcrumbs after ride ends or >24h stale
        assertTrue(SawariRetentionRules.shouldDeleteRideTrackingNode("completed", fresh10h, now))
        assertTrue(SawariRetentionRules.shouldDeleteRideTrackingNode("cancelled", fresh10h, now))
        assertFalse(SawariRetentionRules.shouldDeleteRideTrackingNode("ongoing", fresh10h, now))
        assertTrue(SawariRetentionRules.shouldDeleteRideTrackingNode(null, olderThan24h, now))

        // 6. Read Notifications & Expired OTP logs > 24h (keeps unread non-OTP notifications!)
        assertTrue(SawariRetentionRules.shouldDeleteNotificationOrOtpLog("general", "", isRead = true, isDismissed = false, olderThan24h, now))
        assertTrue(SawariRetentionRules.shouldDeleteNotificationOrOtpLog("ride_otp", "4821", isRead = false, isDismissed = false, olderThan24h, now))
        assertTrue(SawariRetentionRules.shouldDeleteNotificationOrOtpLog("parcel_otp", "9102", isRead = false, isDismissed = false, olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldDeleteNotificationOrOtpLog("general", "", isRead = false, isDismissed = false, olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldDeleteNotificationOrOtpLog("ride_otp", "4821", isRead = true, isDismissed = false, fresh10h, now))

        // 7. Rejected KYC old images > 24h (never touches pending or approved KYC!)
        assertTrue(SawariRetentionRules.shouldClearRejectedKycImages("rejected", hasAnyImage = true, olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldClearRejectedKycImages("rejected", hasAnyImage = true, fresh10h, now))
        assertFalse(SawariRetentionRules.shouldClearRejectedKycImages("approved", hasAnyImage = true, olderThan24h, now))
        assertFalse(SawariRetentionRules.shouldClearRejectedKycImages("pending", hasAnyImage = true, olderThan24h, now))
    }

    @Test
    fun sawariRetentionRules_enforcesAllSixExtendedMultiWindowPoliciesSafely() {
        val now = 1_900_000_000_000L
        val olderThan48h = now - DATA_RETENTION_48H_MS - 1_000L
        val under48h = now - DATA_RETENTION_48H_MS + 60_000L
        val olderThan72h = now - DATA_RETENTION_72H_MS - 1_000L
        val under72h = now - DATA_RETENTION_72H_MS + 60_000L
        val olderThan7d = now - DATA_RETENTION_7D_MS - 1_000L
        val under7d = now - DATA_RETENTION_7D_MS + 60_000L
        val olderThan30d = now - DATA_RETENTION_30D_MS - 1_000L
        val under30d = now - DATA_RETENTION_30D_MS + 60_000L
        val olderThan90d = now - DATA_RETENTION_90D_MS - 1_000L
        val under90d = now - DATA_RETENTION_90D_MS + 60_000L

        // 1st: Ride In-App Chat Messages -> 7 days after completion (never deletes ongoing rides or <7d)
        assertTrue(SawariRetentionRules.shouldDeleteRideChatMessages("completed", hasMessages = true, olderThan7d, now))
        assertFalse(SawariRetentionRules.shouldDeleteRideChatMessages("completed", hasMessages = true, under7d, now))
        assertFalse(SawariRetentionRules.shouldDeleteRideChatMessages("ongoing", hasMessages = true, olderThan7d, now))
        assertFalse(SawariRetentionRules.shouldDeleteRideChatMessages("completed", hasMessages = false, olderThan7d, now))

        // 2nd: Rejected Top-Up & Duty Pass Screenshots -> 72 hours (pending never touched)
        assertTrue(SawariRetentionRules.shouldClearRejectedTopUpScreenshot("rejected", "imgB64", olderThan72h, now))
        assertFalse(SawariRetentionRules.shouldClearRejectedTopUpScreenshot("rejected", "imgB64", under72h, now))
        assertFalse(SawariRetentionRules.shouldClearRejectedTopUpScreenshot("pending", "imgB64", olderThan72h, now))
        assertTrue(SawariRetentionRules.shouldClearDutyPassScreenshot("approved", "imgB64", olderThan72h, now))
        assertTrue(SawariRetentionRules.shouldClearDutyPassScreenshot("rejected", "imgB64", olderThan72h, now))
        assertFalse(SawariRetentionRules.shouldClearDutyPassScreenshot("approved", "imgB64", under72h, now))
        assertFalse(SawariRetentionRules.shouldClearDutyPassScreenshot("pending", "imgB64", olderThan72h, now))

        // 3rd: Resolved Support Complaint Photos & Chats -> 30 days (open tickets never touched)
        assertTrue(SawariRetentionRules.shouldClearResolvedSupportMediaAndChats("resolved", hasProofPhotoOrChat = true, olderThan30d, now))
        assertTrue(SawariRetentionRules.shouldClearResolvedSupportMediaAndChats("closed", hasProofPhotoOrChat = true, olderThan30d, now))
        assertFalse(SawariRetentionRules.shouldClearResolvedSupportMediaAndChats("resolved", hasProofPhotoOrChat = true, under30d, now))
        assertFalse(SawariRetentionRules.shouldClearResolvedSupportMediaAndChats("open", hasProofPhotoOrChat = true, olderThan30d, now))

        // 4th: Cancelled / Expired Scheduled Rides & Outstation/Rental Bookings -> 7 days (active/upcoming/completed untouched)
        assertTrue(SawariRetentionRules.shouldDeleteCancelledOrExpiredScheduledOrRental("cancelled", 0L, olderThan7d, now))
        assertFalse(SawariRetentionRules.shouldDeleteCancelledOrExpiredScheduledOrRental("cancelled", 0L, under7d, now))
        assertTrue(SawariRetentionRules.shouldDeleteCancelledOrExpiredScheduledOrRental("scheduled", olderThan7d, olderThan7d, now))
        assertTrue(SawariRetentionRules.shouldDeleteCancelledOrExpiredScheduledOrRental("open", olderThan7d, olderThan7d, now))
        assertFalse(SawariRetentionRules.shouldDeleteCancelledOrExpiredScheduledOrRental("scheduled", now + DATA_RETENTION_24H_MS, olderThan7d, now))
        assertFalse(SawariRetentionRules.shouldDeleteCancelledOrExpiredScheduledOrRental("accepted", olderThan7d, olderThan7d, now))
        assertFalse(SawariRetentionRules.shouldDeleteCancelledOrExpiredScheduledOrRental("completed", olderThan7d, olderThan7d, now))

        // 5th: Cancellation Logs, Admin Logs & Resolved Safety Alerts -> 90 days (ACTIVE safety alerts untouched)
        assertTrue(SawariRetentionRules.shouldDeleteOldAuditOrCancelLog(olderThan90d, now))
        assertFalse(SawariRetentionRules.shouldDeleteOldAuditOrCancelLog(under90d, now))
        assertTrue(SawariRetentionRules.shouldDeleteResolvedSafetyAlert("resolved", olderThan90d, now))
        assertFalse(SawariRetentionRules.shouldDeleteResolvedSafetyAlert("resolved", under90d, now))
        assertFalse(SawariRetentionRules.shouldDeleteResolvedSafetyAlert("ACTIVE", olderThan90d, now))

        // 6th: Disabled / Expired Banner Ads Images -> 48 hours (active non-expired banners untouched)
        assertTrue(SawariRetentionRules.shouldClearDisabledOrExpiredBannerImage(isActive = false, hasImage = true, disabledOrUpdatedAtMillis = olderThan48h, expiresAtMillis = 0L, nowMillis = now))
        assertFalse(SawariRetentionRules.shouldClearDisabledOrExpiredBannerImage(isActive = false, hasImage = true, disabledOrUpdatedAtMillis = under48h, expiresAtMillis = 0L, nowMillis = now))
        assertFalse(SawariRetentionRules.shouldClearDisabledOrExpiredBannerImage(isActive = true, hasImage = true, disabledOrUpdatedAtMillis = olderThan48h, expiresAtMillis = 0L, nowMillis = now))
        assertTrue(SawariRetentionRules.shouldClearDisabledOrExpiredBannerImage(isActive = true, hasImage = true, disabledOrUpdatedAtMillis = under48h, expiresAtMillis = olderThan48h, nowMillis = now))
        assertFalse(SawariRetentionRules.shouldClearDisabledOrExpiredBannerImage(isActive = true, hasImage = true, disabledOrUpdatedAtMillis = olderThan48h, expiresAtMillis = now + DATA_RETENTION_24H_MS, nowMillis = now))
    }

    @Test
    fun adminConfigurableCashAndOnlineSettlement_appliesPercentAndFlatRulesCorrectly() {
        // 1. PERCENT mode: Cash deducts 10% from Captain wallet; Online credits 85% to Captain wallet (Sawari keeps 15%)
        val percentOps = OperationsSettings(
            platformFeeInr = 2L,
            cashWalletDebitMode = SETTLEMENT_MODE_PERCENT,
            cashWalletDebitPercent = 10.0,
            onlineWalletCreditMode = SETTLEMENT_MODE_PERCENT,
            onlineCaptainCreditPercent = 85.0
        )

        val cashPercent = calculateRideSettlement(
            baseFareInr = 198L,
            platformFeeInr = 2L,
            discountInr = 0L,
            walletPaidInr = 0L,
            cashToCollectInr = 200L,
            onlinePaidInr = 0L,
            operationsSettings = percentOps
        )
        assertTrue(cashPercent.isPureCashRide)
        assertEquals(20L, cashPercent.platformFeeDebitInr)
        assertEquals(-20L, cashPercent.captainNetWalletDeltaInr)
        assertEquals(20L, cashPercent.sawariRetainedInr)

        val onlinePercent = calculateRideSettlement(
            baseFareInr = 198L,
            platformFeeInr = 2L,
            discountInr = 0L,
            walletPaidInr = 0L,
            cashToCollectInr = 0L,
            onlinePaidInr = 200L,
            operationsSettings = percentOps
        )
        assertTrue(onlinePercent.isPureWalletRide)
        assertEquals(170L, onlinePercent.walletEarningCreditInr)
        assertEquals(0L, onlinePercent.platformFeeDebitInr)
        assertEquals(170L, onlinePercent.captainNetWalletDeltaInr)
        assertEquals(30L, onlinePercent.sawariRetainedInr)

        // 2. FLAT mode: Cash deducts ₹15; Online retains ₹10 and credits remaining ₹190 to Captain wallet
        val flatOps = OperationsSettings(
            platformFeeInr = 2L,
            cashWalletDebitMode = SETTLEMENT_MODE_FLAT,
            cashWalletDebitFlatInr = 15L,
            onlineWalletCreditMode = SETTLEMENT_MODE_FLAT,
            onlinePlatformDeductionFlatInr = 10L
        )
        val cashFlat = calculateRideSettlement(
            baseFareInr = 198L,
            platformFeeInr = 2L,
            discountInr = 0L,
            walletPaidInr = 0L,
            cashToCollectInr = 200L,
            operationsSettings = flatOps
        )
        assertEquals(15L, cashFlat.platformFeeDebitInr)
        assertEquals(-15L, cashFlat.captainNetWalletDeltaInr)

        val onlineFlat = calculateRideSettlement(
            baseFareInr = 198L,
            platformFeeInr = 2L,
            discountInr = 0L,
            walletPaidInr = 0L,
            cashToCollectInr = 0L,
            onlinePaidInr = 200L,
            operationsSettings = flatOps
        )
        assertEquals(190L, onlineFlat.walletEarningCreditInr)
        assertEquals(190L, onlineFlat.captainNetWalletDeltaInr)
        assertEquals(10L, onlineFlat.sawariRetainedInr)

        // 3. SawariRide with onlinePaidAmount clears effectiveCashToPayInr cleanly
        val onlineRide = SawariRide(
            id = "ride_online_1",
            fareInr = 200L,
            onlinePaidAmount = 200L,
            onlinePaymentId = "pay_live_123"
        )
        assertEquals(0L, onlineRide.effectiveCashToPayInr)
        assertEquals(200L, onlineRide.totalOnlineOrWalletPaidInr)
    }

    @Test
    fun userWalletAddMoneyValidation_enforcesAmountUtrScreenshotAndPendingLock() {
        // Below ₹50 or above ₹10,000 -> rejected
        assertNotNull(validateUserWalletTopUpSubmission(49L, "123456789012", "b64", hasPendingRequest = false))
        assertNotNull(validateUserWalletTopUpSubmission(10_001L, "123456789012", "b64", hasPendingRequest = false))
        // Invalid UTR or blank screenshot -> rejected
        assertNotNull(validateUserWalletTopUpSubmission(200L, "12345", "b64", hasPendingRequest = false))
        assertNotNull(validateUserWalletTopUpSubmission(200L, "123456789012", "", hasPendingRequest = false))
        // Existing pending request -> locked
        assertNotNull(validateUserWalletTopUpSubmission(200L, "123456789012", "b64", hasPendingRequest = true))
        // Valid submission -> passes (null)
        assertNull(validateUserWalletTopUpSubmission(50L, "123456789012", "b64", hasPendingRequest = false))
        assertNull(validateUserWalletTopUpSubmission(10_000L, "987654321098", "b64", hasPendingRequest = false))
    }

    @Test
    fun razorpayPaymentHelper_validatesKeysAmountsBackendUrlAndOptions() {
        // 1. Key ID validation: accepts real test/live prefixes, rejects placeholders & blank
        assertTrue(Sawari.com.payment.SawariRazorpayHelper.isValidRazorpayKeyId("rzp_test_1DP5mmOlF5G5ag"))
        assertTrue(Sawari.com.payment.SawariRazorpayHelper.isValidRazorpayKeyId("rzp_live_9XyZ12345678ab"))
        assertFalse(Sawari.com.payment.SawariRazorpayHelper.isValidRazorpayKeyId(""))
        assertFalse(Sawari.com.payment.SawariRazorpayHelper.isValidRazorpayKeyId("rzp_test_REPLACE_WITH_YOUR_KEY_ID"))
        assertFalse(Sawari.com.payment.SawariRazorpayHelper.isValidRazorpayKeyId("sk_live_invalidprefix12345"))

        // 2. Paise conversion & strict bounds
        assertEquals(20_000L, Sawari.com.payment.SawariRazorpayHelper.toRazorpayAmountPaise(200L))
        assertEquals(5_000L, Sawari.com.payment.SawariRazorpayHelper.toRazorpayAmountPaise(50L))
        var threwZero = false
        try {
            Sawari.com.payment.SawariRazorpayHelper.toRazorpayAmountPaise(0L)
        } catch (_: IllegalArgumentException) {
            threwZero = true
        }
        assertTrue(threwZero)

        // 3. Optional backend URL SSRF & HTTPS enforcement
        assertNull(Sawari.com.payment.SawariRazorpayHelper.validateOptionalBackendUrl(""))
        assertEquals(
            "https://payments.sawari.in/api",
            Sawari.com.payment.SawariRazorpayHelper.validateOptionalBackendUrl("https://payments.sawari.in/api/")
        )
        listOf(
            "http://payments.sawari.in/api",
            "https://localhost:8080",
            "https://127.0.0.1/verify",
            "https://192.168.1.5/verify",
            "https://169.254.169.254/latest"
        ).forEach { badUrl ->
            var rejected = false
            try {
                Sawari.com.payment.SawariRazorpayHelper.validateOptionalBackendUrl(badUrl)
            } catch (_: IllegalArgumentException) {
                rejected = true
            }
            assertTrue("Expected SSRF/HTTP URL to be rejected: $badUrl", rejected)
        }

        // 4. Phone normalization & RTDB payment key sanitization
        assertEquals("+919876543210", Sawari.com.payment.SawariRazorpayHelper.normalizeIndianPhoneForRazorpay("9876543210"))
        assertEquals("+919876543210", Sawari.com.payment.SawariRazorpayHelper.normalizeIndianPhoneForRazorpay("+91 98765-43210"))
        assertEquals("", Sawari.com.payment.SawariRazorpayHelper.normalizeIndianPhoneForRazorpay("12345"))
        assertEquals("pay_Q1a2B3c4_56", Sawari.com.payment.SawariRazorpayHelper.sanitizePaymentKey("pay_Q1a2B3c4/56"))

        // 5. Purpose-specific amount bounds (Captain >= ₹200, User ₹50..₹10,000, Ride > ₹0)
        val cap = SawariCaptain(userId = "cap1", name = "Ravi", phone = "9876543210")
        val usr = SawariUser(userId = "usr1", name = "Aman", phone = "9123456789")
        val ride = SawariRide(id = "ride_99", fareInr = 120L, cashToPay = 120L)

        assertNotNull(Sawari.com.payment.SawariRazorpayHelper.validatePurposeAmount(
            Sawari.com.payment.RazorpayCheckoutPurpose.CaptainWalletTopUp(cap, 199L)
        ))
        assertNull(Sawari.com.payment.SawariRazorpayHelper.validatePurposeAmount(
            Sawari.com.payment.RazorpayCheckoutPurpose.CaptainWalletTopUp(cap, 200L)
        ))
        assertNotNull(Sawari.com.payment.SawariRazorpayHelper.validatePurposeAmount(
            Sawari.com.payment.RazorpayCheckoutPurpose.UserWalletTopUp(usr, 49L)
        ))
        assertNull(Sawari.com.payment.SawariRazorpayHelper.validatePurposeAmount(
            Sawari.com.payment.RazorpayCheckoutPurpose.UserWalletTopUp(usr, 50L)
        ))
        assertNull(Sawari.com.payment.SawariRazorpayHelper.validatePurposeAmount(
            Sawari.com.payment.RazorpayCheckoutPurpose.UserRideOnlinePayment(ride, usr, 120L)
        ))
    }

    @Test
    fun flatPlusPercentSettlement_calculatesOnlineCreditAndCashDebitAccurately() {
        // Case 1: ₹100 bill, ₹2 platform fee + 10% commission -> Sawari share = ₹12, Captain Net = ₹88
        val ops10 = OperationsSettings(
            platformFeeInr = 2L,
            cashWalletDebitMode = Sawari.com.model.SETTLEMENT_MODE_FLAT_PLUS_PERCENT,
            cashWalletDebitFlatInr = 2L,
            cashWalletDebitPercent = 10.0,
            onlineWalletCreditMode = Sawari.com.model.SETTLEMENT_MODE_FLAT_PLUS_PERCENT,
            onlinePlatformDeductionFlatInr = 2L,
            onlineCaptainCreditPercent = 90.0
        )

        val online100 = calculateRideSettlement(
            baseFareInr = 98L,
            platformFeeInr = 2L,
            discountInr = 0L,
            walletPaidInr = 0L,
            cashToCollectInr = 0L,
            onlinePaidInr = 100L,
            operationsSettings = ops10
        )
        assertEquals(88L, online100.walletEarningCreditInr)
        assertEquals(12L, online100.sawariRetainedInr)
        assertEquals(88L, online100.captainNetWalletDeltaInr)
        assertEquals(88L, online100.captainNetRideEarningInr)

        val cash100 = calculateRideSettlement(
            baseFareInr = 98L,
            platformFeeInr = 2L,
            discountInr = 0L,
            walletPaidInr = 0L,
            cashToCollectInr = 100L,
            onlinePaidInr = 0L,
            operationsSettings = ops10
        )
        assertEquals(12L, cash100.platformFeeDebitInr)
        assertEquals(12L, cash100.sawariRetainedInr)
        assertEquals(-12L, cash100.captainNetWalletDeltaInr)
        assertEquals(88L, cash100.captainNetRideEarningInr)

        // Case 2: ₹100 bill, ₹3 platform fee + 20% commission -> Sawari share = ₹23, Captain Net = ₹77
        val ops20 = OperationsSettings(
            platformFeeInr = 3L,
            cashWalletDebitMode = Sawari.com.model.SETTLEMENT_MODE_FLAT_PLUS_PERCENT,
            cashWalletDebitFlatInr = 3L,
            cashWalletDebitPercent = 20.0,
            onlineWalletCreditMode = Sawari.com.model.SETTLEMENT_MODE_FLAT_PLUS_PERCENT,
            onlinePlatformDeductionFlatInr = 3L,
            onlineCaptainCreditPercent = 80.0
        )
        assertEquals(77L, ops20.resolveOnlineRideCaptainCreditInr(100L))
        assertEquals(23L, ops20.resolveCashRideWalletDebitInr(100L))
        assertEquals("₹3 + 20%", ops20.cashDebitSummaryLabel())
        assertEquals("Fare - (₹3 + 20%)", ops20.onlineCreditSummaryLabel())

        // Case 3: Settled SawariRide net earnings helper for both Online QR and Cash rides
        val settledOnlineQrRide = SawariRide(
            id = "ride_qr_100",
            fareInr = 100L,
            onlinePaidAmount = 100L,
            onlinePaymentGateway = "SAWARI_QR",
            cashToPay = 0L,
            captainOnlineCreditInr = 88L,
            sawariCommissionInr = 12L,
            captainWalletDeltaInr = 88L,
            paymentMethod = "ONLINE_GATEWAY"
        )
        assertTrue(settledOnlineQrRide.isOnlinePaidRide)
        assertEquals("Online (Payment Gateway)", settledOnlineQrRide.paymentMethodDisplayLabel)
        assertEquals(88L, settledOnlineQrRide.netSettledCaptainEarningInr)

        val settledCashRide = SawariRide(
            id = "ride_cash_100",
            fareInr = 100L,
            cashToPay = 100L,
            captainCashDebitInr = 12L,
            sawariCommissionInr = 12L,
            captainWalletDeltaInr = -12L,
            paymentMethod = "CASH"
        )
        assertFalse(settledCashRide.isOnlinePaidRide)
        assertEquals("Cash", settledCashRide.paymentMethodDisplayLabel)
        assertEquals(88L, settledCashRide.netSettledCaptainEarningInr)
    }

    @Test
    fun ridePaymentQrPayload_usesRazorpayGatewayPayloadAndNeverHardcodesUpiVpa() {
        val defaultPayload = Sawari.com.util.SawariPaymentQrGenerator.buildRazorpayGatewayQrPayload(
            referenceId = "ride_ab12cd3456",
            amountInr = 100L
        )
        assertTrue(defaultPayload.startsWith("sawari://pay/razorpay?"))
        assertTrue(defaultPayload.contains("amount=100"))
        assertTrue(defaultPayload.contains("currency=INR"))
        assertFalse(defaultPayload.contains("upi://pay"))
        assertFalse(defaultPayload.contains("@axl"))

        val backendGatewayUrl = "https://rzp.io/i/AbCdEf12"
        val resolved = Sawari.com.util.SawariPaymentQrGenerator.buildRazorpayGatewayQrPayload(
            referenceId = "ride_ab12cd3456",
            amountInr = 100L,
            gatewayQrPayload = backendGatewayUrl
        )
        assertEquals(backendGatewayUrl, resolved)
    }

    @Test
    fun serviceOrderSettlement_appliesFlatPlusPercentAndRazorpayValidationAcrossAllThreeServices() {
        val ops = OperationsSettings(
            platformFeeInr = 3L,
            cashWalletDebitMode = Sawari.com.model.SETTLEMENT_MODE_FLAT_PLUS_PERCENT,
            cashWalletDebitFlatInr = 3L,
            cashWalletDebitPercent = 10.0,
            onlineWalletCreditMode = Sawari.com.model.SETTLEMENT_MODE_FLAT_PLUS_PERCENT,
            onlinePlatformDeductionFlatInr = 3L,
            onlineCaptainCreditPercent = 90.0
        )

        // ₹200 service order (Parcel / Scheduled / Rental): ₹3 fee + 10% (₹20) = ₹23 Sawari share, ₹177 Captain Net
        val onlineQr = Sawari.com.model.calculateServiceOrderSettlement(
            fareInr = 200L,
            isOnlinePayment = true,
            operationsSettings = ops,
            paymentGateway = "SAWARI_QR"
        )
        assertTrue(onlineQr.isOnlinePayment)
        assertEquals("ONLINE_GATEWAY", onlineQr.paymentMethodWire)
        assertEquals("SAWARI_QR", onlineQr.paymentGateway)
        assertEquals(23L, onlineQr.sawariDeductionInr)
        assertEquals(177L, onlineQr.captainOnlineCreditInr)
        assertEquals(177L, onlineQr.captainNetEarningInr)
        assertEquals(177L, onlineQr.captainWalletDeltaInr)
        assertEquals(0L, onlineQr.captainCashDebitInr)

        val cashOrder = Sawari.com.model.calculateServiceOrderSettlement(
            fareInr = 200L,
            isOnlinePayment = false,
            operationsSettings = ops
        )
        assertFalse(cashOrder.isOnlinePayment)
        assertEquals("CASH", cashOrder.paymentMethodWire)
        assertEquals(23L, cashOrder.sawariDeductionInr)
        assertEquals(23L, cashOrder.captainCashDebitInr)
        assertEquals(-23L, cashOrder.captainWalletDeltaInr)
        assertEquals(177L, cashOrder.captainNetEarningInr)
        assertEquals(0L, cashOrder.captainOnlineCreditInr)

        // Razorpay purpose validation across Parcel, Scheduled Ride, and Rental/Outstation
        val user = SawariUser(userId = "u1", name = "Aarav", phone = "9876543210")
        val parcelPurpose = Sawari.com.payment.RazorpayCheckoutPurpose.UserServiceOrderOnlinePayment(
            serviceKind = Sawari.com.model.ServiceOrderKind.PARCEL,
            orderId = "parcel_123456",
            captainUid = "cap_1",
            user = user,
            amountInr = 120L
        )
        assertEquals("PARCEL_ONLINE_PAYMENT", parcelPurpose.purposeTag)
        assertEquals(null, Sawari.com.payment.SawariRazorpayHelper.validatePurposeAmount(parcelPurpose))

        val scheduledPurpose = Sawari.com.payment.RazorpayCheckoutPurpose.UserServiceOrderOnlinePayment(
            serviceKind = Sawari.com.model.ServiceOrderKind.SCHEDULED_RIDE,
            orderId = "sched_123456",
            captainUid = "cap_1",
            user = user,
            amountInr = 250L
        )
        assertEquals("SCHEDULED_RIDE_ONLINE_PAYMENT", scheduledPurpose.purposeTag)
        assertEquals(null, Sawari.com.payment.SawariRazorpayHelper.validatePurposeAmount(scheduledPurpose))

        val rentalPurpose = Sawari.com.payment.RazorpayCheckoutPurpose.UserServiceOrderOnlinePayment(
            serviceKind = Sawari.com.model.ServiceOrderKind.RENTAL_OUTSTATION,
            orderId = "rent_123456",
            captainUid = "cap_1",
            user = user,
            amountInr = 0L
        )
        assertEquals("RENTAL_ONLINE_PAYMENT", rentalPurpose.purposeTag)
        assertTrue(Sawari.com.payment.SawariRazorpayHelper.validatePurposeAmount(rentalPurpose) != null)
    }

    @Test
    fun perDeviceThemeOverride_followsAdminDefaultWhenUnsetAndOverridesLocallyWhenSelected() {
        // Parsing helper distinguishes blank/unknown (null = follow Admin default) vs explicit valid theme
        assertEquals(null, SawariAppTheme.fromWireValueOrNull(null))
        assertEquals(null, SawariAppTheme.fromWireValueOrNull(""))
        assertEquals(null, SawariAppTheme.fromWireValueOrNull("   "))
        assertEquals(null, SawariAppTheme.fromWireValueOrNull("unknown_theme"))
        assertEquals(
            SawariAppTheme.DARK_NEON_GAMING,
            SawariAppTheme.fromWireValueOrNull("dark_neon_gaming")
        )
        assertEquals(
            SawariAppTheme.MIDNIGHT_ROYAL_GOLD,
            SawariAppTheme.fromWireValueOrNull("MIDNIGHT_ROYAL_GOLD")
        )

        // 1. User/Captain has NOT picked a personal theme -> follows Admin's live theme automatically
        assertEquals(
            SawariAppTheme.MIDNIGHT_ROYAL_GOLD,
            Sawari.com.model.resolveDeviceAppTheme(
                adminDefaultTheme = SawariAppTheme.MIDNIGHT_ROYAL_GOLD,
                localOverrideTheme = null
            )
        )

        // 2. Admin switches global theme -> device without override updates live to Admin's new theme
        assertEquals(
            SawariAppTheme.FOREST_EMERALD_PRO,
            Sawari.com.model.resolveDeviceAppTheme(
                adminDefaultTheme = SawariAppTheme.FOREST_EMERALD_PRO,
                localOverrideTheme = null
            )
        )

        // 3. User/Captain selects personal theme on their device -> stays on their chosen theme even if Admin changes
        assertEquals(
            SawariAppTheme.DARK_NEON_GAMING,
            Sawari.com.model.resolveDeviceAppTheme(
                adminDefaultTheme = SawariAppTheme.FOREST_EMERALD_PRO,
                localOverrideTheme = SawariAppTheme.DARK_NEON_GAMING
            )
        )
        assertEquals(
            SawariAppTheme.DARK_NEON_GAMING,
            Sawari.com.model.resolveDeviceAppTheme(
                adminDefaultTheme = SawariAppTheme.SUNSET_CORAL_MODERN,
                localOverrideTheme = SawariAppTheme.DARK_NEON_GAMING
            )
        )

        // 4. User/Captain resets to Admin default (null) -> immediately resumes Admin's live theme
        assertEquals(
            SawariAppTheme.SUNSET_CORAL_MODERN,
            Sawari.com.model.resolveDeviceAppTheme(
                adminDefaultTheme = SawariAppTheme.SUNSET_CORAL_MODERN,
                localOverrideTheme = null
            )
        )
    }

    @Test
    fun mapTilesAndHighZoomProjection_provideHdVillageLabelsAndHouseLevelDetail() {
        val streetUrls = Sawari.com.geo.MapTileCache.tileUrlsFor(isSatellite = false, z = 18, x = 188000, y = 109000)
        assertEquals(2, streetUrls.size)
        assertTrue(streetUrls[0].contains("lyrs=m") && streetUrls[0].contains("scale=2"))
        assertTrue(streetUrls[1].contains("tile.openstreetmap.org"))

        val hybridUrls = Sawari.com.geo.MapTileCache.tileUrlsFor(isSatellite = true, z = 18, x = 188000, y = 109000)
        assertEquals(2, hybridUrls.size)
        assertTrue(hybridUrls[0].contains("lyrs=y") && hybridUrls[0].contains("scale=2"))
        assertTrue(hybridUrls[1].contains("World_Imagery"))

        assertTrue(Sawari.com.geo.MercatorMapProjection.DETAIL_PIN_ZOOM >= 17.5)
        assertTrue(Sawari.com.geo.MercatorMapProjection.MAX_TILE_Z >= 20)
        val highZoomTiles = Sawari.com.geo.MercatorMapProjection.visibleTiles(
            camera = Sawari.com.geo.CameraPosition(29.3724, 78.1358, 19.2),
            viewportWidthPx = 1080f,
            viewportHeightPx = 1200f,
            tileSizePx = 768.0
        )
        assertTrue(highZoomTiles.isNotEmpty())
        assertTrue(highZoomTiles.all { it.z == 19 })
    }

    @Test
    fun adminRazorpayKeyResolution_prefersValidAdminKeyAndFallsBackSafely() {
        val validAdminTestKey = "rzp_test_1234567890abcd"
        val validAdminLiveKey = "rzp_live_9876543210wxyz"
        val validBuildFallback = "rzp_test_fallbackkey1234"

        // 1. Valid Admin key takes priority over BuildConfig fallback
        assertEquals(
            validAdminLiveKey,
            Sawari.com.payment.SawariRazorpayHelper.resolveEffectiveKeyId(
                adminKeyId = validAdminLiveKey,
                buildConfigKeyId = validBuildFallback
            )
        )
        assertEquals(
            validAdminTestKey,
            Sawari.com.payment.SawariRazorpayHelper.resolveEffectiveKeyId(
                adminKeyId = "  $validAdminTestKey  ",
                buildConfigKeyId = validBuildFallback
            )
        )

        // 2. Blank or invalid Admin key falls back safely to BuildConfig key
        assertEquals(
            validBuildFallback,
            Sawari.com.payment.SawariRazorpayHelper.resolveEffectiveKeyId(
                adminKeyId = "",
                buildConfigKeyId = validBuildFallback
            )
        )
        assertEquals(
            validBuildFallback,
            Sawari.com.payment.SawariRazorpayHelper.resolveEffectiveKeyId(
                adminKeyId = "not_a_valid_key_or_secret",
                buildConfigKeyId = validBuildFallback
            )
        )

        // 3. Both invalid/placeholder -> returns empty string (never launches with invalid key)
        assertEquals(
            "",
            Sawari.com.payment.SawariRazorpayHelper.resolveEffectiveKeyId(
                adminKeyId = "rzp_test_REPLACE_WITH_YOUR_KEY_ID",
                buildConfigKeyId = "rzp_test_PLACEHOLDER_KEY"
            )
        )

        // 4. Optional Backend URL prefers Admin HTTPS URL and falls back to BuildConfig
        assertEquals(
            "https://pay.sawari.in",
            Sawari.com.payment.SawariRazorpayHelper.resolveEffectiveBackendUrl(
                adminBackendUrl = "https://pay.sawari.in",
                buildConfigBackendUrl = "NONE"
            )
        )
        assertEquals(
            "https://fallback.sawari.in",
            Sawari.com.payment.SawariRazorpayHelper.resolveEffectiveBackendUrl(
                adminBackendUrl = "NONE",
                buildConfigBackendUrl = "https://fallback.sawari.in"
            )
        )
    }
}







