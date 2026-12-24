package Sawari.com

import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.BijnorLocation
import Sawari.com.model.BookingCategory
import Sawari.com.model.DispatchRequest
import Sawari.com.model.FareSettings
import Sawari.com.model.MAX_PASSENGER_TIP_INR
import Sawari.com.model.SawariCaptain
import Sawari.com.model.VehicleType
import Sawari.com.model.computeDispatchAmountsWithExtraTip
import Sawari.com.model.filterCaptainDispatchesWithGoToStayIn
import Sawari.com.model.splitLocationTitleAndAddress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExtraBoostAndOrderQueueUnitTest {

    @Test
    fun `computeDispatchAmountsWithExtraTip adds 100 percent of extra tip to captain earning and payable`() {
        val amounts = computeDispatchAmountsWithExtraTip(
            baseRideFareInr = 80L,
            platformFeeInr = 5L,
            discountInr = 20L,
            extraTipInr = 30L,
            usableWalletBalanceInr = 50L,
            useWallet = true
        )

        assertEquals(30L, amounts.extraTipInr)
        assertEquals(115L, amounts.originalFareInr) // 80 + 5 + 30
        assertEquals(95L, amounts.payableFareInr) // (80 - 20) + 5 + 30
        assertEquals(110L, amounts.captainEarningInr) // 80 + 30
        assertEquals(50L, amounts.walletPaidAmount)
        assertEquals(45L, amounts.cashToPay)
    }

    @Test
    fun `computeDispatchAmountsWithExtraTip clamps negative and oversized extra tips safely`() {
        val negative = computeDispatchAmountsWithExtraTip(
            baseRideFareInr = 40L,
            platformFeeInr = 2L,
            discountInr = 0L,
            extraTipInr = -25L
        )
        assertEquals(0L, negative.extraTipInr)
        assertEquals(42L, negative.payableFareInr)

        val capped = computeDispatchAmountsWithExtraTip(
            baseRideFareInr = 40L,
            platformFeeInr = 2L,
            discountInr = 0L,
            extraTipInr = 9999L
        )
        assertEquals(MAX_PASSENGER_TIP_INR, capped.extraTipInr)
        assertEquals(40L + MAX_PASSENGER_TIP_INR, capped.captainEarningInr)
    }

    @Test
    fun `calculateDetailedSlabFare includes extraTipInr in totalPayableInr`() {
        val detail = BijnorGeoFence.calculateDetailedSlabFare(
            category = BookingCategory.BIKE_TAXI,
            distanceKm = 2.0,
            seatsCount = 1,
            fareSettings = FareSettings(),
            platformFeeInr = 3L,
            discountInr = 0L,
            extraTipInr = 20L
        )

        assertEquals(20L, detail.extraTipInr)
        assertEquals(detail.rideSubtotalInr + 3L + 20L, detail.totalPayableInr)
    }

    @Test
    fun `splitLocationTitleAndAddress formats two-line timeline labels cleanly`() {
        val (title1, addr1) = splitLocationTitleAndAddress("Bijnor Railway Station, Station Road, Bijnor")
        assertEquals("Bijnor Railway Station", title1)
        assertEquals("Station Road, Bijnor", addr1)

        val (title2, addr2) = splitLocationTitleAndAddress("Nagina Chungi")
        assertEquals("Nagina Chungi", title2)
        assertEquals("Bijnor District", addr2)

        val (title3, addr3) = splitLocationTitleAndAddress("  ")
        assertEquals("Bijnor Location", title3)
        assertEquals("Bijnor District", addr3)
    }

    @Test
    fun `filterCaptainDispatchesWithGoToStayIn respects Stay In and Go To filters`() {
        val captain = SawariCaptain(
            id = "cap1",
            userId = "cap1",
            vehicleType = VehicleType.BIKE.name,
            lat = 29.3724,
            lng = 78.1358,
            onlineActive = true
        )
        // Local short ride inside Bijnor City (~0.5 km pickup, ~1.2 km drop)
        val localOrder = DispatchRequest(
            id = "req_local",
            vehicleType = VehicleType.BIKE.name,
            pickupLat = 29.3750,
            pickupLng = 78.1380,
            dropLat = 29.3810,
            dropLng = 78.1440,
            extraTipInr = 10L
        )
        // Ride headed far east toward Nagina (29.4426, 78.4342)
        val naginaOrder = DispatchRequest(
            id = "req_nagina",
            vehicleType = VehicleType.BIKE.name,
            pickupLat = 29.3760,
            pickupLng = 78.1450,
            dropLat = 29.4426,
            dropLng = 78.4342,
            extraTipInr = 25L
        )
        // Ride headed south toward Chandpur (29.1372, 78.2738)
        val chandpurOrder = DispatchRequest(
            id = "req_chandpur",
            vehicleType = VehicleType.BIKE.name,
            pickupLat = 29.3700,
            pickupLng = 78.1370,
            dropLat = 29.1372,
            dropLng = 78.2738,
            extraTipInr = 5L
        )

        val stayInResults = filterCaptainDispatchesWithGoToStayIn(
            requests = listOf(localOrder, naginaOrder, chandpurOrder),
            captain = captain,
            configuredRadiusKm = 15.0,
            stayInLocalOnly = true,
            goToTarget = null
        )
        assertEquals(listOf("req_local"), stayInResults.map { it.first.id })

        val naginaTarget = BijnorLocation("Nagina, Bijnor", 29.4426, 78.4342)
        val goToResults = filterCaptainDispatchesWithGoToStayIn(
            requests = listOf(localOrder, naginaOrder, chandpurOrder),
            captain = captain,
            configuredRadiusKm = 15.0,
            stayInLocalOnly = false,
            goToTarget = naginaTarget
        )
        assertTrue(goToResults.any { it.first.id == "req_nagina" })
        assertEquals("req_nagina", goToResults.first().first.id)
        assertTrue(goToResults.none { it.first.id == "req_chandpur" })
    }
}
