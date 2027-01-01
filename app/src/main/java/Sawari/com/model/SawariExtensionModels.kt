package Sawari.com.model

import androidx.annotation.Keep
import com.google.firebase.database.IgnoreExtraProperties
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.sqrt

const val DEFAULT_PARCEL_BASE_FARE_INR = 25L
const val DEFAULT_PARCEL_PER_KM_INR = 6L
const val DEFAULT_PARCEL_MAX_WEIGHT_KG = 15
const val DEFAULT_CAPTAIN_DAILY_GOAL_INR = 800L
const val DEFAULT_DEMO_USER_PHONE = "9090909090"
const val DEFAULT_DEMO_CAPTAIN_PHONE = "9191919191"
const val DEFAULT_DEMO_OTP = "123456"

const val TRIP_MODE_RENTAL = "RENTAL"
const val TRIP_MODE_OUTSTATION = "OUTSTATION"

enum class ServiceBookingStatus(val wireValue: String) {
    OPEN("open"),
    SCHEDULED("scheduled"),
    ACCEPTED("accepted"),
    PICKED_UP("picked_up"),
    COMPLETED("completed"),
    DELIVERED("delivered"),
    CANCELLED("cancelled")
}

enum class ParcelWeightUnit(val shortLabel: String, val displayLabel: String) {
    GRAMS("g", "Grams (g)"),
    KILOGRAMS("kg", "Kilograms (kg)")
}

enum class ParcelDimensionUnit(val shortLabel: String, val displayLabel: String) {
    CM("cm", "Centimeters (cm)"),
    INCHES("in", "Inches (in)")
}

private fun formatCompactDecimal(value: Double): String = if (value % 1.0 == 0.0) {
    value.toLong().toString()
} else {
    String.format(java.util.Locale.US, "%.1f", value).trimEnd('0').trimEnd('.')
}

data class ParcelDimensions(
    val length: Double,
    val width: Double,
    val height: Double,
    val unit: ParcelDimensionUnit
) {
    fun formatLabel(): String =
        "${formatCompactDecimal(length)} × ${formatCompactDecimal(width)} × ${formatCompactDecimal(height)} ${unit.shortLabel}"
}

@Keep
@IgnoreExtraProperties
data class ParcelVehicleTierConfig(
    val enabled: Boolean = true,
    val baseFareInr: Long = DEFAULT_PARCEL_BASE_FARE_INR,
    val perKmInr: Long = DEFAULT_PARCEL_PER_KM_INR,
    val weightSurchargePerKgInr: Long = 4L,
    val freeWeightKg: Double = 5.0,
    val maxWeightKg: Double = 40.0, // <= 0.0 means unlimited
    val maxLengthCm: Double = 45.0, // <= 0.0 means unlimited
    val maxWidthCm: Double = 35.0,
    val maxHeightCm: Double = 35.0,
    val maxLengthIn: Double = 18.0, // <= 0.0 means unlimited
    val maxWidthIn: Double = 14.0,
    val maxHeightIn: Double = 14.0
) {
    val hasWeightCap: Boolean get() = maxWeightKg > 0.0
    val hasCmCap: Boolean get() = maxLengthCm > 0.0 || maxWidthCm > 0.0 || maxHeightCm > 0.0
    val hasInchesCap: Boolean get() = maxLengthIn > 0.0 || maxWidthIn > 0.0 || maxHeightIn > 0.0

    fun formatMaxWeightLabel(): String = if (hasWeightCap) {
        "≤ ${formatCompactDecimal(maxWeightKg)} kg"
    } else {
        "No weight cap"
    }

    fun formatMaxDimensionsLabel(unit: ParcelDimensionUnit): String = when (unit) {
        ParcelDimensionUnit.CM -> if (hasCmCap) {
            "${formatCompactDecimal(maxLengthCm)}×${formatCompactDecimal(maxWidthCm)}×${formatCompactDecimal(maxHeightCm)} cm"
        } else {
            "No size cap"
        }
        ParcelDimensionUnit.INCHES -> if (hasInchesCap) {
            "${formatCompactDecimal(maxLengthIn)}×${formatCompactDecimal(maxWidthIn)}×${formatCompactDecimal(maxHeightIn)} in"
        } else {
            "No size cap"
        }
    }
}

fun defaultParcelBikeConfig(): ParcelVehicleTierConfig = ParcelVehicleTierConfig(
    enabled = true,
    baseFareInr = DEFAULT_PARCEL_BASE_FARE_INR,
    perKmInr = DEFAULT_PARCEL_PER_KM_INR,
    weightSurchargePerKgInr = 4L,
    freeWeightKg = 5.0,
    maxWeightKg = 40.0,
    maxLengthCm = 45.0,
    maxWidthCm = 35.0,
    maxHeightCm = 35.0,
    maxLengthIn = 18.0,
    maxWidthIn = 14.0,
    maxHeightIn = 14.0
)

fun defaultParcelERickshawConfig(): ParcelVehicleTierConfig = ParcelVehicleTierConfig(
    enabled = true,
    baseFareInr = 70L,
    perKmInr = 11L,
    weightSurchargePerKgInr = 3L,
    freeWeightKg = 5.0,
    maxWeightKg = 120.0,
    maxLengthCm = 100.0,
    maxWidthCm = 90.0,
    maxHeightCm = 90.0,
    maxLengthIn = 39.0,
    maxWidthIn = 35.0,
    maxHeightIn = 35.0
)

fun defaultParcelMiniTruckConfig(): ParcelVehicleTierConfig = ParcelVehicleTierConfig(
    enabled = true,
    baseFareInr = 200L,
    perKmInr = 18L,
    weightSurchargePerKgInr = 3L,
    freeWeightKg = 40.0,
    maxWeightKg = 0.0, // Unlimited by default unless Admin sets a finite limit in featureSettings
    maxLengthCm = 0.0,
    maxWidthCm = 0.0,
    maxHeightCm = 0.0,
    maxLengthIn = 0.0,
    maxWidthIn = 0.0,
    maxHeightIn = 0.0
)

@Keep
@IgnoreExtraProperties
data class ParcelSettingsConfig(
    val bike: ParcelVehicleTierConfig = defaultParcelBikeConfig(),
    val eRickshaw: ParcelVehicleTierConfig = defaultParcelERickshawConfig(),
    val miniTruck: ParcelVehicleTierConfig = defaultParcelMiniTruckConfig()
) {
    fun configFor(vehicleType: ParcelVehicleType): ParcelVehicleTierConfig = when (vehicleType) {
        ParcelVehicleType.BIKE -> bike
        ParcelVehicleType.E_RICKSHAW -> eRickshaw
        ParcelVehicleType.MINI_TRUCK -> miniTruck
    }
}

data class ParcelVehicleTierResult(
    val eligibleVehicle: ParcelVehicleType?,
    val tierReason: String
)

enum class ParcelVehicleType(
    val wireValue: String,
    val displayName: String,
    val subtitle: String
) {
    BIKE("BIKE", "Bike", "Docs, food & light parcels"),
    E_RICKSHAW("E_RICKSHAW", "E-Ricksha", "Medium cartons & shop loads"),
    MINI_TRUCK("MINI_TRUCK", "Mini-Truck", "Heavy cargo & bulk loads");

    companion object {
        fun fromRaw(raw: String?): ParcelVehicleType = when (raw?.trim()?.uppercase()) {
            "E_RICKSHAW", "ERICKSHAW", "E-RICKSHA", "E-RICKSHAW" -> E_RICKSHAW
            "MINI_TRUCK", "MINITRUCK", "MINI-TRUCK", "TRUCK" -> MINI_TRUCK
            else -> BIKE
        }
    }
}

@Keep
@IgnoreExtraProperties
data class RentalPackageConfig(
    val id: String = "",
    val title: String = "",
    val hours: Int = 2,
    val includedKm: Int = 20,
    val fareInr: Long = 249L,
    val extraKmRateInr: Long = 12L,
    val isActive: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class OutstationRouteConfig(
    val id: String = "",
    val destinationCity: String = "",
    val distanceKm: Int = 50,
    val oneWayFareInr: Long = 699L,
    val roundTripFareInr: Long = 1199L,
    val estimatedDurationLabel: String = "1h 30m",
    val isActive: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class DemandHotspotConfig(
    val id: String = "",
    val name: String = "",
    val areaNote: String = "",
    val lat: Double = 29.3724,
    val lng: Double = 78.1367,
    val baseDemandLevel: String = "HIGH", // HIGH, MEDIUM, STEADY
    val peakHoursHint: String = "7 AM – 11 AM • 5 PM – 9 PM",
    val isActive: Boolean = true
)

data class LiveDemandHotspot(
    val config: DemandHotspotConfig,
    val liveOpenRequestsNearby: Int,
    val demandBadge: String // "SURGE", "HIGH", "BUSY", "STEADY"
)

@Keep
@IgnoreExtraProperties
data class SawariFeatureConfig(
    val liveTripShareEnabled: Boolean = true,
    val scheduledRidesEnabled: Boolean = true,
    val parcelDeliveryEnabled: Boolean = true,
    val rentalsOutstationEnabled: Boolean = true,
    val captainDemandAlertsEnabled: Boolean = true,
    val rideReceiptsEnabled: Boolean = true,
    val onDutySelfieEnabled: Boolean = true,
    val parcelBaseFareInr: Long = DEFAULT_PARCEL_BASE_FARE_INR,
    val parcelPerKmInr: Long = DEFAULT_PARCEL_PER_KM_INR,
    val parcelMaxWeightKg: Int = DEFAULT_PARCEL_MAX_WEIGHT_KG,
    val parcelSettings: ParcelSettingsConfig = ParcelSettingsConfig(),
    val defaultCaptainDailyGoalInr: Long = DEFAULT_CAPTAIN_DAILY_GOAL_INR,
    val rentalPackages: List<RentalPackageConfig> = defaultRentalPackages(),
    val outstationRoutes: List<OutstationRouteConfig> = defaultOutstationRoutes(),
    val demandHotspots: List<DemandHotspotConfig> = defaultBijnorDemandHotspots()
) {
    val activeRentalPackages: List<RentalPackageConfig>
        get() = rentalPackages.filter { it.isActive }.ifEmpty { defaultRentalPackages() }

    val activeOutstationRoutes: List<OutstationRouteConfig>
        get() {
            val configuredKeys = outstationRoutes
                .map { it.destinationCity.trim().lowercase() }
                .filter { it.isNotBlank() }
                .toSet()
            val activeConfigured = outstationRoutes.filter { it.isActive && it.destinationCity.isNotBlank() }
            val extraDefaults = defaultOutstationRoutes().filter {
                it.destinationCity.trim().lowercase() !in configuredKeys
            }
            return (activeConfigured + extraDefaults)
                .ifEmpty { defaultOutstationRoutes() }
                .sortedBy { it.distanceKm }
        }

    val activeDemandHotspots: List<DemandHotspotConfig>
        get() = demandHotspots.filter { it.isActive }.ifEmpty { defaultBijnorDemandHotspots() }

    /**
     * Returns true if at least one of the "More Sawari Services" cards
     * (`schedule_ride_enabled`, `parcel_booking_enabled`, or `rentals_enabled`) is enabled.
     * When false, the UI collapses and hides both the parent layout container and section header.
     */
    val hasAnyMoreSawariServiceEnabled: Boolean
        get() = scheduledRidesEnabled || parcelDeliveryEnabled || rentalsOutstationEnabled
}

/**
 * Admin-controlled real-time test login toggles synced from `appConfig/demoLoginSettings`.
 * Default enabled (`true`) until Admin explicitly sets `userEnabled` / `captainEnabled` to `false`
 * after Google Play review. Normal users/captains always use the custom SIM-based SMS OTP gateway.
 */
@Keep
@IgnoreExtraProperties
data class DemoLoginSettings(
    val userEnabled: Boolean = true,
    val userPhone: String = DEFAULT_DEMO_USER_PHONE,
    val userOtp: String = DEFAULT_DEMO_OTP,
    val captainEnabled: Boolean = true,
    val captainPhone: String = DEFAULT_DEMO_CAPTAIN_PHONE,
    val captainOtp: String = DEFAULT_DEMO_OTP
) {
    val normalizedUserPhone: String
        get() = userPhone.filter { it.isDigit() }.takeLast(10)

    val normalizedCaptainPhone: String
        get() = captainPhone.filter { it.isDigit() }.takeLast(10)

    val normalizedUserOtp: String
        get() = userOtp.filter { it.isDigit() }.ifBlank { DEFAULT_DEMO_OTP }

    val normalizedCaptainOtp: String
        get() = captainOtp.filter { it.isDigit() }.ifBlank { DEFAULT_DEMO_OTP }

    fun matchesDemoPhone(phone: String, isUser: Boolean): Boolean {
        val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
        if (cleanPhone.length != 10) return false
        return if (isUser) {
            userEnabled && normalizedUserPhone.length == 10 && cleanPhone == normalizedUserPhone
        } else {
            captainEnabled && normalizedCaptainPhone.length == 10 && cleanPhone == normalizedCaptainPhone
        }
    }

    fun matchesDemoOtp(phone: String, enteredOtp: String, isUser: Boolean): Boolean {
        if (!matchesDemoPhone(phone, isUser)) return false
        val cleanOtp = enteredOtp.filter { it.isDigit() }
        if (cleanOtp.length != 6) return false
        val expectedOtp = if (isUser) normalizedUserOtp else normalizedCaptainOtp
        return expectedOtp.length == 6 && cleanOtp == expectedOtp
    }
}

/**
 * Parses a Firebase RTDB node value (Boolean, Number, or String) into an optional Boolean flag.
 */
fun parseOptionalServiceFlagValue(raw: Any?): Boolean? = when (raw) {
    is Boolean -> raw
    is Number -> raw.toLong() != 0L
    is String -> when (raw.trim().lowercase()) {
        "true", "1", "yes", "on", "enabled" -> true
        "false", "0", "no", "off", "disabled" -> false
        else -> null
    }
    else -> null
}

/**
 * Resolves a service visibility toggle from Firebase RTDB.
 * Explicit snake_case keys (`schedule_ride_enabled`, `parcel_booking_enabled`, `rentals_enabled`)
 * take priority over legacy/auto-seeded camelCase defaults so toggling any snake_case flag to `false`
 * immediately hides that card in the UI.
 */
fun resolveServiceToggleFlag(
    explicitSnakeCaseValues: List<Boolean?>,
    legacyCamelCaseValues: List<Boolean?>,
    default: Boolean = true
): Boolean {
    explicitSnakeCaseValues.firstOrNull { it != null }?.let { return it }
    legacyCamelCaseValues.firstOrNull { it != null }?.let { return it }
    return default
}

fun defaultRentalPackages(): List<RentalPackageConfig> = listOf(
    RentalPackageConfig(
        id = "rent_2h",
        title = "2 Hr • 20 km Local",
        hours = 2,
        includedKm = 20,
        fareInr = 249L,
        extraKmRateInr = 12L
    ),
    RentalPackageConfig(
        id = "rent_4h",
        title = "4 Hr • 40 km City Errands",
        hours = 4,
        includedKm = 40,
        fareInr = 449L,
        extraKmRateInr = 11L
    ),
    RentalPackageConfig(
        id = "rent_8h",
        title = "8 Hr • 80 km Full Day",
        hours = 8,
        includedKm = 80,
        fareInr = 849L,
        extraKmRateInr = 10L
    )
)

fun defaultOutstationRoutes(): List<OutstationRouteConfig> = listOf(
    OutstationRouteConfig(
        id = "out_kiratpur",
        destinationCity = "Kiratpur",
        distanceKm = 18,
        oneWayFareInr = 299L,
        roundTripFareInr = 499L,
        estimatedDurationLabel = "30 mins"
    ),
    OutstationRouteConfig(
        id = "out_nehtaur",
        destinationCity = "Nehtaur",
        distanceKm = 28,
        oneWayFareInr = 399L,
        roundTripFareInr = 699L,
        estimatedDurationLabel = "45 mins"
    ),
    OutstationRouteConfig(
        id = "out_nagina",
        destinationCity = "Nagina",
        distanceKm = 32,
        oneWayFareInr = 449L,
        roundTripFareInr = 799L,
        estimatedDurationLabel = "50 mins"
    ),
    OutstationRouteConfig(
        id = "out_chandpur",
        destinationCity = "Chandpur",
        distanceKm = 35,
        oneWayFareInr = 479L,
        roundTripFareInr = 829L,
        estimatedDurationLabel = "55 mins"
    ),
    OutstationRouteConfig(
        id = "out_najibabad",
        destinationCity = "Najibabad",
        distanceKm = 36,
        oneWayFareInr = 499L,
        roundTripFareInr = 849L,
        estimatedDurationLabel = "55 mins"
    ),
    OutstationRouteConfig(
        id = "out_noorpur",
        destinationCity = "Noorpur",
        distanceKm = 40,
        oneWayFareInr = 549L,
        roundTripFareInr = 949L,
        estimatedDurationLabel = "1h 05m"
    ),
    OutstationRouteConfig(
        id = "out_dhampur",
        destinationCity = "Dhampur",
        distanceKm = 42,
        oneWayFareInr = 579L,
        roundTripFareInr = 999L,
        estimatedDurationLabel = "1h 10m"
    ),
    OutstationRouteConfig(
        id = "out_kotdwar",
        destinationCity = "Kotdwar",
        distanceKm = 60,
        oneWayFareInr = 799L,
        roundTripFareInr = 1399L,
        estimatedDurationLabel = "1h 30m"
    ),
    OutstationRouteConfig(
        id = "out_muzaffarnagar",
        destinationCity = "Muzaffarnagar",
        distanceKm = 62,
        oneWayFareInr = 849L,
        roundTripFareInr = 1449L,
        estimatedDurationLabel = "1h 35m"
    ),
    OutstationRouteConfig(
        id = "out_meerut",
        destinationCity = "Meerut",
        distanceKm = 75,
        oneWayFareInr = 999L,
        roundTripFareInr = 1699L,
        estimatedDurationLabel = "1h 50m"
    ),
    OutstationRouteConfig(
        id = "out_amroha",
        destinationCity = "Amroha",
        distanceKm = 76,
        oneWayFareInr = 1029L,
        roundTripFareInr = 1749L,
        estimatedDurationLabel = "1h 55m"
    ),
    OutstationRouteConfig(
        id = "out_roorkee",
        destinationCity = "Roorkee",
        distanceKm = 82,
        oneWayFareInr = 1099L,
        roundTripFareInr = 1849L,
        estimatedDurationLabel = "2h 00m"
    ),
    OutstationRouteConfig(
        id = "out_moradabad",
        destinationCity = "Moradabad",
        distanceKm = 86,
        oneWayFareInr = 1149L,
        roundTripFareInr = 1949L,
        estimatedDurationLabel = "2h 10m"
    ),
    OutstationRouteConfig(
        id = "out_haridwar",
        destinationCity = "Haridwar",
        distanceKm = 90,
        oneWayFareInr = 1249L,
        roundTripFareInr = 2099L,
        estimatedDurationLabel = "2h 15m"
    ),
    OutstationRouteConfig(
        id = "out_rishikesh",
        destinationCity = "Rishikesh",
        distanceKm = 115,
        oneWayFareInr = 1549L,
        roundTripFareInr = 2599L,
        estimatedDurationLabel = "2h 50m"
    ),
    OutstationRouteConfig(
        id = "out_saharanpur",
        destinationCity = "Saharanpur",
        distanceKm = 118,
        oneWayFareInr = 1599L,
        roundTripFareInr = 2699L,
        estimatedDurationLabel = "2h 55m"
    ),
    OutstationRouteConfig(
        id = "out_ghaziabad",
        destinationCity = "Ghaziabad",
        distanceKm = 135,
        oneWayFareInr = 1799L,
        roundTripFareInr = 2999L,
        estimatedDurationLabel = "3h 15m"
    ),
    OutstationRouteConfig(
        id = "out_dehradun",
        destinationCity = "Dehradun",
        distanceKm = 138,
        oneWayFareInr = 1899L,
        roundTripFareInr = 3199L,
        estimatedDurationLabel = "3h 25m"
    ),
    OutstationRouteConfig(
        id = "out_noida",
        destinationCity = "Noida",
        distanceKm = 152,
        oneWayFareInr = 1999L,
        roundTripFareInr = 3399L,
        estimatedDurationLabel = "3h 35m"
    ),
    OutstationRouteConfig(
        id = "out_new_delhi",
        destinationCity = "New Delhi / IGI Airport",
        distanceKm = 165,
        oneWayFareInr = 2199L,
        roundTripFareInr = 3699L,
        estimatedDurationLabel = "3h 55m"
    ),
    OutstationRouteConfig(
        id = "out_bareilly",
        destinationCity = "Bareilly",
        distanceKm = 175,
        oneWayFareInr = 2299L,
        roundTripFareInr = 3899L,
        estimatedDurationLabel = "4h 10m"
    ),
    OutstationRouteConfig(
        id = "out_agra",
        destinationCity = "Agra",
        distanceKm = 295,
        oneWayFareInr = 3799L,
        roundTripFareInr = 6299L,
        estimatedDurationLabel = "6h 00m"
    )
)

fun defaultBijnorDemandHotspots(): List<DemandHotspotConfig> = listOf(
    DemandHotspotConfig(
        id = "hs_station",
        name = "Bijnor Railway Station",
        areaNote = "Morning & evening train arrivals",
        lat = 29.3736,
        lng = 78.1338,
        baseDemandLevel = "HIGH",
        peakHoursHint = "6 AM – 10 AM • 5 PM – 9 PM"
    ),
    DemandHotspotConfig(
        id = "hs_bus_stand",
        name = "Roadways Bus Stand",
        areaNote = "Inter-city passengers & commuters",
        lat = 29.3709,
        lng = 78.1375,
        baseDemandLevel = "HIGH",
        peakHoursHint = "7 AM – 12 PM • 4 PM – 8 PM"
    ),
    DemandHotspotConfig(
        id = "hs_shakti_chowk",
        name = "Shakti Chowk • Civil Lines",
        areaNote = "Offices, banks & coaching hubs",
        lat = 29.3761,
        lng = 78.1362,
        baseDemandLevel = "MEDIUM",
        peakHoursHint = "9 AM – 1 PM • 5 PM – 8 PM"
    ),
    DemandHotspotConfig(
        id = "hs_hospital",
        name = "District Hospital Bijnor",
        areaNote = "OPD visits & urgent drop-offs",
        lat = 29.3748,
        lng = 78.1410,
        baseDemandLevel = "MEDIUM",
        peakHoursHint = "8 AM – 2 PM • All Day"
    )
)

@Keep
@IgnoreExtraProperties
data class ScheduledRideBooking(
    val id: String = "",
    val passengerUid: String = "",
    val passengerName: String = "",
    val passengerPhone: String = "",
    val bookingCategory: String = BookingCategory.AUTO_FULL.name,
    val vehicleType: String = VehicleType.AUTO.name,
    val pickupAddress: String = "",
    val pickupLat: Double = 29.3724,
    val pickupLng: Double = 78.1367,
    val dropAddress: String = "",
    val dropLat: Double = 29.3760,
    val dropLng: Double = 78.1420,
    val scheduledForMillis: Long = 0L,
    val estimatedFareInr: Long = 0L,
    val notes: String = "",
    val status: String = ServiceBookingStatus.SCHEDULED.wireValue,
    val assignedCaptainUid: String = "",
    val assignedCaptainName: String = "",
    val assignedCaptainPhone: String = "",
    val assignedCaptainVehicle: String = "",
    val paymentMethod: String = "",
    val onlinePaidAmount: Long = 0L,
    val onlinePaymentId: String = "",
    val onlinePaymentGateway: String = "",
    val captainEarningInr: Long = 0L,
    val captainOnlineCreditInr: Long = 0L,
    val captainCashDebitInr: Long = 0L,
    val captainWalletDeltaInr: Long = 0L,
    val sawariCommissionInr: Long = 0L,
    val walletSettledAt: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val isPaidOnline: Boolean
        get() = onlinePaidAmount > 0L || paymentMethod.equals("ONLINE_GATEWAY", ignoreCase = true)

    val paymentMethodDisplayLabel: String
        get() = when {
            onlinePaymentGateway.equals("RAZORPAY", ignoreCase = true) -> "Online (Razorpay)"
            onlinePaymentGateway.equals("SAWARI_QR", ignoreCase = true) -> "Online (Payment Gateway)"
            isPaidOnline -> "Online Paid"
            else -> "Cash"
        }

    val netSettledCaptainEarningInr: Long
        get() = when {
            captainEarningInr > 0L -> captainEarningInr
            captainOnlineCreditInr > 0L -> captainOnlineCreditInr
            captainCashDebitInr > 0L -> (estimatedFareInr - captainCashDebitInr).coerceAtLeast(0L)
            else -> estimatedFareInr.coerceAtLeast(0L)
        }
}

@Keep
@IgnoreExtraProperties
data class ParcelDeliveryOrder(
    val id: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderPhone: String = "",
    val receiverName: String = "",
    val receiverPhone: String = "",
    val pickupAddress: String = "",
    val pickupLat: Double = 0.0,
    val pickupLng: Double = 0.0,
    val dropAddress: String = "",
    val dropLat: Double = 0.0,
    val dropLng: Double = 0.0,
    val distanceKm: Double = 3.0,
    val itemCategory: String = "Documents",
    val vehicleType: String = ParcelVehicleType.BIKE.wireValue,
    val weightKg: Int = 2,
    val weightGrams: Long = 0L,
    val weightLabel: String = "",
    val dimensionsLabel: String = "",
    val instructions: String = "",
    val fareInr: Long = 45L,
    val baseFareInr: Long = 0L,
    val perKmRateInr: Long = 0L,
    val captainEarningInr: Long = 0L,
    val cashCollected: Boolean = false,
    val baseFareDeductedInr: Long = 0L,
    val walletSettledAt: Long = 0L,
    val deliveryOtp: String = "",
    val pickupParcelPhotoBase64: String = "",
    val pickupParcelPhotoAt: Long = 0L,
    val dropParcelPhotoBase64: String = "",
    val dropParcelPhotoAt: Long = 0L,
    val status: String = ServiceBookingStatus.OPEN.wireValue,
    val captainUid: String = "",
    val captainName: String = "",
    val captainPhone: String = "",
    val captainVehicle: String = "",
    val rejectedBy: List<String> = emptyList(),
    val paymentMethod: String = "",
    val onlinePaidAmount: Long = 0L,
    val onlinePaymentId: String = "",
    val onlinePaymentGateway: String = "",
    val captainOnlineCreditInr: Long = 0L,
    val captainCashDebitInr: Long = 0L,
    val captainWalletDeltaInr: Long = 0L,
    val sawariCommissionInr: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun hasExactPickupPin(): Boolean = pickupLat != 0.0 && pickupLng != 0.0
    fun hasExactDropPin(): Boolean = dropLat != 0.0 && dropLng != 0.0

    val isPaidOnline: Boolean
        get() = onlinePaidAmount > 0L || paymentMethod.equals("ONLINE_GATEWAY", ignoreCase = true)

    val paymentMethodDisplayLabel: String
        get() = when {
            onlinePaymentGateway.equals("RAZORPAY", ignoreCase = true) -> "Online (Razorpay)"
            onlinePaymentGateway.equals("SAWARI_QR", ignoreCase = true) -> "Online (Payment Gateway)"
            isPaidOnline -> "Online Paid"
            else -> "Cash"
        }

    val netSettledCaptainEarningInr: Long
        get() = when {
            captainEarningInr > 0L -> captainEarningInr
            captainOnlineCreditInr > 0L -> captainOnlineCreditInr
            baseFareDeductedInr > 0L -> (fareInr - baseFareDeductedInr).coerceAtLeast(0L)
            else -> fareInr.coerceAtLeast(0L)
        }

    val effectiveWeightLabel: String
        get() = weightLabel.ifBlank {
            if (weightGrams > 0L) formatParcelWeightLabel(weightGrams) else "$weightKg kg"
        }

    val effectiveVehicleDisplayName: String
        get() = ParcelVehicleType.fromRaw(vehicleType).displayName

    /**
     * Resolves the platform Base Fare for this parcel:
     * uses the booking-time `baseFareInr` if stored, or falls back to the live Admin `parcelSettings`
     * for legacy parcel orders so base fare is always deducted accurately on cash collection.
     */
    fun effectiveBaseFareInr(parcelSettings: ParcelSettingsConfig = ParcelSettingsConfig()): Long {
        val rawBase = if (baseFareInr > 0L) {
            baseFareInr
        } else {
            parcelSettings.configFor(ParcelVehicleType.fromRaw(vehicleType)).baseFareInr
        }
        return rawBase.coerceIn(0L, fareInr.coerceAtLeast(0L))
    }

    /**
     * Captain's net per-km earning (Total Fare minus Platform Base Fare).
     */
    fun effectiveCaptainEarningInr(parcelSettings: ParcelSettingsConfig = ParcelSettingsConfig()): Long {
        val total = fareInr.coerceAtLeast(0L)
        val platformBase = effectiveBaseFareInr(parcelSettings)
        return (total - platformBase).coerceAtLeast(0L)
    }
}

/**
 * Pure cash-on-delivery settlement breakdown for Parcel orders:
 * - Captain collects full `totalCashCollectedInr` in cash from customer/receiver.
 * - Platform retains `platformBaseFareDebitInr` (deducted from Captain's wallet).
 * - Captain keeps `captainPerKmEarningInr` (the per-kilometer portion of the fare).
 */
data class ParcelCashSettlement(
    val totalCashCollectedInr: Long,
    val platformBaseFareDebitInr: Long,
    val captainPerKmEarningInr: Long,
    val captainNetWalletDeltaInr: Long
)

fun calculateParcelCashSettlement(
    totalFareInr: Long,
    baseFareInr: Long
): ParcelCashSettlement {
    val safeTotal = totalFareInr.coerceAtLeast(0L)
    val safeBaseDebit = baseFareInr.coerceIn(0L, safeTotal)
    val captainPerKm = (safeTotal - safeBaseDebit).coerceAtLeast(0L)
    return ParcelCashSettlement(
        totalCashCollectedInr = safeTotal,
        platformBaseFareDebitInr = safeBaseDebit,
        captainPerKmEarningInr = captainPerKm,
        captainNetWalletDeltaInr = -safeBaseDebit
    )
}

/**
 * Validates that Captain has captured a live Pickup photo of the parcel
 * and entered a 4-digit pickup OTP before marking the parcel picked up.
 * Returns null if valid, or a clear user-facing error message.
 */
fun validateParcelPickupSubmission(
    enteredOtp: String,
    pickupPhotoBase64: String
): String? {
    if (pickupPhotoBase64.trim().isBlank()) {
        return "Please capture a live Pickup photo of the parcel first."
    }
    val cleanOtp = enteredOtp.trim()
    if (cleanOtp.length != 4 || !cleanOtp.all { it.isDigit() }) {
        return "Please enter the valid 4-digit Pickup OTP."
    }
    return null
}

/**
 * Validates that Captain has captured a live Drop / Delivery photo of the parcel
 * before completing delivery and settling cash.
 * Returns null if valid, or a clear user-facing error message.
 */
fun validateParcelDropSubmission(
    dropPhotoBase64: String
): String? {
    if (dropPhotoBase64.trim().isBlank()) {
        return "Please capture a live Drop / Delivery photo of the parcel before completing."
    }
    return null
}

enum class ServiceOrderKind(
    val displayName: String,
    val razorpayPurposeTag: String,
    val rtdbNode: String,
    val feeLogPrefix: String
) {
    PARCEL(
        displayName = "Parcel Delivery",
        razorpayPurposeTag = "PARCEL_ONLINE_PAYMENT",
        rtdbNode = "parcel_deliveries",
        feeLogPrefix = "parcel"
    ),
    SCHEDULED_RIDE(
        displayName = "Scheduled Ride",
        razorpayPurposeTag = "SCHEDULED_RIDE_ONLINE_PAYMENT",
        rtdbNode = "scheduled_rides",
        feeLogPrefix = "scheduled"
    ),
    RENTAL_OUTSTATION(
        displayName = "Rental / Outstation",
        razorpayPurposeTag = "RENTAL_ONLINE_PAYMENT",
        rtdbNode = "rental_outstation_bookings",
        feeLogPrefix = "rental"
    )
}

/**
 * Pure settlement breakdown for Parcel, Scheduled Ride, and Rental / Outstation orders
 * following the Admin-configured `appConfig/operationsSettings` Cash & Online wallet rules
 * (FLAT, PERCENT, or FLAT_PLUS_PERCENT — e.g. ₹2/₹3 platform fee + 10%/20% commission).
 */
data class ServiceOrderSettlementBreakdown(
    val totalFareInr: Long,
    val isOnlinePayment: Boolean,
    val paymentMethodWire: String,
    val paymentGateway: String,
    val sawariDeductionInr: Long,
    val captainNetEarningInr: Long,
    val captainWalletDeltaInr: Long,
    val captainOnlineCreditInr: Long,
    val captainCashDebitInr: Long,
    val ruleSummary: String
)

fun calculateServiceOrderSettlement(
    fareInr: Long,
    isOnlinePayment: Boolean,
    operationsSettings: OperationsSettings = OperationsSettings(),
    paymentGateway: String = if (isOnlinePayment) "RAZORPAY" else "",
    fallbackCashPlatformFeeInr: Long = operationsSettings.effectivePlatformFeeInr
): ServiceOrderSettlementBreakdown {
    val safeFare = fareInr.coerceAtLeast(0L)
    return if (isOnlinePayment) {
        val captainCredit = operationsSettings.resolveOnlineRideCaptainCreditInr(
            onlinePaidAmountInr = safeFare,
            fallbackPlatformFeeInr = operationsSettings.effectivePlatformFeeInr
        )
        val sawariCut = (safeFare - captainCredit).coerceAtLeast(0L)
        ServiceOrderSettlementBreakdown(
            totalFareInr = safeFare,
            isOnlinePayment = true,
            paymentMethodWire = "ONLINE_GATEWAY",
            paymentGateway = paymentGateway.ifBlank { "RAZORPAY" },
            sawariDeductionInr = sawariCut,
            captainNetEarningInr = captainCredit,
            captainWalletDeltaInr = captainCredit,
            captainOnlineCreditInr = captainCredit,
            captainCashDebitInr = 0L,
            ruleSummary = operationsSettings.onlineCreditSummaryLabel()
        )
    } else {
        val cashDebit = operationsSettings.resolveCashRideWalletDebitInr(
            cashAmountInr = safeFare,
            fallbackPlatformFeeInr = fallbackCashPlatformFeeInr
        )
        val captainNet = (safeFare - cashDebit).coerceAtLeast(0L)
        ServiceOrderSettlementBreakdown(
            totalFareInr = safeFare,
            isOnlinePayment = false,
            paymentMethodWire = "CASH",
            paymentGateway = "",
            sawariDeductionInr = cashDebit,
            captainNetEarningInr = captainNet,
            captainWalletDeltaInr = -cashDebit,
            captainOnlineCreditInr = 0L,
            captainCashDebitInr = cashDebit,
            ruleSummary = operationsSettings.cashDebitSummaryLabel(fallbackCashPlatformFeeInr)
        )
    }
}

data class ParcelDeliveryCompletionResult(
    val orderId: String,
    val cashCollectedInr: Long,
    val baseFareDeductedInr: Long,
    val captainNetEarningInr: Long,
    val autoOffDutyTriggered: Boolean = false,
    val projectedCaptainWalletBalanceInr: Long = 0L,
    val maxNegativeLimitInr: Long = DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR,
    val serviceTitle: String = "Parcel Delivery",
    val totalFareInr: Long = cashCollectedInr,
    val isOnlineSettled: Boolean = false,
    val onlinePaidInr: Long = 0L,
    val walletCreditedInr: Long = 0L,
    val sawariCommissionInr: Long = baseFareDeductedInr,
    val paymentMethodLabel: String = "Cash"
)

/**
 * Normalizes Indian mobile numbers for Android's ACTION_DIAL `tel:` URI into E.164 (`+91XXXXXXXXXX`)
 * so Android's dialer never formats bare 10-digit numbers with US parentheses like `(976) 090-0125`.
 */
fun formatIndianDialNumber(rawPhone: String): String {
    val trimmed = rawPhone.trim()
    val digitsOnly = trimmed.filter { it.isDigit() }
    if (digitsOnly.isEmpty()) return ""
    if (digitsOnly.length < 10) return digitsOnly
    return when {
        digitsOnly.length == 10 -> "+91$digitsOnly"
        digitsOnly.length == 11 && digitsOnly.startsWith("0") -> "+91${digitsOnly.drop(1)}"
        digitsOnly.length == 12 && digitsOnly.startsWith("91") -> "+$digitsOnly"
        trimmed.startsWith("+") -> "+$digitsOnly"
        else -> digitsOnly
    }
}

/**
 * Strictly matches a Captain's registered vehicle type against a Parcel order's booked vehicle tier:
 * - Bike parcels -> ONLY Bike captains
 * - E-Ricksha parcels -> ONLY E-Ricksha captains
 * - Mini-Truck parcels -> ONLY Mini-Truck captains
 */
fun doesCaptainMatchParcelOrder(
    captainVehicleRaw: String,
    parcelVehicleRaw: String
): Boolean {
    val parcelTier = ParcelVehicleType.fromRaw(parcelVehicleRaw)
    val captainVehicle = VehicleType.fromRaw(captainVehicleRaw)
    return when (parcelTier) {
        ParcelVehicleType.BIKE -> captainVehicle == VehicleType.BIKE
        ParcelVehicleType.E_RICKSHAW -> captainVehicle == VehicleType.E_RICKSHAW
        ParcelVehicleType.MINI_TRUCK -> captainVehicle == VehicleType.MINI_TRUCK
    }
}

/**
 * Returns open, unrejected, unclaimed parcel orders strictly matching this Captain's vehicle, newest first.
 */
fun filterIncomingParcelsForCaptain(
    parcels: List<ParcelDeliveryOrder>,
    captain: SawariCaptain
): List<ParcelDeliveryOrder> {
    if (captain.isEffectivelySuspended) return emptyList()
    return parcels
        .filter { order ->
            order.status == ServiceBookingStatus.OPEN.wireValue &&
                order.captainUid.isBlank() &&
                !order.rejectedBy.contains(captain.userId) &&
                doesCaptainMatchParcelOrder(captain.vehicleType, order.vehicleType)
        }
        .sortedByDescending { it.createdAt }
}

/**
 * Filters the Captain's visible Parcels tab / open count list so they ONLY see:
 * - Active parcels already assigned to them, OR
 * - Open unclaimed parcels strictly booked for their exact vehicle type.
 */
fun filterVisibleParcelsForCaptain(
    parcels: List<ParcelDeliveryOrder>,
    captain: SawariCaptain
): List<ParcelDeliveryOrder> = parcels.filter { order ->
    order.captainUid == captain.userId ||
        (order.status == ServiceBookingStatus.OPEN.wireValue &&
            order.captainUid.isBlank() &&
            doesCaptainMatchParcelOrder(captain.vehicleType, order.vehicleType))
}

/**
 * Filters Scheduled Rides so Captains ONLY see rides assigned to them or open rides matching their vehicle.
 */
fun filterVisibleScheduledRidesForCaptain(
    rides: List<ScheduledRideBooking>,
    captain: SawariCaptain
): List<ScheduledRideBooking> {
    val captainVehicle = VehicleType.fromRaw(captain.vehicleType)
    return rides.filter { ride ->
        ride.assignedCaptainUid == captain.userId ||
            (ride.status == ServiceBookingStatus.SCHEDULED.wireValue &&
                ride.assignedCaptainUid.isBlank() &&
                BookingCategory.fromRaw(ride.bookingCategory, ride.vehicleType).captainVehicleType == captainVehicle)
    }
}

/**
 * Filters Hourly Rental & Outstation bookings so Captains ONLY see bookings assigned to them or open bookings matching their vehicle.
 */
fun filterVisibleRentalsForCaptain(
    bookings: List<RentalOutstationBooking>,
    captain: SawariCaptain
): List<RentalOutstationBooking> {
    val captainVehicle = VehicleType.fromRaw(captain.vehicleType)
    return bookings.filter { booking ->
        booking.captainUid == captain.userId ||
            (booking.status == ServiceBookingStatus.OPEN.wireValue &&
                booking.captainUid.isBlank() &&
                VehicleType.fromRaw(booking.vehicleType) == captainVehicle)
    }
}

@Keep
@IgnoreExtraProperties
data class RentalOutstationBooking(
    val id: String = "",
    val passengerUid: String = "",
    val passengerName: String = "",
    val passengerPhone: String = "",
    val tripMode: String = TRIP_MODE_RENTAL,
    val packageTitle: String = "",
    val vehicleType: String = VehicleType.AUTO.name,
    val pickupAddress: String = "",
    val dropAddress: String = "",
    val destinationCity: String = "",
    val durationHours: Int = 2,
    val includedKm: Int = 20,
    val scheduledForMillis: Long = 0L,
    val fareInr: Long = 249L,
    val roundTrip: Boolean = false,
    val notes: String = "",
    val status: String = ServiceBookingStatus.OPEN.wireValue,
    val captainUid: String = "",
    val captainName: String = "",
    val captainPhone: String = "",
    val captainVehicle: String = "",
    val paymentMethod: String = "",
    val onlinePaidAmount: Long = 0L,
    val onlinePaymentId: String = "",
    val onlinePaymentGateway: String = "",
    val captainEarningInr: Long = 0L,
    val captainOnlineCreditInr: Long = 0L,
    val captainCashDebitInr: Long = 0L,
    val captainWalletDeltaInr: Long = 0L,
    val sawariCommissionInr: Long = 0L,
    val walletSettledAt: Long = 0L,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val isPaidOnline: Boolean
        get() = onlinePaidAmount > 0L || paymentMethod.equals("ONLINE_GATEWAY", ignoreCase = true)

    val paymentMethodDisplayLabel: String
        get() = when {
            onlinePaymentGateway.equals("RAZORPAY", ignoreCase = true) -> "Online (Razorpay)"
            onlinePaymentGateway.equals("SAWARI_QR", ignoreCase = true) -> "Online (Payment Gateway)"
            isPaidOnline -> "Online Paid"
            else -> "Cash"
        }

    val netSettledCaptainEarningInr: Long
        get() = when {
            captainEarningInr > 0L -> captainEarningInr
            captainOnlineCreditInr > 0L -> captainOnlineCreditInr
            captainCashDebitInr > 0L -> (fareInr - captainCashDebitInr).coerceAtLeast(0L)
            else -> fareInr.coerceAtLeast(0L)
        }
}

data class CaptainDailyGoalProgress(
    val todayEarningsInr: Long,
    val todayCompletedRides: Int,
    val goalInr: Long,
    val progressFraction: Float,
    val remainingInr: Long,
    val isGoalReached: Boolean
)

/**
 * Formats any gram weight (starting from 1 g, with no upper limit) cleanly as "250 g", "1.5 kg", or "250 kg".
 */
fun formatParcelWeightLabel(weightGrams: Long): String {
    val safeGrams = weightGrams.coerceAtLeast(1L)
    if (safeGrams < 1000L) return "$safeGrams g"
    if (safeGrams % 1000L == 0L) return "${safeGrams / 1000L} kg"
    val kg = safeGrams / 1000.0
    val formatted = String.format(java.util.Locale.US, "%.2f", kg)
        .trimEnd('0')
        .trimEnd('.')
    return "$formatted kg"
}

/**
 * Parses a custom parcel weight string in grams or kilograms into total grams (>= 1 g) with NO upper limit.
 */
fun parseParcelWeightToGrams(rawInput: String, unit: ParcelWeightUnit): Long? {
    val parsed = rawInput.trim().toDoubleOrNull() ?: return null
    if (!parsed.isFinite() || parsed <= 0.0) return null
    val grams = when (unit) {
        ParcelWeightUnit.GRAMS -> parsed.roundToLong()
        ParcelWeightUnit.KILOGRAMS -> (parsed * 1000.0).roundToLong()
    }
    return grams.takeIf { it >= 1L }
}

/**
 * Parses positive parcel dimensions (Length × Width × Height) in centimeters or inches.
 */
fun parseParcelDimensions(
    lengthRaw: String,
    widthRaw: String,
    heightRaw: String,
    unit: ParcelDimensionUnit
): ParcelDimensions? {
    val l = lengthRaw.trim().toDoubleOrNull() ?: return null
    val w = widthRaw.trim().toDoubleOrNull() ?: return null
    val h = heightRaw.trim().toDoubleOrNull() ?: return null
    if (!l.isFinite() || !w.isFinite() || !h.isFinite()) return null
    if (l <= 0.0 || w <= 0.0 || h <= 0.0) return null
    return ParcelDimensions(length = l, width = w, height = h, unit = unit)
}

private fun Any?.toOptionalLong(): Long? = when (this) {
    is Long -> this
    is Int -> this.toLong()
    is Double -> this.roundToLong()
    is Float -> this.toDouble().roundToLong()
    is Number -> this.toLong()
    is String -> this.trim().toDoubleOrNull()?.roundToLong()
    else -> null
}

private fun Any?.toOptionalDouble(): Double? = when (this) {
    is Double -> this.takeIf { it.isFinite() }
    is Float -> this.toDouble().takeIf { it.isFinite() }
    is Long -> this.toDouble()
    is Int -> this.toDouble()
    is Number -> this.toDouble().takeIf { it.isFinite() }
    is String -> this.trim().toDoubleOrNull()?.takeIf { it.isFinite() }
    else -> null
}

private fun Any?.toOptionalBoolean(): Boolean? = when (this) {
    is Boolean -> this
    is Long -> this != 0L
    is Int -> this != 0
    is String -> when (this.trim().lowercase()) {
        "true", "1", "yes", "on", "enabled" -> true
        "false", "0", "no", "off", "disabled" -> false
        else -> null
    }
    else -> null
}

@Suppress("UNCHECKED_CAST")
private fun Map<String, Any?>.childMap(vararg keys: String): Map<String, Any?>? {
    for (key in keys) {
        val v = this[key] as? Map<*, *> ?: continue
        return v.entries.mapNotNull { (k, value) ->
            val keyStr = k?.toString() ?: return@mapNotNull null
            keyStr to value
        }.toMap()
    }
    return null
}

private fun firstBoolIn(maps: List<Map<String, Any?>>, keys: List<String>): Boolean? {
    for (m in maps) {
        for (k in keys) {
            m[k].toOptionalBoolean()?.let { return it }
        }
    }
    return null
}

private fun firstLongIn(maps: List<Map<String, Any?>>, keys: List<String>): Long? {
    for (m in maps) {
        for (k in keys) {
            m[k].toOptionalLong()?.let { return it }
        }
    }
    return null
}

private fun firstDoubleIn(maps: List<Map<String, Any?>>, keys: List<String>): Double? {
    for (m in maps) {
        for (k in keys) {
            m[k].toOptionalDouble()?.let { return it }
        }
    }
    return null
}

/**
 * Pure Firebase `featureSettings` parser for Parcel Booking vehicle pricing & validation thresholds.
 * Supports BOTH nested structures (`parcelVehicles/{bike, eRickshaw, miniTruck}`, `parcelSettings/...`,
 * `parcelTiers/...`, `parcelConfig/...`, `parcelBike/...`) AND flat camelCase/snake_case keys
 * directly under `featureSettings` so any Admin Panel schema syncs instantly.
 */
fun resolveParcelSettingsFromMaps(
    featureMaps: List<Map<String, Any?>>,
    legacyBaseFareInr: Long? = null,
    legacyPerKmInr: Long? = null
): ParcelSettingsConfig {
    val nonEmptyRoots = featureMaps.filter { it.isNotEmpty() }

    fun tierSubMaps(nestedAliases: List<String>, directAliases: List<String>): List<Map<String, Any?>> {
        val result = mutableListOf<Map<String, Any?>>()
        for (root in nonEmptyRoots) {
            val containerKeys = listOf("parcelVehicles", "parcel_vehicles", "parcelTiers", "parcel_tiers", "parcelSettings", "parcel_settings", "parcelConfig", "parcel_config")
            for (cKey in containerKeys) {
                val container = root.childMap(cKey) ?: continue
                for (alias in nestedAliases) {
                    container.childMap(alias)?.let { result.add(it) }
                }
            }
            for (dAlias in directAliases) {
                root.childMap(dAlias)?.let { result.add(it) }
            }
        }
        return result
    }

    fun parseTier(
        defaults: ParcelVehicleTierConfig,
        nestedAliases: List<String>,
        directAliases: List<String>,
        flatPrefixes: List<String>,
        fallbackBaseFareInr: Long? = null,
        fallbackPerKmInr: Long? = null
    ): ParcelVehicleTierConfig {
        val nested = tierSubMaps(nestedAliases, directAliases)

        fun flatKeys(vararg suffixes: String): List<String> = flatPrefixes.flatMap { prefix ->
            suffixes.map { suffix -> "$prefix$suffix" }
        }

        val enabled = firstBoolIn(nested, listOf("enabled", "isEnabled", "is_enabled", "active", "isActive", "is_active"))
            ?: firstBoolIn(nonEmptyRoots, flatKeys("Enabled", "_enabled", "Active", "_active"))
            ?: defaults.enabled

        val baseFare = (firstLongIn(nested, listOf("baseFareInr", "baseFare", "base_fare_inr", "base_fare"))
            ?: firstLongIn(nonEmptyRoots, flatKeys("BaseFareInr", "BaseFare", "_base_fare_inr", "_base_fare"))
            ?: fallbackBaseFareInr
            ?: defaults.baseFareInr).coerceAtLeast(10L)

        val perKm = (firstLongIn(nested, listOf("perKmInr", "perKmRateInr", "perKm", "per_km_inr", "per_km_rate", "per_km"))
            ?: firstLongIn(nonEmptyRoots, flatKeys("PerKmInr", "PerKmRateInr", "PerKm", "_per_km_inr", "_per_km_rate", "_per_km"))
            ?: fallbackPerKmInr
            ?: defaults.perKmInr).coerceAtLeast(2L)

        val weightSurcharge = (firstLongIn(nested, listOf("weightSurchargePerKgInr", "weightSurchargePerKg", "extraKgRateInr", "weight_surcharge_per_kg_inr", "weight_surcharge_per_kg"))
            ?: firstLongIn(nonEmptyRoots, flatKeys("WeightSurchargePerKgInr", "WeightSurchargePerKg", "_weight_surcharge_per_kg"))
            ?: defaults.weightSurchargePerKgInr).coerceAtLeast(0L)

        val freeWeightKg = (firstDoubleIn(nested, listOf("freeWeightKg", "includedWeightKg", "free_weight_kg"))
            ?: firstDoubleIn(nonEmptyRoots, flatKeys("FreeWeightKg", "_free_weight_kg"))
            ?: defaults.freeWeightKg).coerceAtLeast(0.0)

        val maxWeightKg = (firstDoubleIn(nested, listOf("maxWeightKg", "maxWeight", "max_weight_kg", "weightLimitKg", "weight_limit_kg"))
            ?: firstDoubleIn(nonEmptyRoots, flatKeys("MaxWeightKg", "MaxWeight", "_max_weight_kg"))
            ?: defaults.maxWeightKg).coerceAtLeast(0.0)

        val maxLengthCm = (firstDoubleIn(nested, listOf("maxLengthCm", "lengthCm", "max_length_cm"))
            ?: firstDoubleIn(nonEmptyRoots, flatKeys("MaxLengthCm", "_max_length_cm"))
            ?: defaults.maxLengthCm).coerceAtLeast(0.0)
        val maxWidthCm = (firstDoubleIn(nested, listOf("maxWidthCm", "widthCm", "max_width_cm"))
            ?: firstDoubleIn(nonEmptyRoots, flatKeys("MaxWidthCm", "_max_width_cm"))
            ?: defaults.maxWidthCm).coerceAtLeast(0.0)
        val maxHeightCm = (firstDoubleIn(nested, listOf("maxHeightCm", "heightCm", "max_height_cm"))
            ?: firstDoubleIn(nonEmptyRoots, flatKeys("MaxHeightCm", "_max_height_cm"))
            ?: defaults.maxHeightCm).coerceAtLeast(0.0)

        val maxLengthIn = (firstDoubleIn(nested, listOf("maxLengthIn", "maxLengthInches", "lengthIn", "max_length_in", "max_length_inches"))
            ?: firstDoubleIn(nonEmptyRoots, flatKeys("MaxLengthIn", "MaxLengthInches", "_max_length_in", "_max_length_inches"))
            ?: defaults.maxLengthIn).coerceAtLeast(0.0)
        val maxWidthIn = (firstDoubleIn(nested, listOf("maxWidthIn", "maxWidthInches", "widthIn", "max_width_in", "max_width_inches"))
            ?: firstDoubleIn(nonEmptyRoots, flatKeys("MaxWidthIn", "MaxWidthInches", "_max_width_in", "_max_width_inches"))
            ?: defaults.maxWidthIn).coerceAtLeast(0.0)
        val maxHeightIn = (firstDoubleIn(nested, listOf("maxHeightIn", "maxHeightInches", "heightIn", "max_height_in", "max_height_inches"))
            ?: firstDoubleIn(nonEmptyRoots, flatKeys("MaxHeightIn", "MaxHeightInches", "_max_height_in", "_max_height_inches"))
            ?: defaults.maxHeightIn).coerceAtLeast(0.0)

        return ParcelVehicleTierConfig(
            enabled = enabled,
            baseFareInr = baseFare,
            perKmInr = perKm,
            weightSurchargePerKgInr = weightSurcharge,
            freeWeightKg = freeWeightKg,
            maxWeightKg = maxWeightKg,
            maxLengthCm = maxLengthCm,
            maxWidthCm = maxWidthCm,
            maxHeightCm = maxHeightCm,
            maxLengthIn = maxLengthIn,
            maxWidthIn = maxWidthIn,
            maxHeightIn = maxHeightIn
        )
    }

    val bikeCfg = parseTier(
        defaults = defaultParcelBikeConfig(),
        nestedAliases = listOf("bike", "BIKE", "twoWheeler", "two_wheeler"),
        directAliases = listOf("parcelBike", "parcel_bike"),
        flatPrefixes = listOf("parcelBike", "parcel_bike", "bikeParcel", "bike_parcel"),
        fallbackBaseFareInr = legacyBaseFareInr,
        fallbackPerKmInr = legacyPerKmInr
    )

    val eRickshawCfg = parseTier(
        defaults = defaultParcelERickshawConfig(),
        nestedAliases = listOf("eRickshaw", "e_rickshaw", "E_RICKSHAW", "eRicksha", "ericksha", "erickshaw", "e-ricksha", "e-rickshaw"),
        directAliases = listOf("parcelERickshaw", "parcelERicksha", "parcel_e_rickshaw", "parcel_ericksha"),
        flatPrefixes = listOf("parcelERickshaw", "parcelERicksha", "parcelErickshaw", "parcelEricksha", "parcel_e_rickshaw", "parcel_ericksha")
    )

    val miniTruckCfg = parseTier(
        defaults = defaultParcelMiniTruckConfig(),
        nestedAliases = listOf("miniTruck", "mini_truck", "MINI_TRUCK", "minitruck", "mini-truck", "truck"),
        directAliases = listOf("parcelMiniTruck", "parcel_mini_truck", "parcelTruck"),
        flatPrefixes = listOf("parcelMiniTruck", "parcelMinitruck", "parcel_mini_truck", "parcelTruck", "parcel_truck")
    )

    return ParcelSettingsConfig(
        bike = bikeCfg,
        eRickshaw = eRickshawCfg,
        miniTruck = miniTruckCfg
    )
}

private fun ParcelVehicleTierConfig.fitsDimensions(dimensions: ParcelDimensions): Boolean {
    val maxTriple = when (dimensions.unit) {
        ParcelDimensionUnit.CM -> if (!hasCmCap) return true else listOf(maxLengthCm, maxWidthCm, maxHeightCm)
        ParcelDimensionUnit.INCHES -> if (!hasInchesCap) return true else listOf(maxLengthIn, maxWidthIn, maxHeightIn)
    }
    val sortedMax = maxTriple
        .map { if (it <= 0.0) Double.POSITIVE_INFINITY else it }
        .sortedDescending()
    val sortedParcel = listOf(dimensions.length, dimensions.width, dimensions.height).sortedDescending()
    return sortedParcel[0] <= sortedMax[0] &&
        sortedParcel[1] <= sortedMax[1] &&
        sortedParcel[2] <= sortedMax[2]
}

private fun ParcelVehicleTierConfig.fitsWeight(weightKgExact: Double): Boolean =
    !hasWeightCap || weightKgExact <= maxWeightKg

/**
 * Dynamic tiered parcel vehicle eligibility engine driven directly by Firebase `featureSettings` (`ParcelSettingsConfig`):
 * - Tier 1 (Bike ONLY): enabled AND fits Admin-configured Bike max weight & cm/in dimension thresholds
 * - Tier 2 (E-Ricksha ONLY): does not qualify for Bike, AND enabled AND fits Admin-configured E-Ricksha max weight & cm/in dimension thresholds
 * - Tier 3 (Mini-Truck ONLY): does not qualify for Bike/E-Ricksha, AND enabled AND fits Admin-configured Mini-Truck limits (unlimited by default)
 * - Returns `eligibleVehicle = null` if Admin disabled all qualifying tiers or the cargo exceeds even Mini-Truck's Admin-configured cap.
 */
fun resolveParcelVehicleTier(
    weightGrams: Long,
    dimensions: ParcelDimensions,
    parcelSettings: ParcelSettingsConfig = ParcelSettingsConfig()
): ParcelVehicleTierResult {
    val weightKgExact = weightGrams.coerceAtLeast(1L) / 1000.0
    val unit = dimensions.unit

    val bike = parcelSettings.bike
    if (bike.enabled && bike.fitsWeight(weightKgExact) && bike.fitsDimensions(dimensions)) {
        return ParcelVehicleTierResult(
            eligibleVehicle = ParcelVehicleType.BIKE,
            tierReason = "Fits Bike limits (${bike.formatMaxWeightLabel()} & up to ${bike.formatMaxDimensionsLabel(unit)})"
        )
    }

    val eRickshaw = parcelSettings.eRickshaw
    if (eRickshaw.enabled && eRickshaw.fitsWeight(weightKgExact) && eRickshaw.fitsDimensions(dimensions)) {
        return ParcelVehicleTierResult(
            eligibleVehicle = ParcelVehicleType.E_RICKSHAW,
            tierReason = "Mid-size E-Ricksha (${eRickshaw.formatMaxWeightLabel()} & up to ${eRickshaw.formatMaxDimensionsLabel(unit)})"
        )
    }

    val miniTruck = parcelSettings.miniTruck
    if (miniTruck.enabled && miniTruck.fitsWeight(weightKgExact) && miniTruck.fitsDimensions(dimensions)) {
        val limitSummary = if (miniTruck.hasWeightCap || miniTruck.hasCmCap || miniTruck.hasInchesCap) {
            "up to ${miniTruck.formatMaxWeightLabel()} & ${miniTruck.formatMaxDimensionsLabel(unit)}"
        } else {
            "Heavy / oversized cargo"
        }
        return ParcelVehicleTierResult(
            eligibleVehicle = ParcelVehicleType.MINI_TRUCK,
            tierReason = "$limitSummary — Mini-Truck assigned"
        )
    }

    if (!bike.enabled && !eRickshaw.enabled && !miniTruck.enabled) {
        return ParcelVehicleTierResult(
            eligibleVehicle = null,
            tierReason = "All parcel delivery vehicles are currently paused by Admin."
        )
    }

    return ParcelVehicleTierResult(
        eligibleVehicle = null,
        tierReason = "Parcel exceeds maximum cargo limits configured by Admin (${miniTruck.formatMaxWeightLabel()}, ${miniTruck.formatMaxDimensionsLabel(unit)})."
    )
}

/**
 * Direct Admin-synced parcel fare calculator:
 *   Total Fare = ceil(Base Fare + Total Distance km × Per-km Rate)
 * Weight and dimensions determine the eligible vehicle tier (Bike / E-Ricksha / Mini-Truck),
 * with no hidden weight surcharges or free-km deductions, while keeping progressive ordering (Bike < E-Ricksha < Mini-Truck).
 */
fun calculateParcelDeliveryFareInr(
    distanceKm: Double,
    weightGrams: Long,
    vehicleType: ParcelVehicleType = ParcelVehicleType.BIKE,
    parcelSettings: ParcelSettingsConfig = ParcelSettingsConfig()
): Long {
    val safeDistance = distanceKm.coerceIn(0.0, 200.0)

    fun directFare(baseInr: Long, perKmInr: Long): Long {
        val raw = baseInr.toDouble() + (safeDistance * perKmInr.toDouble())
        return ceil(raw - 1e-9).toLong().coerceAtLeast(baseInr)
    }

    val bike = parcelSettings.bike
    val bikeBase = bike.baseFareInr.coerceAtLeast(10L)
    val bikePerKm = bike.perKmInr.coerceAtLeast(2L)
    val bikeFare = directFare(bikeBase, bikePerKm)
    if (vehicleType == ParcelVehicleType.BIKE) return bikeFare

    val eRick = parcelSettings.eRickshaw
    val eBase = eRick.baseFareInr.coerceAtLeast(15L)
    val ePerKm = eRick.perKmInr.coerceAtLeast(3L)
    val rawERickshawFare = directFare(eBase, ePerKm)
    val eRickshawFare = if (rawERickshawFare <= bikeFare) bikeFare + 1L else rawERickshawFare
    if (vehicleType == ParcelVehicleType.E_RICKSHAW) return eRickshawFare

    val truck = parcelSettings.miniTruck
    val truckBase = truck.baseFareInr.coerceAtLeast(25L)
    val truckPerKm = truck.perKmInr.coerceAtLeast(5L)
    val rawTruckFare = directFare(truckBase, truckPerKm)
    return if (rawTruckFare <= eRickshawFare) eRickshawFare + 1L else rawTruckFare
}

/**
 * Legacy-compatible overload using explicit Bike base/per-km overrides (deriving proportional E-Ricksha & Mini-Truck rates).
 */
fun calculateParcelDeliveryFareInr(
    distanceKm: Double,
    weightGrams: Long,
    vehicleType: ParcelVehicleType,
    baseFareInr: Long,
    perKmInr: Long
): Long {
    val safeBase = baseFareInr.coerceAtLeast(15L)
    val safePerKm = perKmInr.coerceAtLeast(3L)
    val derivedSettings = ParcelSettingsConfig(
        bike = defaultParcelBikeConfig().copy(baseFareInr = safeBase, perKmInr = safePerKm),
        eRickshaw = defaultParcelERickshawConfig().copy(
            baseFareInr = maxOf(safeBase + 45L, 70L),
            perKmInr = safePerKm + 5L
        ),
        miniTruck = defaultParcelMiniTruckConfig().copy(
            baseFareInr = maxOf(safeBase * 8L, 200L),
            perKmInr = safePerKm * 3L
        )
    )
    return calculateParcelDeliveryFareInr(
        distanceKm = distanceKm,
        weightGrams = weightGrams,
        vehicleType = vehicleType,
        parcelSettings = derivedSettings
    )
}

/**
 * Backward-compatible integer-kg overload with no upper weight cap.
 */
fun calculateParcelDeliveryFareInr(
    distanceKm: Double,
    weightKg: Int,
    baseFareInr: Long = DEFAULT_PARCEL_BASE_FARE_INR,
    perKmInr: Long = DEFAULT_PARCEL_PER_KM_INR
): Long = calculateParcelDeliveryFareInr(
    distanceKm = distanceKm,
    weightGrams = weightKg.coerceAtLeast(1).toLong() * 1000L,
    vehicleType = ParcelVehicleType.BIKE,
    baseFareInr = baseFareInr,
    perKmInr = perKmInr
)

data class HourlyRentalQuote(
    val vehicleType: VehicleType,
    val packageFareInr: Long,
    val extraKmRateInr: Long,
    val extraHourRateInr: Long,
    val hourlyRateSummary: String
)

/**
 * Distinct Hourly Rental pricing for E-Ricksha, Auto, and Car (Mini Cab).
 */
fun calculateHourlyRentalQuote(
    pkg: RentalPackageConfig,
    vehicleType: VehicleType
): HourlyRentalQuote {
    val safeHours = pkg.hours.coerceAtLeast(1)
    return when (vehicleType) {
        VehicleType.E_RICKSHAW -> {
            val fare = (((pkg.fareInr * 0.72).roundToLong() + 2L) / 5L * 5L).coerceAtLeast(120L)
            val extraKm = (pkg.extraKmRateInr - 4L).coerceAtLeast(7L)
            val extraHr = 60L
            HourlyRentalQuote(
                vehicleType = VehicleType.E_RICKSHAW,
                packageFareInr = fare,
                extraKmRateInr = extraKm,
                extraHourRateInr = extraHr,
                hourlyRateSummary = "₹${fare / safeHours}/hr • Extra ₹$extraKm/km • ₹$extraHr/hr"
            )
        }
        VehicleType.MINI_CAB -> {
            val fare = (((pkg.fareInr * 1.65).roundToLong() + 5L) / 10L * 10L).coerceAtLeast(350L)
            val extraKm = (pkg.extraKmRateInr + 6L).coerceAtLeast(16L)
            val extraHr = 160L
            HourlyRentalQuote(
                vehicleType = VehicleType.MINI_CAB,
                packageFareInr = fare,
                extraKmRateInr = extraKm,
                extraHourRateInr = extraHr,
                hourlyRateSummary = "₹${fare / safeHours}/hr • Extra ₹$extraKm/km • ₹$extraHr/hr"
            )
        }
        else -> {
            val fare = pkg.fareInr.coerceAtLeast(180L)
            val extraKm = pkg.extraKmRateInr.coerceAtLeast(10L)
            val extraHr = 95L
            HourlyRentalQuote(
                vehicleType = VehicleType.AUTO,
                packageFareInr = fare,
                extraKmRateInr = extraKm,
                extraHourRateInr = extraHr,
                hourlyRateSummary = "₹${fare / safeHours}/hr • Extra ₹$extraKm/km • ₹$extraHr/hr"
            )
        }
    }
}

data class DynamicOutstationQuote(
    val destinationLabel: String,
    val oneWayDistanceKm: Int,
    val billableDistanceKm: Int,
    val estimatedDurationLabel: String,
    val fareInr: Long,
    val perKmRateInr: Long,
    val matchedFromRouteList: Boolean,
    val isCustomManualEstimate: Boolean
)

private val knownManualOutstationDistancesKm: List<Pair<String, Pair<String, Int>>> = listOf(
    "new delhi" to ("New Delhi" to 165),
    "igi airport" to ("New Delhi / IGI Airport" to 175),
    "delhi" to ("Delhi" to 165),
    "gurugram" to ("Gurugram" to 195),
    "gurgaon" to ("Gurugram" to 195),
    "faridabad" to ("Faridabad" to 185),
    "greater noida" to ("Greater Noida" to 160),
    "noida" to ("Noida" to 152),
    "ghaziabad" to ("Ghaziabad" to 135),
    "dehradun" to ("Dehradun" to 138),
    "mussoorie" to ("Mussoorie" to 170),
    "rishikesh" to ("Rishikesh" to 115),
    "haridwar" to ("Haridwar" to 90),
    "roorkee" to ("Roorkee" to 82),
    "kotdwar" to ("Kotdwar" to 60),
    "lansdowne" to ("Lansdowne" to 100),
    "nainital" to ("Nainital" to 165),
    "haldwani" to ("Haldwani" to 145),
    "corbett" to ("Jim Corbett" to 105),
    "kashipur" to ("Kashipur" to 95),
    "rudrapur" to ("Rudrapur" to 135),
    "rampur" to ("Rampur" to 110),
    "bareilly" to ("Bareilly" to 175),
    "moradabad" to ("Moradabad" to 86),
    "amroha" to ("Amroha" to 76),
    "gajraula" to ("Gajraula" to 68),
    "sambhal" to ("Sambhal" to 108),
    "hapur" to ("Hapur" to 105),
    "bulandshahr" to ("Bulandshahr" to 140),
    "aligarh" to ("Aligarh" to 190),
    "mathura" to ("Mathura" to 265),
    "agra" to ("Agra" to 295),
    "lucknow" to ("Lucknow" to 415),
    "kanpur" to ("Kanpur" to 405),
    "chandigarh" to ("Chandigarh" to 235),
    "jaipur" to ("Jaipur" to 425),
    "saharanpur" to ("Saharanpur" to 118),
    "muzaffarnagar" to ("Muzaffarnagar" to 62),
    "meerut" to ("Meerut" to 75)
)

fun formatOutstationDuration(distanceKm: Int): String {
    val totalMinutes = ((distanceKm.coerceAtLeast(10) / 45.0) * 60.0).roundToLong().coerceAtLeast(25L)
    val hrs = totalMinutes / 60L
    val mins = totalMinutes % 60L
    return when {
        hrs == 0L -> "$mins mins"
        mins == 0L -> "${hrs}h"
        else -> "${hrs}h ${mins}m"
    }
}

/**
 * Dynamically calculates Outstation fare from either a selected dropdown route OR a manual drop location.
 */
fun calculateDynamicOutstationQuote(
    selectedRoute: OutstationRouteConfig?,
    manualDropAddress: String,
    manualDistanceKm: Int,
    availableRoutes: List<OutstationRouteConfig>,
    vehicleType: VehicleType,
    isRoundTrip: Boolean
): DynamicOutstationQuote? {
    val isCar = vehicleType == VehicleType.MINI_CAB

    fun fareFromRoute(route: OutstationRouteConfig): DynamicOutstationQuote {
        val base = if (isRoundTrip) route.roundTripFareInr else route.oneWayFareInr
        val fare = if (isCar) {
            ((base * 1.45).roundToLong() / 10L * 10L).coerceAtLeast(350L)
        } else {
            base.coerceAtLeast(249L)
        }
        val billableKm = route.distanceKm * if (isRoundTrip) 2 else 1
        return DynamicOutstationQuote(
            destinationLabel = route.destinationCity,
            oneWayDistanceKm = route.distanceKm,
            billableDistanceKm = billableKm,
            estimatedDurationLabel = route.estimatedDurationLabel,
            fareInr = fare,
            perKmRateInr = if (isCar) {
                if (isRoundTrip) 15L else 18L
            } else {
                if (isRoundTrip) 10L else 13L
            },
            matchedFromRouteList = true,
            isCustomManualEstimate = false
        )
    }

    if (selectedRoute != null) {
        return fareFromRoute(selectedRoute)
    }

    val cleanedDrop = manualDropAddress.trim()
    if (cleanedDrop.isBlank()) return null

    val lowerDrop = cleanedDrop.lowercase()
    val matchedRoute = availableRoutes
        .sortedByDescending { it.destinationCity.length }
        .firstOrNull { route ->
            val cityKey = route.destinationCity.trim().lowercase()
            cityKey.isNotBlank() && (
                lowerDrop.contains(cityKey) ||
                    cityKey.split("/", " ").any { token -> token.length >= 4 && lowerDrop.contains(token) }
                )
        }
    if (matchedRoute != null) {
        return fareFromRoute(matchedRoute)
    }

    val matchedKnownCity = knownManualOutstationDistancesKm
        .firstOrNull { (keyword, _) -> lowerDrop.contains(keyword) }

    val (destLabel, distKm, isCustomFallback) = if (matchedKnownCity != null) {
        Triple(matchedKnownCity.second.first, matchedKnownCity.second.second, false)
    } else {
        val compactLabel = cleanedDrop
            .split(",", "-")
            .firstOrNull { it.trim().isNotBlank() }
            ?.trim()
            ?.take(42)
            ?: cleanedDrop.take(42)
        Triple(compactLabel, manualDistanceKm.coerceIn(15, 1000), true)
    }

    val billableKm = distKm * if (isRoundTrip) 2 else 1
    val perKm = if (isCar) {
        if (isRoundTrip) 15L else 18L
    } else {
        if (isRoundTrip) 10L else 13L
    }
    val baseFee = if (isCar) 240L else 120L
    val minFare = if (isCar) 390L else 240L
    val dynamicFare = (((baseFee + billableKm * perKm) + 5L) / 10L * 10L).coerceAtLeast(minFare)

    return DynamicOutstationQuote(
        destinationLabel = destLabel,
        oneWayDistanceKm = distKm,
        billableDistanceKm = billableKm,
        estimatedDurationLabel = formatOutstationDuration(distKm),
        fareInr = dynamicFare,
        perKmRateInr = perKm,
        matchedFromRouteList = false,
        isCustomManualEstimate = isCustomFallback
    )
}

data class OutstationAutoDetectMatch(
    val cityLabel: String,
    val matchedRoute: OutstationRouteConfig?
)

private val bijnorCityRoadLandmarkPhrases: List<String> = listOf(
    "chandpur chungi",
    "najibabad road",
    "nagina road",
    "meerut road",
    "dhampur road",
    "kiratpur road",
    "haldaur road",
    "haridwar road",
    "dehradun road",
    "delhi road",
    "bairaj road",
    "muzaffarnagar road",
    "moradabad road",
    "noorpur road",
    "nehtaur road",
    "chandpur road",
    "seohara road",
    "kotdwar road"
)

private val bijnorDistrictLocalTowns: Set<String> = setOf(
    "bijnor",
    "kiratpur",
    "nehtaur",
    "nagina",
    "chandpur",
    "najibabad",
    "noorpur",
    "dhampur",
    "afzalgarh",
    "mandawar",
    "seohara",
    "haldaur",
    "bairaj",
    "sherkot",
    "barhapur",
    "nangal",
    "jalalabad",
    "sahaspur",
    "jhalu",
    "tajpur",
    "raja ka tajpur",
    "kotwali",
    "kotwali dehat"
)

private fun containsWholeWord(text: String, keyword: String): Boolean {
    if (keyword.isBlank()) return false
    val pattern = Regex("(^|[^a-z0-9])${Regex.escape(keyword)}([^a-z0-9]|$)")
    return pattern.containsMatchIn(text)
}

/**
 * Detects whether a user's Rental drop location clearly lies outside the Bijnor District boundary.
 * All towns and road landmarks inside Bijnor District (e.g., Bijnor, Najibabad, Dhampur, Nagina,
 * Chandpur, Kiratpur, Seohara, Noorpur, Nehtaur, Haldaur, Mandawar, Afzalgarh, and local roads)
 * remain strictly in Rental/Local mode.
 */
fun detectOutstationDestination(
    rawDropAddress: String,
    availableRoutes: List<OutstationRouteConfig>
): OutstationAutoDetectMatch? {
    val trimmed = rawDropAddress.trim()
    if (trimmed.length < 4) return null

    var sanitizedLower = trimmed.lowercase()
    bijnorCityRoadLandmarkPhrases.forEach { phrase ->
        sanitizedLower = sanitizedLower.replace(phrase, " ")
    }
    sanitizedLower = sanitizedLower.trim()
    if (sanitizedLower.length < 4) return null

    // 1. Check active Admin-configured outstation routes that lie strictly outside Bijnor District.
    val matchedRoute = availableRoutes
        .sortedByDescending { it.destinationCity.length }
        .firstOrNull { route ->
            val cityKey = route.destinationCity.trim().lowercase()
            if (cityKey.isBlank() || cityKey in bijnorDistrictLocalTowns) return@firstOrNull false
            containsWholeWord(sanitizedLower, cityKey) ||
                cityKey.split("/", ",")
                    .map { it.trim() }
                    .any { part ->
                        part.length >= 4 &&
                            part != "airport" &&
                            part !in bijnorDistrictLocalTowns &&
                            containsWholeWord(sanitizedLower, part)
                    }
        }
    if (matchedRoute != null) {
        return OutstationAutoDetectMatch(
            cityLabel = matchedRoute.destinationCity,
            matchedRoute = matchedRoute
        )
    }

    // 2. Check known destinations outside Bijnor District boundaries.
    val matchedKnownCity = knownManualOutstationDistancesKm
        .firstOrNull { (keyword, _) ->
            keyword !in bijnorDistrictLocalTowns && containsWholeWord(sanitizedLower, keyword)
        }
    if (matchedKnownCity != null) {
        return OutstationAutoDetectMatch(
            cityLabel = matchedKnownCity.second.first,
            matchedRoute = null
        )
    }

    return null
}

data class OutstationCitySuggestion(
    val cityName: String,
    val subtitle: String,
    val distanceKm: Int,
    val durationLabel: String,
    val estimatedCarFareInr: Long,
    val route: OutstationRouteConfig? = null,
    val approxLat: Double = 0.0,
    val approxLng: Double = 0.0
)

private val bijnorExtraLocalKeywords: Set<String> = setOf(
    "sadar bazar",
    "shakti chowk",
    "civil lines",
    "district hospital",
    "bijnor railway station",
    "bijnor bus stand",
    "judges colony",
    "collectorate",
    "avas vikas",
    "nai basti",
    "ganga bairaj",
    "chandpur chungi",
    "najibabad road",
    "nagina road",
    "meerut road",
    "dhampur road",
    "kiratpur road",
    "haldaur road",
    "haridwar road",
    "dehradun road",
    "delhi road",
    "bairaj road",
    "katpur",
    "kalagarh",
    "warhapur",
    "hehimpur",
    "rehar",
    "dhanaura",
    "bijnor district",
    "bijnor city",
    "bijnor up",
    "subhash chowk"
)

private val extraOutstationCityCoordinates: Map<String, Triple<String, Double, Double>> = mapOf(
    "kotdwar" to Triple("Uttarakhand", 29.7464, 78.5236),
    "muzaffarnagar" to Triple("Uttar Pradesh", 29.4727, 77.7085),
    "meerut" to Triple("Uttar Pradesh", 28.9845, 77.7064),
    "amroha" to Triple("Uttar Pradesh", 28.9044, 78.4673),
    "roorkee" to Triple("Uttarakhand", 29.8543, 77.8880),
    "moradabad" to Triple("Uttar Pradesh", 28.8386, 78.7733),
    "haridwar" to Triple("Uttarakhand", 29.9457, 78.1642),
    "rishikesh" to Triple("Uttarakhand", 30.0869, 78.2676),
    "saharanpur" to Triple("Uttar Pradesh", 29.9680, 77.5552),
    "ghaziabad" to Triple("Uttar Pradesh", 28.6692, 77.4538),
    "dehradun" to Triple("Uttarakhand", 30.3165, 78.0322),
    "noida" to Triple("Uttar Pradesh", 28.5355, 77.3910),
    "greater noida" to Triple("Uttar Pradesh", 28.4744, 77.5040),
    "new delhi" to Triple("Delhi NCR", 28.6139, 77.2090),
    "delhi" to Triple("Delhi NCR", 28.7041, 77.1025),
    "gurugram" to Triple("Haryana", 28.4595, 77.0266),
    "faridabad" to Triple("Haryana", 28.4089, 77.3178),
    "bareilly" to Triple("Uttar Pradesh", 28.3670, 79.4304),
    "agra" to Triple("Uttar Pradesh", 27.1767, 78.0081),
    "nainital" to Triple("Uttarakhand", 29.3919, 79.4542),
    "mussoorie" to Triple("Uttarakhand", 30.4598, 78.0644),
    "haldwani" to Triple("Uttarakhand", 29.2183, 79.5130),
    "jim corbett" to Triple("Uttarakhand", 29.5300, 78.7747),
    "corbett" to Triple("Uttarakhand", 29.5300, 78.7747),
    "rampur" to Triple("Uttar Pradesh", 28.7983, 79.0220),
    "hapur" to Triple("Uttar Pradesh", 28.7306, 77.7759),
    "gajraula" to Triple("Uttar Pradesh", 28.8442, 78.2389),
    "kashipur" to Triple("Uttarakhand", 29.2104, 78.9619),
    "rudrapur" to Triple("Uttarakhand", 28.9845, 79.4141),
    "lansdowne" to Triple("Uttarakhand", 29.8377, 78.6871),
    "lucknow" to Triple("Uttar Pradesh", 26.8467, 80.9462),
    "chandigarh" to Triple("Chandigarh", 30.7333, 76.7794),
    "jaipur" to Triple("Rajasthan", 26.9124, 75.7873)
)

fun isBijnorDistrictTownName(name: String): Boolean {
    val clean = name.trim().lowercase()
    if (clean.isBlank()) return false
    return clean in bijnorDistrictLocalTowns ||
        bijnorDistrictLocalTowns.any { town -> containsWholeWord(clean, town) }
}

/**
 * Builds the Outstation Drop suggestion list strictly excluding Bijnor District towns.
 * Merges active Admin-configured outstation routes with popular outstation cities outside Bijnor.
 */
fun buildOutstationCitySuggestions(
    availableRoutes: List<OutstationRouteConfig>
): List<OutstationCitySuggestion> {
    val seenKeys = mutableSetOf<String>()
    val result = mutableListOf<OutstationCitySuggestion>()

    availableRoutes
        .filter { route ->
            val cityLower = route.destinationCity.trim().lowercase()
            cityLower.isNotBlank() &&
                cityLower !in bijnorDistrictLocalTowns &&
                route.destinationCity.split("/", ",").none { part ->
                    part.trim().lowercase() in bijnorDistrictLocalTowns
                }
        }
        .forEach { route ->
            val normalizedKey = route.destinationCity.trim().lowercase()
                .substringBefore("/")
                .trim()
            if (seenKeys.add(normalizedKey)) {
                val meta = extraOutstationCityCoordinates.entries
                    .firstOrNull { (k, _) -> normalizedKey.contains(k) }?.value
                val quote = calculateDynamicOutstationQuote(
                    selectedRoute = route,
                    manualDropAddress = "",
                    manualDistanceKm = route.distanceKm,
                    availableRoutes = availableRoutes,
                    vehicleType = VehicleType.MINI_CAB,
                    isRoundTrip = false
                )
                val stateLabel = meta?.first ?: "Outstation"
                result.add(
                    OutstationCitySuggestion(
                        cityName = route.destinationCity,
                        subtitle = "$stateLabel • ${route.distanceKm} km • ${route.estimatedDurationLabel}",
                        distanceKm = route.distanceKm,
                        durationLabel = route.estimatedDurationLabel,
                        estimatedCarFareInr = quote?.fareInr ?: ((route.oneWayFareInr * 1.45).roundToLong() / 10L * 10L).coerceAtLeast(350L),
                        route = route,
                        approxLat = meta?.second ?: 0.0,
                        approxLng = meta?.third ?: 0.0
                    )
                )
            }
        }

    knownManualOutstationDistancesKm.forEach { (keyword, labelAndDist) ->
        if (keyword in bijnorDistrictLocalTowns) return@forEach
        val cityLabel = labelAndDist.first
        val distKm = labelAndDist.second
        val normalizedKey = cityLabel.lowercase().substringBefore("/").trim()
        if (seenKeys.add(normalizedKey)) {
            val meta = extraOutstationCityCoordinates[keyword]
                ?: extraOutstationCityCoordinates.entries.firstOrNull { (k, _) -> normalizedKey.contains(k) }?.value
            val quote = calculateDynamicOutstationQuote(
                selectedRoute = null,
                manualDropAddress = cityLabel,
                manualDistanceKm = distKm,
                availableRoutes = availableRoutes,
                vehicleType = VehicleType.MINI_CAB,
                isRoundTrip = false
            )
            val duration = quote?.estimatedDurationLabel ?: formatOutstationDuration(distKm)
            val stateLabel = meta?.first ?: "Outstation"
            result.add(
                OutstationCitySuggestion(
                    cityName = cityLabel,
                    subtitle = "$stateLabel • $distKm km • $duration",
                    distanceKm = distKm,
                    durationLabel = duration,
                    estimatedCarFareInr = quote?.fareInr ?: 490L,
                    route = null,
                    approxLat = meta?.second ?: 0.0,
                    approxLng = meta?.third ?: 0.0
                )
            )
        }
    }

    return result.sortedBy { it.distanceKm }
}

/**
 * Returns true if the user's Outstation Drop search query refers to a location inside
 * Bijnor District (towns, chowks, roads, landmarks, or prominent local place names).
 * Returns false if the query clearly names a valid outstation destination outside Bijnor District.
 */
fun isInsideBijnorDistrictQuery(
    rawQuery: String,
    availableRoutes: List<OutstationRouteConfig> = emptyList(),
    localPlaceNames: Collection<String> = emptyList()
): Boolean {
    val trimmed = rawQuery.trim()
    if (trimmed.length < 2) return false
    val lower = trimmed.lowercase()

    // If the user clearly entered a known outstation destination outside Bijnor District
    // (and did not merely type a local road like "Meerut Road, Bijnor"), allow it.
    val outstationMatch = detectOutstationDestination(trimmed, availableRoutes)
    if (outstationMatch != null) return false

    // Direct match against Bijnor local road phrases (e.g., "Meerut Road", "Najibabad Road")
    if (bijnorCityRoadLandmarkPhrases.any { phrase -> lower.contains(phrase) }) {
        return true
    }

    // Match against any Bijnor District town
    if (bijnorDistrictLocalTowns.any { town -> containsWholeWord(lower, town) }) {
        return true
    }

    // Match against known Bijnor city landmarks/mohallas/areas
    if (bijnorExtraLocalKeywords.any { kw -> containsWholeWord(lower, kw) || (kw.length >= 5 && lower.contains(kw)) }) {
        return true
    }

    // Match against dynamic local place names from BijnorGeoFence.PROMINENT_LOCALITY_LOCATIONS
    return localPlaceNames.any { place ->
        val cleanHead = place.substringBefore(",").trim().lowercase()
        cleanHead.length >= 4 && (containsWholeWord(lower, cleanHead) || (lower.length >= 4 && cleanHead.contains(lower)))
    }
}

/**
 * Pure Captain Daily Earnings Goal calculator for rides completed since [startOfTodayMillis].
 */
fun computeCaptainDailyGoalProgress(
    captainRides: List<SawariRide>,
    goalInr: Long,
    startOfTodayMillis: Long
): CaptainDailyGoalProgress {
    val safeGoal = goalInr.coerceIn(100L, 20_000L)
    val todaysCompleted = captainRides.filter { ride ->
        ride.status.equals(RideStatus.COMPLETED.wireValue, ignoreCase = true) &&
            maxOf(ride.updatedAt, ride.createdAt) >= startOfTodayMillis
    }
    val earnings = todaysCompleted.sumOf { it.effectiveCaptainEarningInr + it.tipInr }
    val remaining = (safeGoal - earnings).coerceAtLeast(0L)
    val progress = (earnings.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
    return CaptainDailyGoalProgress(
        todayEarningsInr = earnings,
        todayCompletedRides = todaysCompleted.size,
        goalInr = safeGoal,
        progressFraction = progress,
        remainingInr = remaining,
        isGoalReached = earnings >= safeGoal
    )
}

/**
 * Merges Firebase-configured demand hotspots with live open dispatch requests so Captains see
 * real-time surge & busy zones across Bijnor.
 */
fun rankLiveDemandHotspots(
    hotspots: List<DemandHotspotConfig>,
    openRequests: List<DispatchRequest>,
    radiusKm: Double = 2.5
): List<LiveDemandHotspot> {
    return hotspots.map { spot ->
        val nearbyCount = openRequests.count { req ->
            haversineKm(spot.lat, spot.lng, req.pickupLat, req.pickupLng) <= radiusKm
        }
        val badge = when {
            nearbyCount >= 3 -> "SURGE"
            nearbyCount >= 1 || spot.baseDemandLevel.equals("HIGH", ignoreCase = true) -> "HIGH"
            spot.baseDemandLevel.equals("MEDIUM", ignoreCase = true) -> "BUSY"
            else -> "STEADY"
        }
        LiveDemandHotspot(
            config = spot,
            liveOpenRequestsNearby = nearbyCount,
            demandBadge = badge
        )
    }.sortedWith(
        compareByDescending<LiveDemandHotspot> { it.liveOpenRequestsNearby }
            .thenBy {
                when (it.demandBadge) {
                    "SURGE" -> 0
                    "HIGH" -> 1
                    "BUSY" -> 2
                    else -> 3
                }
            }
    )
}

private fun haversineKm(lat1: Double, lng1: Double, lat2: Double, lng2: Double): Double {
    val r = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = sin(dLat / 2) * sin(dLat / 2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
        sin(dLng / 2) * sin(dLng / 2)
    return 2.0 * r * atan2(sqrt(a), sqrt(1.0 - a))
}

/**
 * Industry-standard minimum battery threshold (%) required for a Captain to go Online or receive NEW orders
 * unless the phone is actively plugged into a charger.
 * Below 15% unplugged, new bookings are paused to prevent mid-trip phone switch-offs; any already-accepted
 * active order can still be viewed and completed.
 */
const val MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS = 15

data class CaptainBatteryState(
    val levelPercent: Int = 100,
    val isCharging: Boolean = false
) {
    val canReceiveNewOrders: Boolean
        get() = isCaptainBatteryEligibleForOrders(levelPercent, isCharging)

    val isLowBatteryBlocked: Boolean
        get() = !canReceiveNewOrders
}

fun isCaptainBatteryEligibleForOrders(
    levelPercent: Int,
    isCharging: Boolean,
    minPercent: Int = MIN_CAPTAIN_BATTERY_PERCENT_FOR_ORDERS
): Boolean {
    if (isCharging) return true
    return levelPercent.coerceIn(0, 100) >= minPercent
}

enum class CaptainActiveOrderKind(val label: String, val serviceTabIndex: Int?) {
    REGULAR_RIDE("Ride", null),
    PARCEL("Parcel Delivery", 1),
    SCHEDULED_RIDE("Scheduled Ride", 0),
    RENTAL_OUTSTATION("Rental / Outstation", 2)
}

data class CaptainActiveOrderLock(
    val kind: CaptainActiveOrderKind,
    val orderId: String,
    val summaryTitle: String,
    val routeSubtitle: String
)

/**
 * Resolves whether this Captain currently has ANY active uncompleted order across Regular Rides,
 * Parcel Deliveries, Scheduled Rides, or Rentals/Outstation.
 * When non-null, the Captain MUST complete this order before accepting any other booking, and
 * reopening the app auto-resumes straight to this active order screen.
 */
fun resolveCaptainActiveOrderLock(
    captainUid: String,
    rides: List<SawariRide>,
    parcels: List<ParcelDeliveryOrder>,
    scheduledRides: List<ScheduledRideBooking>,
    rentals: List<RentalOutstationBooking>
): CaptainActiveOrderLock? {
    if (captainUid.isBlank()) return null

    rides.firstOrNull { it.isRideInProgress() }?.let { ride ->
        return CaptainActiveOrderLock(
            kind = CaptainActiveOrderKind.REGULAR_RIDE,
            orderId = ride.id,
            summaryTitle = "Active Ride • ₹${ride.fareInr}",
            routeSubtitle = "${ride.pickupAddress.ifBlank { "Pickup" }} → ${ride.dropAddress.ifBlank { "Drop" }}"
        )
    }

    parcels.firstOrNull { order ->
        order.captainUid == captainUid &&
            (order.status == ServiceBookingStatus.ACCEPTED.wireValue ||
                order.status == ServiceBookingStatus.PICKED_UP.wireValue)
    }?.let { parcel ->
        return CaptainActiveOrderLock(
            kind = CaptainActiveOrderKind.PARCEL,
            orderId = parcel.id,
            summaryTitle = "Active Parcel • ₹${parcel.fareInr}",
            routeSubtitle = "${parcel.pickupAddress.ifBlank { "Pickup" }} → ${parcel.dropAddress.ifBlank { "Drop" }}"
        )
    }

    scheduledRides.firstOrNull { booking ->
        booking.assignedCaptainUid == captainUid &&
            booking.status == ServiceBookingStatus.ACCEPTED.wireValue
    }?.let { booking ->
        return CaptainActiveOrderLock(
            kind = CaptainActiveOrderKind.SCHEDULED_RIDE,
            orderId = booking.id,
            summaryTitle = "Active Scheduled Ride • ₹${booking.estimatedFareInr}",
            routeSubtitle = "${booking.pickupAddress.ifBlank { "Pickup" }} → ${booking.dropAddress.ifBlank { "Drop" }}"
        )
    }

    rentals.firstOrNull { booking ->
        booking.captainUid == captainUid &&
            booking.status == ServiceBookingStatus.ACCEPTED.wireValue
    }?.let { booking ->
        val dropText = booking.dropAddress.ifBlank { booking.destinationCity }.ifBlank { booking.packageTitle }
        return CaptainActiveOrderLock(
            kind = CaptainActiveOrderKind.RENTAL_OUTSTATION,
            orderId = booking.id,
            summaryTitle = "Active ${booking.packageTitle.ifBlank { "Rental Trip" }} • ₹${booking.fareInr}",
            routeSubtitle = "${booking.pickupAddress.ifBlank { "Pickup" }} → $dropText"
        )
    }

    return null
}

