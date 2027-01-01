package Sawari.com.data

import Sawari.com.model.BookingCategory
import Sawari.com.model.DEFAULT_CAPTAIN_DAILY_GOAL_INR
import Sawari.com.model.DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
import Sawari.com.model.DEFAULT_DEMO_CAPTAIN_PHONE
import Sawari.com.model.DEFAULT_DEMO_OTP
import Sawari.com.model.DEFAULT_DEMO_USER_PHONE
import Sawari.com.model.DEFAULT_PARCEL_BASE_FARE_INR
import Sawari.com.model.DEFAULT_PARCEL_MAX_WEIGHT_KG
import Sawari.com.model.DEFAULT_PARCEL_PER_KM_INR
import Sawari.com.model.DEFAULT_PLATFORM_FEE_INR
import Sawari.com.model.DemoLoginSettings
import Sawari.com.model.DemandHotspotConfig
import Sawari.com.model.KycStatus
import Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL
import Sawari.com.model.NOTIFICATION_CHANNEL_OTP
import Sawari.com.model.OperationsSettings
import Sawari.com.model.OutstationRouteConfig
import Sawari.com.model.PARCEL_OTP_NOTIFICATION_TITLE
import Sawari.com.model.ParcelDeliveryCompletionResult
import Sawari.com.model.ParcelDeliveryOrder
import Sawari.com.model.ParcelSettingsConfig
import Sawari.com.model.ParcelVehicleTierConfig
import Sawari.com.model.ParcelVehicleType
import Sawari.com.model.RentalOutstationBooking
import Sawari.com.model.RentalPackageConfig
import Sawari.com.model.SETTLEMENT_MODE_FLAT
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariUser
import Sawari.com.model.ScheduledRideBooking
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.ServiceOrderKind
import Sawari.com.model.TRIP_MODE_RENTAL
import Sawari.com.model.VehicleType
import Sawari.com.model.calculateServiceOrderSettlement
import Sawari.com.model.defaultBijnorDemandHotspots
import Sawari.com.model.defaultOutstationRoutes
import Sawari.com.model.defaultParcelBikeConfig
import Sawari.com.model.defaultParcelERickshawConfig
import Sawari.com.model.defaultParcelMiniTruckConfig
import Sawari.com.model.defaultRentalPackages
import Sawari.com.model.doesCaptainMatchParcelOrder
import Sawari.com.model.formatParcelOtpNotificationBody
import Sawari.com.model.formatParcelWeightLabel
import Sawari.com.model.formatSignedInr
import Sawari.com.model.generateFourDigitOtp
import Sawari.com.model.parseOptionalServiceFlagValue
import Sawari.com.model.resolveParcelSettingsFromMaps
import Sawari.com.model.resolveServiceToggleFlag
import Sawari.com.model.shouldAutoOffDutyAfterSettlement
import Sawari.com.model.validateFourDigitPickupOtp
import Sawari.com.payment.SawariRazorpayHelper
import Sawari.com.util.SawariAntiFraudGuard
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val SAWARI_EXTENSION_RTDB_URL = "https://sawari-d41ac-default-rtdb.firebaseio.com"

/**
 * Firebase Realtime Database repository for Sawari's extended mobility features:
 * - Central remote config (`appConfig/featureSettings`) with auto-seeding of default config keys
 * - Advance / Scheduled Rides (`scheduled_rides/{id}`)
 * - Local Parcel / Medicine Delivery (`parcel_deliveries/{id}`)
 * - Hourly Rental & Outstation Bookings (`rental_outstation_bookings/{id}`)
 * - Per-Captain Daily Earnings Goal (`captains/{uid}/dailyEarningsGoalInr`)
 */
class SawariExtensionRepository(
    private val rtdb: FirebaseDatabase = FirebaseDatabase.getInstance(SAWARI_EXTENSION_RTDB_URL)
) {
    private val rootRef: DatabaseReference get() = rtdb.reference

    private fun <T> observeNode(ref: DatabaseReference, mapper: (DataSnapshot) -> T): Flow<T> = callbackFlow {
        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                trySend(mapper(snapshot))
            }

            override fun onCancelled(error: DatabaseError) {
                close(error.toException())
            }
        }
        ref.addValueEventListener(listener)
        awaitClose { ref.removeEventListener(listener) }
    }

    private fun DataSnapshot.str(key: String, default: String = ""): String =
        child(key).value?.toString()?.trim() ?: default

    private fun DataSnapshot.lng(key: String, default: Long = 0L): Long =
        when (val v = child(key).value) {
            is Long -> v
            is Int -> v.toLong()
            is Double -> v.toLong()
            is Number -> v.toLong()
            is String -> v.trim().toLongOrNull() ?: default
            else -> default
        }

    private fun DataSnapshot.dbl(key: String, default: Double = 0.0): Double =
        when (val v = child(key).value) {
            is Double -> v
            is Float -> v.toDouble()
            is Long -> v.toDouble()
            is Int -> v.toDouble()
            is Number -> v.toDouble()
            is String -> v.trim().toDoubleOrNull() ?: default
            else -> default
        }

    private fun DataSnapshot.bool(key: String, default: Boolean = false): Boolean =
        parseOptionalServiceFlagValue(child(key).value) ?: default

    private fun DataSnapshot.parseOptionalBooleanFlag(): Boolean? {
        if (!exists()) return null
        return parseOptionalServiceFlagValue(value)
    }

    private fun DataSnapshot.optionalBoolChild(vararg keys: String): Boolean? {
        if (!exists()) return null
        for (key in keys) {
            val childSnap = child(key)
            if (childSnap.exists()) {
                parseOptionalServiceFlagValue(childSnap.value)?.let { return it }
            }
        }
        return null
    }

    private fun DataSnapshot.toStringKeyMap(): Map<String, Any?> {
        if (!exists()) return emptyMap()
        val raw = value as? Map<*, *> ?: return emptyMap()
        return raw.entries.mapNotNull { (k, v) ->
            val keyStr = k?.toString() ?: return@mapNotNull null
            keyStr to v
        }.toMap()
    }

    private fun ParcelVehicleTierConfig.toFirebaseMap(): Map<String, Any> = mapOf(
        "enabled" to enabled,
        "baseFareInr" to baseFareInr,
        "perKmInr" to perKmInr,
        "weightSurchargePerKgInr" to weightSurchargePerKgInr,
        "freeWeightKg" to freeWeightKg,
        "maxWeightKg" to maxWeightKg,
        "maxLengthCm" to maxLengthCm,
        "maxWidthCm" to maxWidthCm,
        "maxHeightCm" to maxHeightCm,
        "maxLengthIn" to maxLengthIn,
        "maxWidthIn" to maxWidthIn,
        "maxHeightIn" to maxHeightIn
    )

    private fun defaultParcelVehiclesFirebaseMap(): Map<String, Any> = mapOf(
        "bike" to defaultParcelBikeConfig().toFirebaseMap(),
        "eRickshaw" to defaultParcelERickshawConfig().toFirebaseMap(),
        "miniTruck" to defaultParcelMiniTruckConfig().toFirebaseMap()
    )

    // ---- 1. CENTRAL FIREBASE FEATURE CONFIG (appConfig/featureSettings & featureSettings) ----

    /**
     * Observes central feature settings in real time across `appConfig` (including `featureSettings`,
     * `appSettings`, `serviceSettings`, `services`, and direct keys), `featureSettings`, and root flag keys
     * (`schedule_ride_enabled`, `parcel_booking_enabled`, `rentals_enabled`).
     * Explicit snake_case Firebase states (`schedule_ride_enabled`, `parcel_booking_enabled`, `rentals_enabled`)
     * take priority over legacy/auto-seeded camelCase keys so disabling any flag immediately hides its card.
     */
    fun observeFeatureConfig(): Flow<SawariFeatureConfig> {
        val appConfigFlow = observeNode(rtdb.getReference("appConfig")) { it }
        val rootFeatureFlow = observeNode(rtdb.getReference("featureSettings")) { it }
        val rootScheduleFlagFlow = observeNode(rootRef.child("schedule_ride_enabled")) { it.parseOptionalBooleanFlag() }
        val rootParcelFlagFlow = observeNode(rootRef.child("parcel_booking_enabled")) { it.parseOptionalBooleanFlag() }
        val rootRentalsFlagFlow = observeNode(rootRef.child("rentals_enabled")) { it.parseOptionalBooleanFlag() }

        return combine(
            appConfigFlow,
            rootFeatureFlow,
            rootScheduleFlagFlow,
            rootParcelFlagFlow,
            rootRentalsFlagFlow
        ) { appConfigRootSnap, rootSnap, rootScheduleFlag, rootParcelFlag, rootRentalsFlag ->
            val appConfigSnap = appConfigRootSnap.child("featureSettings")
            val appSettingsSnap = appConfigRootSnap.child("appSettings")
            val serviceSettingsSnap = appConfigRootSnap.child("serviceSettings")
            val servicesSnap = appConfigRootSnap.child("services")

            val hasAnyRootServiceFlags = rootScheduleFlag != null || rootParcelFlag != null || rootRentalsFlag != null
            if (!appConfigRootSnap.exists() && !rootSnap.exists() && !hasAnyRootServiceFlags) {
                return@combine SawariFeatureConfig()
            }

            val appUpdatedAt = appConfigSnap.lng("updatedAt", appConfigSnap.lng("updated_at", 0L))
            val rootUpdatedAt = rootSnap.lng("updatedAt", rootSnap.lng("updated_at", 0L))
            val orderedSnaps = when {
                rootSnap.exists() && !appConfigSnap.exists() -> listOf(rootSnap)
                rootSnap.exists() && rootUpdatedAt > appUpdatedAt -> listOf(rootSnap, appConfigSnap)
                appConfigSnap.exists() && rootSnap.exists() -> listOf(appConfigSnap, rootSnap)
                appConfigSnap.exists() -> listOf(appConfigSnap)
                else -> emptyList()
            }
            val primarySnap = orderedSnaps.firstOrNull()

            fun firstBool(key: String, default: Boolean): Boolean {
                for (s in orderedSnaps) {
                    if (s.hasChild(key)) return s.bool(key, default)
                }
                return default
            }

            fun resolveServiceEnabled(
                snakeCaseKeys: Array<String>,
                camelCaseKeys: Array<String>,
                rootFlag: Boolean?
            ): Boolean {
                val snakeValues = buildList<Boolean?> {
                    orderedSnaps.forEach { add(it.optionalBoolChild(*snakeCaseKeys)) }
                    add(appConfigRootSnap.optionalBoolChild(*snakeCaseKeys))
                    add(appSettingsSnap.optionalBoolChild(*snakeCaseKeys))
                    add(serviceSettingsSnap.optionalBoolChild(*snakeCaseKeys))
                    add(servicesSnap.optionalBoolChild(*snakeCaseKeys))
                    add(rootFlag)
                }
                val camelValues = buildList<Boolean?> {
                    orderedSnaps.forEach { add(it.optionalBoolChild(*camelCaseKeys)) }
                    add(appConfigRootSnap.optionalBoolChild(*camelCaseKeys))
                    add(appSettingsSnap.optionalBoolChild(*camelCaseKeys))
                    add(serviceSettingsSnap.optionalBoolChild(*camelCaseKeys))
                    add(servicesSnap.optionalBoolChild(*camelCaseKeys))
                }
                return resolveServiceToggleFlag(
                    explicitSnakeCaseValues = snakeValues,
                    legacyCamelCaseValues = camelValues,
                    default = true
                )
            }

            fun firstLongOrNull(key: String): Long? {
                for (s in orderedSnaps) {
                    if (s.hasChild(key)) return s.lng(key, -1L).takeIf { it >= 0L }
                }
                return null
            }

            fun firstChildSnap(key: String): DataSnapshot? =
                orderedSnaps.firstOrNull { it.child(key).exists() }?.child(key)

            val parsedRentals = firstChildSnap("rentalPackages")?.children?.mapNotNull { item ->
                val title = item.str("title")
                if (title.isBlank()) return@mapNotNull null
                RentalPackageConfig(
                    id = item.key.orEmpty().ifBlank { item.str("id") },
                    title = title,
                    hours = item.lng("hours", 2L).toInt().coerceIn(1, 24),
                    includedKm = item.lng("includedKm", 20L).toInt().coerceIn(5, 500),
                    fareInr = item.lng("fareInr", 249L).coerceAtLeast(50L),
                    extraKmRateInr = item.lng("extraKmRateInr", 12L).coerceAtLeast(5L),
                    isActive = item.bool("isActive", true)
                )
            }.orEmpty()

            val parsedOutstation = firstChildSnap("outstationRoutes")?.children?.mapNotNull { item ->
                val city = item.str("destinationCity")
                if (city.isBlank()) return@mapNotNull null
                OutstationRouteConfig(
                    id = item.key.orEmpty().ifBlank { item.str("id") },
                    destinationCity = city,
                    distanceKm = item.lng("distanceKm", 50L).toInt().coerceIn(10, 800),
                    oneWayFareInr = item.lng("oneWayFareInr", 699L).coerceAtLeast(150L),
                    roundTripFareInr = item.lng("roundTripFareInr", 1199L).coerceAtLeast(250L),
                    estimatedDurationLabel = item.str("estimatedDurationLabel", "1h 30m"),
                    isActive = item.bool("isActive", true)
                )
            }.orEmpty()

            val parsedHotspots = firstChildSnap("demandHotspots")?.children?.mapNotNull { item ->
                val name = item.str("name")
                if (name.isBlank()) return@mapNotNull null
                DemandHotspotConfig(
                    id = item.key.orEmpty().ifBlank { item.str("id") },
                    name = name,
                    areaNote = item.str("areaNote"),
                    lat = item.dbl("lat", 29.3724),
                    lng = item.dbl("lng", 78.1367),
                    baseDemandLevel = item.str("baseDemandLevel", "HIGH"),
                    peakHoursHint = item.str("peakHoursHint", "7 AM – 11 AM • 5 PM – 9 PM"),
                    isActive = item.bool("isActive", true)
                )
            }.orEmpty()

            val legacyBaseFare = firstLongOrNull("parcelBaseFareInr")?.coerceAtLeast(10L)
            val legacyPerKm = firstLongOrNull("parcelPerKmInr")?.coerceAtLeast(2L)
            val parcelSettings: ParcelSettingsConfig = resolveParcelSettingsFromMaps(
                featureMaps = orderedSnaps.map { it.toStringKeyMap() },
                legacyBaseFareInr = legacyBaseFare,
                legacyPerKmInr = legacyPerKm
            )

            val scheduleRideEnabled = resolveServiceEnabled(
                snakeCaseKeys = arrayOf("schedule_ride_enabled", "scheduled_rides_enabled"),
                camelCaseKeys = arrayOf("scheduledRidesEnabled", "scheduleRideEnabled"),
                rootFlag = rootScheduleFlag
            )
            val parcelBookingEnabled = resolveServiceEnabled(
                snakeCaseKeys = arrayOf("parcel_booking_enabled", "parcel_delivery_enabled"),
                camelCaseKeys = arrayOf("parcelDeliveryEnabled", "parcelBookingEnabled"),
                rootFlag = rootParcelFlag
            )
            val rentalsEnabled = resolveServiceEnabled(
                snakeCaseKeys = arrayOf("rentals_enabled", "rentals_outstation_enabled"),
                camelCaseKeys = arrayOf("rentalsOutstationEnabled", "rentalsEnabled"),
                rootFlag = rootRentalsFlag
            )

            val onDutySelfieEnabled = buildList<Boolean?> {
                val keys = arrayOf(
                    "onDutySelfieEnabled",
                    "on_duty_selfie_enabled",
                    "captainOnDutySelfieEnabled",
                    "captain_on_duty_selfie_enabled"
                )
                orderedSnaps.forEach { add(it.optionalBoolChild(*keys)) }
                add(appConfigRootSnap.optionalBoolChild(*keys))
                add(appSettingsSnap.optionalBoolChild(*keys))
                add(serviceSettingsSnap.optionalBoolChild(*keys))
                add(servicesSnap.optionalBoolChild(*keys))
            }.firstOrNull { it != null } ?: true

            SawariFeatureConfig(
                liveTripShareEnabled = firstBool("liveTripShareEnabled", true),
                scheduledRidesEnabled = scheduleRideEnabled,
                parcelDeliveryEnabled = parcelBookingEnabled,
                rentalsOutstationEnabled = rentalsEnabled,
                captainDemandAlertsEnabled = firstBool("captainDemandAlertsEnabled", true),
                rideReceiptsEnabled = firstBool("rideReceiptsEnabled", true),
                onDutySelfieEnabled = onDutySelfieEnabled,
                parcelBaseFareInr = parcelSettings.bike.baseFareInr,
                parcelPerKmInr = parcelSettings.bike.perKmInr,
                parcelMaxWeightKg = (primarySnap?.lng("parcelMaxWeightKg", parcelSettings.bike.maxWeightKg.toLong())
                    ?: parcelSettings.bike.maxWeightKg.toLong()).toInt().coerceIn(1, 5000),
                parcelSettings = parcelSettings,
                defaultCaptainDailyGoalInr = (firstLongOrNull("defaultCaptainDailyGoalInr") ?: DEFAULT_CAPTAIN_DAILY_GOAL_INR).coerceIn(200L, 10_000L),
                rentalPackages = parsedRentals.ifEmpty { defaultRentalPackages() },
                outstationRoutes = parsedOutstation.ifEmpty { defaultOutstationRoutes() },
                demandHotspots = parsedHotspots.ifEmpty { defaultBijnorDemandHotspots() }
            )
        }
    }

    private fun parseDemoLoginSettings(snap: DataSnapshot): DemoLoginSettings {
        if (!snap.exists()) return DemoLoginSettings()

        fun firstStr(keys: Array<String>, default: String): String {
            for (key in keys) {
                val v = snap.child(key).value?.toString()?.trim().orEmpty()
                if (v.isNotBlank()) return v
            }
            return default
        }

        return DemoLoginSettings(
            userEnabled = snap.optionalBoolChild("userEnabled", "demo_user_login_enabled") ?: true,
            userPhone = firstStr(arrayOf("userPhone", "demo_user_phone"), DEFAULT_DEMO_USER_PHONE),
            userOtp = firstStr(arrayOf("userOtp", "demo_user_otp"), DEFAULT_DEMO_OTP),
            captainEnabled = snap.optionalBoolChild("captainEnabled", "demo_captain_login_enabled") ?: true,
            captainPhone = firstStr(arrayOf("captainPhone", "demo_captain_phone"), DEFAULT_DEMO_CAPTAIN_PHONE),
            captainOtp = firstStr(arrayOf("captainOtp", "demo_captain_otp"), DEFAULT_DEMO_OTP)
        )
    }

    /**
     * Observes Admin-managed Google Play review / demo login toggles in real time (read-only).
     * Defaults to enabled (`true`) until Admin explicitly sets a toggle to `false` after review,
     * while all other phone numbers always use the custom SIM SMS OTP gateway.
     */
    fun observeDemoLoginSettings(): Flow<DemoLoginSettings> =
        observeNode(rtdb.getReference("appConfig").child("demoLoginSettings")) { snap ->
            parseDemoLoginSettings(snap)
        }

    /**
     * Reads the latest `/appConfig/demoLoginSettings` value once from Firebase RTDB so Admin
     * toggling a demo account ON/OFF takes effect immediately without startup race conditions.
     */
    suspend fun fetchDemoLoginSettingsOnce(
        fallback: DemoLoginSettings = DemoLoginSettings()
    ): DemoLoginSettings = try {
        withTimeout(5_000L) {
            val snap = rtdb.getReference("appConfig").child("demoLoginSettings").get().await()
            parseDemoLoginSettings(snap)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        fallback
    }

    /**
     * Seeds default remote config nodes into `appConfig/featureSettings` once if not yet present in Firebase,
     * and non-destructively backfills `parcelVehicles` if an existing `featureSettings` node does not yet contain it,
     * so Admin immediately sees all Bike, E-Ricksha, and Mini-Truck pricing & capacity thresholds ready to manage.
     */
    suspend fun ensureDefaultFeatureConfigInFirebase() {
        runCatching {
            val ref = rtdb.getReference("appConfig").child("featureSettings")
            val snap = ref.get().await()
            val defaultParcelVehiclesMap = defaultParcelVehiclesFirebaseMap()
            if (snap.exists()) {
                if (!snap.hasChild("parcelVehicles")) {
                    ref.child("parcelVehicles").setValue(defaultParcelVehiclesMap).await()
                }
                return
            }
            val defaultRentalsMap = defaultRentalPackages().associate { pkg ->
                pkg.id to mapOf(
                    "title" to pkg.title,
                    "hours" to pkg.hours,
                    "includedKm" to pkg.includedKm,
                    "fareInr" to pkg.fareInr,
                    "extraKmRateInr" to pkg.extraKmRateInr,
                    "isActive" to pkg.isActive
                )
            }
            val defaultOutstationMap = defaultOutstationRoutes().associate { route ->
                route.id to mapOf(
                    "destinationCity" to route.destinationCity,
                    "distanceKm" to route.distanceKm,
                    "oneWayFareInr" to route.oneWayFareInr,
                    "roundTripFareInr" to route.roundTripFareInr,
                    "estimatedDurationLabel" to route.estimatedDurationLabel,
                    "isActive" to route.isActive
                )
            }
            val defaultHotspotsMap = defaultBijnorDemandHotspots().associate { hs ->
                hs.id to mapOf(
                    "name" to hs.name,
                    "areaNote" to hs.areaNote,
                    "lat" to hs.lat,
                    "lng" to hs.lng,
                    "baseDemandLevel" to hs.baseDemandLevel,
                    "peakHoursHint" to hs.peakHoursHint,
                    "isActive" to hs.isActive
                )
            }
            ref.setValue(
                mapOf(
                    "liveTripShareEnabled" to true,
                    "scheduledRidesEnabled" to true,
                    "parcelDeliveryEnabled" to true,
                    "rentalsOutstationEnabled" to true,
                    "captainDemandAlertsEnabled" to true,
                    "rideReceiptsEnabled" to true,
                    "parcelBaseFareInr" to DEFAULT_PARCEL_BASE_FARE_INR,
                    "parcelPerKmInr" to DEFAULT_PARCEL_PER_KM_INR,
                    "parcelMaxWeightKg" to defaultParcelBikeConfig().maxWeightKg.toInt(),
                    "parcelVehicles" to defaultParcelVehiclesMap,
                    "defaultCaptainDailyGoalInr" to DEFAULT_CAPTAIN_DAILY_GOAL_INR,
                    "rentalPackages" to defaultRentalsMap,
                    "outstationRoutes" to defaultOutstationMap,
                    "demandHotspots" to defaultHotspotsMap,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
        }
    }

    // ---- 2. CAPTAIN DAILY EARNINGS GOAL (captains/{uid}/dailyEarningsGoalInr) ----

    fun observeCaptainDailyGoalInr(captainUid: String): Flow<Long?> =
        observeNode(rtdb.getReference("captains").child(captainUid).child("dailyEarningsGoalInr")) { snap ->
            if (!snap.exists()) null else {
                when (val v = snap.value) {
                    is Long -> v
                    is Int -> v.toLong()
                    is Double -> v.toLong()
                    is String -> v.trim().toLongOrNull()
                    else -> null
                }?.takeIf { it >= 100L }
            }
        }

    suspend fun saveCaptainDailyGoalInr(captainUid: String, goalInr: Long): Result<Unit> {
        return try {
            require(captainUid.isNotBlank()) { "Captain ID required." }
            val clamped = goalInr.coerceIn(100L, 20_000L)
            rootRef.updateChildren(
                mapOf(
                    "captains/$captainUid/dailyEarningsGoalInr" to clamped,
                    "captains/$captainUid/updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- 3. ADVANCE / SCHEDULED RIDES (scheduled_rides/{id}) ----

    private fun DataSnapshot.toScheduledRide(): ScheduledRideBooking? {
        if (!exists()) return null
        val id = key.orEmpty()
        if (id.isBlank()) return null
        return ScheduledRideBooking(
            id = id,
            passengerUid = str("passengerUid"),
            passengerName = str("passengerName"),
            passengerPhone = str("passengerPhone"),
            bookingCategory = str("bookingCategory", BookingCategory.AUTO_FULL.name),
            vehicleType = str("vehicleType", VehicleType.AUTO.name),
            pickupAddress = str("pickupAddress"),
            pickupLat = dbl("pickupLat", 29.3724),
            pickupLng = dbl("pickupLng", 78.1367),
            dropAddress = str("dropAddress"),
            dropLat = dbl("dropLat", 29.3760),
            dropLng = dbl("dropLng", 78.1420),
            scheduledForMillis = lng("scheduledForMillis", 0L),
            estimatedFareInr = lng("estimatedFareInr", 0L),
            notes = str("notes"),
            status = str("status", ServiceBookingStatus.SCHEDULED.wireValue),
            assignedCaptainUid = str("assignedCaptainUid"),
            assignedCaptainName = str("assignedCaptainName"),
            assignedCaptainPhone = str("assignedCaptainPhone"),
            assignedCaptainVehicle = str("assignedCaptainVehicle"),
            paymentMethod = str("paymentMethod"),
            onlinePaidAmount = lng("onlinePaidAmount", 0L).coerceAtLeast(0L),
            onlinePaymentId = str("onlinePaymentId"),
            onlinePaymentGateway = str("onlinePaymentGateway"),
            captainEarningInr = lng("captainEarningInr", 0L).coerceAtLeast(0L),
            captainOnlineCreditInr = lng("captainOnlineCreditInr", 0L).coerceAtLeast(0L),
            captainCashDebitInr = lng("captainCashDebitInr", 0L).coerceAtLeast(0L),
            captainWalletDeltaInr = lng("captainWalletDeltaInr", 0L),
            sawariCommissionInr = lng("sawariCommissionInr", 0L).coerceAtLeast(0L),
            walletSettledAt = lng("walletSettledAt", 0L).coerceAtLeast(0L),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    fun observeUserScheduledRides(userUid: String): Flow<List<ScheduledRideBooking>> =
        observeNode(rtdb.getReference("scheduled_rides")) { snap ->
            snap.children.mapNotNull { it.toScheduledRide() }
                .filter {
                    it.passengerUid == userUid &&
                        !(it.status == ServiceBookingStatus.CANCELLED.wireValue && it.assignedCaptainUid.isBlank())
                }
                .sortedByDescending { it.scheduledForMillis }
        }

    fun observeCaptainScheduledRides(captainUid: String): Flow<List<ScheduledRideBooking>> =
        observeNode(rtdb.getReference("scheduled_rides")) { snap ->
            val now = System.currentTimeMillis()
            snap.children.mapNotNull { it.toScheduledRide() }
                .filter { booking ->
                    (booking.status == ServiceBookingStatus.SCHEDULED.wireValue && booking.scheduledForMillis >= now - 3_600_000L) ||
                        (booking.assignedCaptainUid == captainUid && booking.status == ServiceBookingStatus.ACCEPTED.wireValue)
                }
                .sortedBy { it.scheduledForMillis }
        }

    suspend fun createScheduledRide(
        passenger: SawariUser,
        category: BookingCategory,
        pickupAddress: String,
        pickupLat: Double,
        pickupLng: Double,
        dropAddress: String,
        dropLat: Double,
        dropLng: Double,
        scheduledForMillis: Long,
        estimatedFareInr: Long,
        notes: String
    ): Result<String> {
        return try {
            require(pickupAddress.isNotBlank() && dropAddress.isNotBlank()) { "Pickup and Drop locations are required." }
            require(scheduledForMillis > System.currentTimeMillis() + 5 * 60_000L) {
                "Please choose a scheduled time at least 10 minutes ahead."
            }
            val ref = rtdb.getReference("scheduled_rides").push()
            val id = ref.key ?: "sched_${System.currentTimeMillis()}"
            ref.setValue(
                mapOf(
                    "passengerUid" to passenger.userId,
                    "passengerName" to passenger.name.ifBlank { "Sawari Rider" }.take(80),
                    "passengerPhone" to passenger.phone.ifBlank { passenger.userId }.take(15),
                    "bookingCategory" to category.name,
                    "vehicleType" to category.captainVehicleType.name,
                    "pickupAddress" to pickupAddress.trim().take(160),
                    "pickupLat" to pickupLat,
                    "pickupLng" to pickupLng,
                    "dropAddress" to dropAddress.trim().take(160),
                    "dropLat" to dropLat,
                    "dropLng" to dropLng,
                    "scheduledForMillis" to scheduledForMillis,
                    "estimatedFareInr" to estimatedFareInr.coerceAtLeast(20L),
                    "notes" to notes.trim().take(140),
                    "status" to ServiceBookingStatus.SCHEDULED.wireValue,
                    "assignedCaptainUid" to "",
                    "assignedCaptainName" to "",
                    "assignedCaptainPhone" to "",
                    "assignedCaptainVehicle" to "",
                    "createdAt" to ServerValue.TIMESTAMP,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelScheduledRide(bookingId: String): Result<Unit> = cancelServiceOrderSafely(
        node = "scheduled_rides",
        id = bookingId
    )

    suspend fun captainAcceptScheduledRide(bookingId: String, captain: SawariCaptain): Result<Unit> =
        claimServiceOrderAtomically(
            node = "scheduled_rides",
            id = bookingId,
            expectedStatus = ServiceBookingStatus.SCHEDULED.wireValue,
            captain = captain,
            captainUidField = "assignedCaptainUid",
            captainNameField = "assignedCaptainName",
            captainPhoneField = "assignedCaptainPhone",
            captainVehicleField = "assignedCaptainVehicle",
            vehicleMatches = { data ->
                val catRaw = data.child("bookingCategory").getValue(String::class.java)
                val vehRaw = data.child("vehicleType").getValue(String::class.java)
                BookingCategory.fromRaw(catRaw, vehRaw).captainVehicleType == VehicleType.fromRaw(captain.vehicleType)
            }
        )

    suspend fun captainCompleteScheduledRide(bookingId: String): Result<Unit> = updateBookingStatus(
        node = "scheduled_rides",
        id = bookingId,
        newStatus = ServiceBookingStatus.COMPLETED.wireValue
    )

    suspend fun captainCompleteScheduledRideWithSettlement(
        bookingId: String,
        captainUid: String,
        isOnlineQrPayment: Boolean = false
    ): Result<ParcelDeliveryCompletionResult> {
        return try {
            require(bookingId.isNotBlank()) { "Scheduled ride ID missing." }
            require(captainUid.isNotBlank()) { "Captain ID missing." }

            val liveOpsSettings = fetchLiveOperationsSettings().forCaptainDutyPassStatus(
                fetchCaptainDutyPassWaiver(captainUid)
            )
            val ref = rtdb.getReference("scheduled_rides").child(bookingId)
            val qrPaymentId = if (isOnlineQrPayment) "SAWARI_QR_SCHED_${System.currentTimeMillis()}" else ""

            val committedSnap: DataSnapshot = suspendCancellableCoroutine { cont ->
                ref.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val currentStatus = currentData.child("status").getValue(String::class.java).orEmpty()
                        val assignedCap = currentData.child("assignedCaptainUid").getValue(String::class.java).orEmpty()
                        val alreadySettledAt = (currentData.child("walletSettledAt").value as? Number)?.toLong() ?: 0L
                        if (assignedCap.isBlank() || assignedCap != captainUid) return Transaction.abort()
                        if (alreadySettledAt > 0L ||
                            currentStatus == ServiceBookingStatus.COMPLETED.wireValue ||
                            currentStatus == ServiceBookingStatus.CANCELLED.wireValue ||
                            currentStatus == ServiceBookingStatus.SCHEDULED.wireValue
                        ) {
                            return Transaction.abort()
                        }

                        val fare = ((currentData.child("estimatedFareInr").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        val existingOnline = ((currentData.child("onlinePaidAmount").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        val existingGateway = currentData.child("onlinePaymentGateway").getValue(String::class.java).orEmpty()
                        val effectiveOnline = existingOnline > 0L || isOnlineQrPayment
                        val resolvedGateway = when {
                            existingGateway.isNotBlank() -> existingGateway
                            isOnlineQrPayment -> "SAWARI_QR"
                            else -> ""
                        }
                        val breakdown = calculateServiceOrderSettlement(
                            fareInr = fare,
                            isOnlinePayment = effectiveOnline,
                            operationsSettings = liveOpsSettings,
                            paymentGateway = resolvedGateway
                        )

                        currentData.child("status").value = ServiceBookingStatus.COMPLETED.wireValue
                        currentData.child("paymentMethod").value = breakdown.paymentMethodWire
                        if (effectiveOnline) {
                            currentData.child("onlinePaidAmount").value = if (existingOnline > 0L) existingOnline else fare
                            if (currentData.child("onlinePaymentId").getValue(String::class.java).isNullOrBlank() && qrPaymentId.isNotBlank()) {
                                currentData.child("onlinePaymentId").value = qrPaymentId
                            }
                            currentData.child("onlinePaymentGateway").value = breakdown.paymentGateway
                        }
                        currentData.child("captainEarningInr").value = breakdown.captainNetEarningInr
                        currentData.child("captainOnlineCreditInr").value = breakdown.captainOnlineCreditInr
                        currentData.child("captainCashDebitInr").value = breakdown.captainCashDebitInr
                        currentData.child("captainWalletDeltaInr").value = breakdown.captainWalletDeltaInr
                        currentData.child("sawariCommissionInr").value = breakdown.sawariDeductionInr
                        currentData.child("walletSettledAt").value = ServerValue.TIMESTAMP
                        currentData.child("completedAt").value = ServerValue.TIMESTAMP
                        currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                        if (!cont.isActive) return
                        when {
                            error != null -> cont.resumeWithException(error.toException())
                            !committed || snapshot == null -> cont.resumeWithException(
                                IllegalStateException("Scheduled ride already completed or no longer assigned to you.")
                            )
                            else -> cont.resume(snapshot)
                        }
                    }
                })
            }

            val booking = committedSnap.toScheduledRide()
                ?: return Result.failure(IllegalStateException("Could not verify completed scheduled ride."))

            val outcome = applyCaptainServiceWalletSettlement(
                serviceKind = ServiceOrderKind.SCHEDULED_RIDE,
                orderId = bookingId,
                captainUid = captainUid,
                captainName = booking.assignedCaptainName,
                customerUid = booking.passengerUid,
                customerName = booking.passengerName,
                totalFareInr = booking.estimatedFareInr,
                isOnlinePayment = booking.isPaidOnline,
                paymentGateway = booking.onlinePaymentGateway,
                paymentId = booking.onlinePaymentId.ifBlank { qrPaymentId },
                recordSawariQrLog = isOnlineQrPayment && booking.onlinePaymentGateway.equals("SAWARI_QR", ignoreCase = true),
                liveOpsSettings = liveOpsSettings
            )
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordScheduledRideOnlineRazorpayPaymentAndComplete(
        bookingId: String,
        user: SawariUser,
        amountInr: Long,
        razorpayPaymentId: String,
        razorpayOrderId: String,
        verificationMode: String
    ): Result<ParcelDeliveryCompletionResult> {
        return try {
            val cleanPaymentId = razorpayPaymentId.trim()
            require(bookingId.isNotBlank() && cleanPaymentId.isNotBlank()) { "Scheduled ride & payment ID required." }
            require(amountInr > 0L) { "Online payment amount must be positive." }

            val paymentKey = SawariRazorpayHelper.sanitizePaymentKey(cleanPaymentId)
            require(paymentKey.isNotBlank()) { "Invalid Razorpay Payment ID." }

            // Atomic replay-protection lock on razorpayPayments/{paymentKey} BEFORE touching booking/wallet
            claimRazorpayPaymentAtomically(
                paymentKey = paymentKey,
                payload = mapOf(
                    "paymentId" to cleanPaymentId,
                    "orderId" to razorpayOrderId.trim(),
                    "gateway" to "RAZORPAY",
                    "purpose" to ServiceOrderKind.SCHEDULED_RIDE.razorpayPurposeTag,
                    "referenceId" to bookingId,
                    "serviceType" to ServiceOrderKind.SCHEDULED_RIDE.name,
                    "payerRole" to "USER",
                    "payerUid" to user.userId,
                    "payerName" to user.name.take(80),
                    "amountInr" to amountInr,
                    "verificationMode" to verificationMode,
                    "status" to "captured",
                    "createdAt" to ServerValue.TIMESTAMP
                )
            )

            val ref = rtdb.getReference("scheduled_rides").child(bookingId)
            val assignedCapUid = runCatching {
                ref.child("assignedCaptainUid").get().await().value?.toString().orEmpty().trim()
            }.getOrDefault("")
            val liveOpsSettings = fetchLiveOperationsSettings().forCaptainDutyPassStatus(
                fetchCaptainDutyPassWaiver(assignedCapUid)
            )
            val committedSnap: DataSnapshot = suspendCancellableCoroutine { cont ->
                ref.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val currentStatus = currentData.child("status").getValue(String::class.java).orEmpty()
                        val passengerUid = currentData.child("passengerUid").getValue(String::class.java).orEmpty()
                        val assignedCap = currentData.child("assignedCaptainUid").getValue(String::class.java).orEmpty()
                        val alreadySettledAt = (currentData.child("walletSettledAt").value as? Number)?.toLong() ?: 0L
                        if (passengerUid != user.userId || assignedCap.isBlank()) return Transaction.abort()
                        if (alreadySettledAt > 0L || currentStatus != ServiceBookingStatus.ACCEPTED.wireValue) {
                            return Transaction.abort()
                        }

                        val bookedFare = ((currentData.child("estimatedFareInr").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        if (bookedFare > 0L && amountInr > bookedFare) {
                            return Transaction.abort()
                        }
                        val fare = if (bookedFare > 0L) bookedFare else amountInr
                        val breakdown = calculateServiceOrderSettlement(
                            fareInr = fare,
                            isOnlinePayment = true,
                            operationsSettings = liveOpsSettings,
                            paymentGateway = "RAZORPAY"
                        )

                        currentData.child("status").value = ServiceBookingStatus.COMPLETED.wireValue
                        currentData.child("paymentMethod").value = "ONLINE_GATEWAY"
                        currentData.child("onlinePaidAmount").value = amountInr
                        currentData.child("onlinePaymentId").value = cleanPaymentId
                        currentData.child("onlinePaymentGateway").value = "RAZORPAY"
                        currentData.child("captainEarningInr").value = breakdown.captainNetEarningInr
                        currentData.child("captainOnlineCreditInr").value = breakdown.captainOnlineCreditInr
                        currentData.child("captainCashDebitInr").value = 0L
                        currentData.child("captainWalletDeltaInr").value = breakdown.captainWalletDeltaInr
                        currentData.child("sawariCommissionInr").value = breakdown.sawariDeductionInr
                        currentData.child("walletSettledAt").value = ServerValue.TIMESTAMP
                        currentData.child("completedAt").value = ServerValue.TIMESTAMP
                        currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                        if (!cont.isActive) return
                        when {
                            error != null -> cont.resumeWithException(error.toException())
                            !committed || snapshot == null -> cont.resumeWithException(
                                IllegalStateException("Scheduled ride must be assigned to a Captain and not already settled.")
                            )
                            else -> cont.resume(snapshot)
                        }
                    }
                })
            }

            val booking = committedSnap.toScheduledRide()
                ?: return Result.failure(IllegalStateException("Could not verify scheduled ride."))

            val outcome = applyCaptainServiceWalletSettlement(
                serviceKind = ServiceOrderKind.SCHEDULED_RIDE,
                orderId = bookingId,
                captainUid = booking.assignedCaptainUid,
                captainName = booking.assignedCaptainName,
                customerUid = user.userId,
                customerName = user.name.ifBlank { booking.passengerName },
                totalFareInr = booking.estimatedFareInr.coerceAtLeast(amountInr),
                isOnlinePayment = true,
                paymentGateway = "RAZORPAY",
                paymentId = cleanPaymentId,
                razorpayOrderId = razorpayOrderId.trim(),
                verificationMode = verificationMode,
                recordRazorpayGatewayLog = true,
                notifyCaptainOnlineCredit = true,
                liveOpsSettings = liveOpsSettings
            )
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- 4. LOCAL PARCEL / MEDICINE DELIVERY (parcel_deliveries/{id}) ----

    private fun DataSnapshot.toParcelOrder(): ParcelDeliveryOrder? {
        if (!exists()) return null
        val id = key.orEmpty()
        if (id.isBlank()) return null
        return ParcelDeliveryOrder(
            id = id,
            senderUid = str("senderUid"),
            senderName = str("senderName"),
            senderPhone = str("senderPhone"),
            receiverName = str("receiverName"),
            receiverPhone = str("receiverPhone"),
            pickupAddress = str("pickupAddress"),
            pickupLat = dbl("pickupLat", 0.0),
            pickupLng = dbl("pickupLng", 0.0),
            dropAddress = str("dropAddress"),
            dropLat = dbl("dropLat", 0.0),
            dropLng = dbl("dropLng", 0.0),
            distanceKm = dbl("distanceKm", 3.0),
            itemCategory = str("itemCategory", "Documents"),
            vehicleType = str("vehicleType", ParcelVehicleType.BIKE.wireValue),
            weightKg = lng("weightKg", 1L).toInt().coerceAtLeast(1),
            weightGrams = lng("weightGrams", 0L).coerceAtLeast(0L),
            weightLabel = str("weightLabel"),
            dimensionsLabel = str("dimensionsLabel"),
            instructions = str("instructions"),
            fareInr = lng("fareInr", 45L),
            baseFareInr = lng("baseFareInr", 0L).coerceAtLeast(0L),
            perKmRateInr = lng("perKmRateInr", 0L).coerceAtLeast(0L),
            captainEarningInr = lng("captainEarningInr", 0L).coerceAtLeast(0L),
            cashCollected = bool("cashCollected", false),
            baseFareDeductedInr = lng("baseFareDeductedInr", 0L).coerceAtLeast(0L),
            walletSettledAt = lng("walletSettledAt", 0L).coerceAtLeast(0L),
            deliveryOtp = str("deliveryOtp"),
            pickupParcelPhotoBase64 = str("pickupParcelPhotoBase64"),
            pickupParcelPhotoAt = lng("pickupParcelPhotoAt", 0L).coerceAtLeast(0L),
            dropParcelPhotoBase64 = str("dropParcelPhotoBase64"),
            dropParcelPhotoAt = lng("dropParcelPhotoAt", 0L).coerceAtLeast(0L),
            status = str("status", ServiceBookingStatus.OPEN.wireValue),
            captainUid = str("captainUid"),
            captainName = str("captainName"),
            captainPhone = str("captainPhone"),
            captainVehicle = str("captainVehicle"),
            rejectedBy = child("rejectedBy").children.mapNotNull { entry ->
                val rawVal = entry.value
                when {
                    rawVal == true || rawVal?.toString()?.equals("true", ignoreCase = true) == true -> entry.key
                    rawVal is String && rawVal.isNotBlank() -> rawVal
                    else -> null
                }
            },
            paymentMethod = str("paymentMethod"),
            onlinePaidAmount = lng("onlinePaidAmount", 0L).coerceAtLeast(0L),
            onlinePaymentId = str("onlinePaymentId"),
            onlinePaymentGateway = str("onlinePaymentGateway"),
            captainOnlineCreditInr = lng("captainOnlineCreditInr", 0L).coerceAtLeast(0L),
            captainCashDebitInr = lng("captainCashDebitInr", 0L).coerceAtLeast(0L),
            captainWalletDeltaInr = lng("captainWalletDeltaInr", 0L),
            sawariCommissionInr = lng("sawariCommissionInr", 0L).coerceAtLeast(0L),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    fun observeUserParcels(userUid: String): Flow<List<ParcelDeliveryOrder>> =
        observeNode(rtdb.getReference("parcel_deliveries")) { snap ->
            snap.children.mapNotNull { it.toParcelOrder() }
                .filter {
                    it.senderUid == userUid &&
                        !(it.status == ServiceBookingStatus.CANCELLED.wireValue && it.captainUid.isBlank())
                }
                .sortedByDescending { it.createdAt }
        }

    fun observeCaptainParcels(captainUid: String): Flow<List<ParcelDeliveryOrder>> =
        observeNode(rtdb.getReference("parcel_deliveries")) { snap ->
            snap.children.mapNotNull { it.toParcelOrder() }
                .filter { order ->
                    order.status == ServiceBookingStatus.OPEN.wireValue ||
                        (order.captainUid == captainUid &&
                            (order.status == ServiceBookingStatus.ACCEPTED.wireValue ||
                                order.status == ServiceBookingStatus.PICKED_UP.wireValue))
                }
                .sortedByDescending { it.createdAt }
        }

    fun observeCaptainParcelHistory(captainUid: String): Flow<List<ParcelDeliveryOrder>> =
        observeNode(rtdb.getReference("parcel_deliveries")) { snap ->
            snap.children.mapNotNull { it.toParcelOrder() }
                .filter { order ->
                    order.captainUid == captainUid &&
                        (order.status == ServiceBookingStatus.DELIVERED.wireValue ||
                            order.status == ServiceBookingStatus.COMPLETED.wireValue ||
                            order.status == ServiceBookingStatus.CANCELLED.wireValue)
                }
                .sortedByDescending { maxOf(it.updatedAt, it.createdAt) }
        }

    suspend fun createParcelDeliveryOrder(
        sender: SawariUser,
        pickupAddress: String,
        pickupLat: Double = 0.0,
        pickupLng: Double = 0.0,
        dropAddress: String,
        dropLat: Double = 0.0,
        dropLng: Double = 0.0,
        receiverName: String,
        receiverPhone: String,
        distanceKm: Double,
        itemCategory: String,
        vehicleType: ParcelVehicleType,
        weightGrams: Long,
        dimensionsLabel: String,
        instructions: String,
        fareInr: Long,
        baseFareInr: Long = 0L,
        perKmRateInr: Long = 0L
    ): Result<String> {
        return try {
            require(pickupAddress.isNotBlank() && dropAddress.isNotBlank()) { "Pickup and Drop addresses are required." }
            require(receiverName.isNotBlank()) { "Please enter receiver's name." }
            val cleanReceiverPhone = receiverPhone.filter { it.isDigit() }
            require(cleanReceiverPhone.length >= 10) { "Please enter a valid 10-digit receiver phone number." }
            require(weightGrams >= 1L) { "Please enter a valid parcel weight starting from 1 gram." }

            val safeWeightGrams = weightGrams.coerceAtLeast(1L)
            val roundedKg = kotlin.math.ceil(safeWeightGrams / 1000.0).toInt().coerceAtLeast(1)
            val formattedWeight = formatParcelWeightLabel(safeWeightGrams)
            val safeFare = fareInr.coerceAtLeast(10L)
            val defaultTier = ParcelSettingsConfig().configFor(vehicleType)
            val safeBaseFare = (if (baseFareInr > 0L) baseFareInr else defaultTier.baseFareInr).coerceIn(0L, safeFare)
            val safePerKmRate = (if (perKmRateInr > 0L) perKmRateInr else defaultTier.perKmInr).coerceAtLeast(0L)
            val captainPerKmEarning = (safeFare - safeBaseFare).coerceAtLeast(0L)

            val ref = rtdb.getReference("parcel_deliveries").push()
            val id = ref.key ?: "parcel_${System.currentTimeMillis()}"
            ref.setValue(
                mapOf(
                    "senderUid" to sender.userId,
                    "senderName" to sender.name.ifBlank { "Sawari User" }.take(80),
                    "senderPhone" to sender.phone.ifBlank { sender.userId }.take(15),
                    "receiverName" to receiverName.trim().take(80),
                    "receiverPhone" to cleanReceiverPhone.take(15),
                    "pickupAddress" to pickupAddress.trim().take(160),
                    "pickupLat" to pickupLat,
                    "pickupLng" to pickupLng,
                    "dropAddress" to dropAddress.trim().take(160),
                    "dropLat" to dropLat,
                    "dropLng" to dropLng,
                    "distanceKm" to distanceKm.coerceIn(1.0, 200.0),
                    "itemCategory" to itemCategory.trim().take(40),
                    "vehicleType" to vehicleType.wireValue,
                    "weightKg" to roundedKg,
                    "weightGrams" to safeWeightGrams,
                    "weightLabel" to formattedWeight,
                    "dimensionsLabel" to dimensionsLabel.trim().take(60),
                    "instructions" to instructions.trim().take(160),
                    "fareInr" to safeFare,
                    "baseFareInr" to safeBaseFare,
                    "perKmRateInr" to safePerKmRate,
                    "captainEarningInr" to captainPerKmEarning,
                    "cashCollected" to false,
                    "baseFareDeductedInr" to 0L,
                    "walletSettledAt" to 0L,
                    "deliveryOtp" to "",
                    "pickupParcelPhotoBase64" to "",
                    "pickupParcelPhotoAt" to 0L,
                    "dropParcelPhotoBase64" to "",
                    "dropParcelPhotoAt" to 0L,
                    "status" to ServiceBookingStatus.OPEN.wireValue,
                    "captainUid" to "",
                    "captainName" to "",
                    "captainPhone" to "",
                    "captainVehicle" to "",
                    "createdAt" to ServerValue.TIMESTAMP,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelParcelOrder(orderId: String): Result<Unit> = cancelServiceOrderSafely(
        node = "parcel_deliveries",
        id = orderId
    )

    suspend fun captainAcceptParcelOrder(orderId: String, captain: SawariCaptain): Result<Unit> {
        val claimedSnapResult = claimServiceOrderSnapshotAtomically(
            node = "parcel_deliveries",
            id = orderId,
            expectedStatus = ServiceBookingStatus.OPEN.wireValue,
            captain = captain,
            captainUidField = "captainUid",
            captainNameField = "captainName",
            captainPhoneField = "captainPhone",
            captainVehicleField = "captainVehicle",
            vehicleMatches = { data ->
                val parcelVehicleRaw = data.child("vehicleType").getValue(String::class.java).orEmpty()
                doesCaptainMatchParcelOrder(captain.vehicleType, parcelVehicleRaw)
            },
            onApplyClaim = { currentData ->
                val existingOtp = currentData.child("deliveryOtp").getValue(String::class.java).orEmpty().trim()
                val parcelOtp = if (existingOtp.length == 4 && existingOtp.all { it.isDigit() }) {
                    existingOtp
                } else {
                    generateFourDigitOtp()
                }
                currentData.child("deliveryOtp").value = parcelOtp
            }
        )
        val committedSnap = claimedSnapResult.getOrElse { return Result.failure(it) }
        val senderUid = committedSnap.child("senderUid").getValue(String::class.java).orEmpty().trim()
        val parcelOtp = committedSnap.child("deliveryOtp").getValue(String::class.java).orEmpty().trim()
        if (senderUid.isNotBlank() && parcelOtp.length == 4) {
            runCatching {
                val senderToken = fetchSingleValue(rtdb.getReference("users").child(senderUid).child("fcmToken"))
                    ?.value?.toString().orEmpty().trim()
                val pushPayload = buildMap<String, Any> {
                    put("type", "parcel_otp")
                    put("title", PARCEL_OTP_NOTIFICATION_TITLE)
                    put("body", formatParcelOtpNotificationBody(parcelOtp))
                    put("channelId", NOTIFICATION_CHANNEL_OTP)
                    put("orderId", orderId)
                    put("priority", "high")
                    put("otp", parcelOtp)
                    if (senderToken.isNotBlank()) put("targetFcmToken", senderToken)
                    put("createdAt", ServerValue.TIMESTAMP)
                }
                rootRef.child("pushNotifications/users/$senderUid/parcel_otp_$orderId").setValue(pushPayload).await()
            }
        }
        return Result.success(Unit)
    }

    suspend fun captainVerifyParcelOtpAndMarkPickedUp(
        orderId: String,
        enteredOtp: String,
        pickupPhotoBase64: String
    ): Result<Unit> {
        return try {
            require(orderId.isNotBlank()) { "Parcel order ID missing." }
            val cleanPhoto = pickupPhotoBase64.trim()
            require(cleanPhoto.isNotBlank()) {
                "Please capture a live Pickup photo of the parcel first."
            }
            val orderSnap = fetchSingleValue(rtdb.getReference("parcel_deliveries").child(orderId))
                ?: throw IllegalStateException("Parcel order not found.")
            val status = orderSnap.child("status").getValue(String::class.java).orEmpty()
            require(status == ServiceBookingStatus.ACCEPTED.wireValue) {
                "Parcel must be accepted before pickup verification."
            }
            val expectedOtp = orderSnap.child("deliveryOtp").getValue(String::class.java).orEmpty().trim()
            require(validateFourDigitPickupOtp(expectedOtp, enteredOtp)) {
                "Invalid OTP"
            }

            val senderUid = orderSnap.child("senderUid").getValue(String::class.java).orEmpty().trim()
            val updates = mutableMapOf<String, Any?>(
                "parcel_deliveries/$orderId/status" to ServiceBookingStatus.PICKED_UP.wireValue,
                "parcel_deliveries/$orderId/pickupParcelPhotoBase64" to cleanPhoto,
                "parcel_deliveries/$orderId/pickupParcelPhotoAt" to ServerValue.TIMESTAMP,
                "parcel_deliveries/$orderId/pickedUpAt" to ServerValue.TIMESTAMP,
                "parcel_deliveries/$orderId/updatedAt" to ServerValue.TIMESTAMP
            )
            if (senderUid.isNotBlank()) {
                updates["pushNotifications/users/$senderUid/parcel_picked_$orderId"] = mapOf(
                    "type" to "parcel_picked_up",
                    "title" to "Parcel Picked Up • In Progress",
                    "body" to "Captain has captured the pickup photo, verified your OTP, and started delivery.",
                    "channelId" to NOTIFICATION_CHANNEL_GENERAL,
                    "orderId" to orderId,
                    "createdAt" to ServerValue.TIMESTAMP
                )
            }
            rootRef.updateChildren(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun captainUpdateParcelStatus(orderId: String, newStatus: ServiceBookingStatus): Result<Unit> =
        updateBookingStatus(
            node = "parcel_deliveries",
            id = orderId,
            newStatus = newStatus.wireValue
        )

    /**
     * Atomically completes a Parcel delivery upon Cash Collection:
     * 1. Runs an RTDB transaction on `parcel_deliveries/{orderId}` so double-taps can never double-deduct.
     * 2. Captain collects total cash (`fareInr`); Platform's Base Fare (`baseFareInr`) is deducted from
     *    `captains/{captainUid}/promoWalletBalance`, leaving Captain with the per-km earning.
     * 3. Records a transparent DEBIT entry in `captains/{captainUid}/promoTransactions/parcel_base_fare_{orderId}`,
     *    updates platform revenue stats (`appStats/platformFeeStats` + `platformFeeLogs/parcel_{orderId}`),
     *    and triggers Auto Off-Duty if the wallet drops below the Admin negative balance limit.
     */
    suspend fun captainCompleteParcelDeliveryWithCash(
        orderId: String,
        captainUid: String,
        dropPhotoBase64: String,
        parcelSettings: ParcelSettingsConfig = ParcelSettingsConfig()
    ): Result<ParcelDeliveryCompletionResult> = captainCompleteParcelDelivery(
        orderId = orderId,
        captainUid = captainUid,
        dropPhotoBase64 = dropPhotoBase64,
        isOnlineQrPayment = false,
        parcelSettings = parcelSettings
    )

    suspend fun captainCompleteParcelDelivery(
        orderId: String,
        captainUid: String,
        dropPhotoBase64: String,
        isOnlineQrPayment: Boolean = false,
        parcelSettings: ParcelSettingsConfig = ParcelSettingsConfig()
    ): Result<ParcelDeliveryCompletionResult> {
        return try {
            require(orderId.isNotBlank()) { "Parcel order ID missing." }
            require(captainUid.isNotBlank()) { "Captain ID missing." }
            val cleanDropPhoto = dropPhotoBase64.trim()
            require(cleanDropPhoto.isNotBlank()) {
                "Please capture a live Drop / Delivery photo of the parcel before completing."
            }

            val liveOpsSettings = fetchLiveOperationsSettings().forCaptainDutyPassStatus(
                fetchCaptainDutyPassWaiver(captainUid)
            )
            val qrPaymentId = if (isOnlineQrPayment) "SAWARI_QR_PARCEL_${System.currentTimeMillis()}" else ""
            val orderRef = rtdb.getReference("parcel_deliveries").child(orderId)

            val committedSnapshot: DataSnapshot = suspendCancellableCoroutine { cont ->
                orderRef.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val currentStatus = currentData.child("status").getValue(String::class.java).orEmpty()
                        val assignedCap = currentData.child("captainUid").getValue(String::class.java).orEmpty()
                        val alreadySettledAt = (currentData.child("walletSettledAt").value as? Number)?.toLong() ?: 0L
                        val alreadyCashCollected = currentData.child("cashCollected").getValue(Boolean::class.java) == true

                        if (assignedCap.isBlank() || assignedCap != captainUid) {
                            return Transaction.abort()
                        }
                        if (alreadySettledAt > 0L || alreadyCashCollected ||
                            currentStatus == ServiceBookingStatus.DELIVERED.wireValue ||
                            currentStatus == ServiceBookingStatus.COMPLETED.wireValue ||
                            currentStatus == ServiceBookingStatus.CANCELLED.wireValue ||
                            currentStatus == ServiceBookingStatus.OPEN.wireValue
                        ) {
                            return Transaction.abort()
                        }

                        val totalFare = ((currentData.child("fareInr").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        val existingOnline = ((currentData.child("onlinePaidAmount").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        val existingGateway = currentData.child("onlinePaymentGateway").getValue(String::class.java).orEmpty()
                        val effectiveOnline = existingOnline > 0L || isOnlineQrPayment
                        val resolvedGateway = when {
                            existingGateway.isNotBlank() -> existingGateway
                            isOnlineQrPayment -> "SAWARI_QR"
                            else -> ""
                        }

                        val breakdown = calculateServiceOrderSettlement(
                            fareInr = totalFare,
                            isOnlinePayment = effectiveOnline,
                            operationsSettings = liveOpsSettings,
                            paymentGateway = resolvedGateway
                        )

                        currentData.child("status").value = ServiceBookingStatus.DELIVERED.wireValue
                        currentData.child("cashCollected").value = !effectiveOnline
                        currentData.child("paymentMethod").value = breakdown.paymentMethodWire
                        if (effectiveOnline) {
                            currentData.child("onlinePaidAmount").value = if (existingOnline > 0L) existingOnline else totalFare
                            if (currentData.child("onlinePaymentId").getValue(String::class.java).isNullOrBlank() && qrPaymentId.isNotBlank()) {
                                currentData.child("onlinePaymentId").value = qrPaymentId
                            }
                            currentData.child("onlinePaymentGateway").value = breakdown.paymentGateway
                        }
                        currentData.child("dropParcelPhotoBase64").value = cleanDropPhoto
                        currentData.child("dropParcelPhotoAt").value = ServerValue.TIMESTAMP
                        currentData.child("captainEarningInr").value = breakdown.captainNetEarningInr
                        currentData.child("baseFareDeductedInr").value = breakdown.captainCashDebitInr
                        currentData.child("captainOnlineCreditInr").value = breakdown.captainOnlineCreditInr
                        currentData.child("captainCashDebitInr").value = breakdown.captainCashDebitInr
                        currentData.child("captainWalletDeltaInr").value = breakdown.captainWalletDeltaInr
                        currentData.child("sawariCommissionInr").value = breakdown.sawariDeductionInr
                        currentData.child("walletSettledAt").value = ServerValue.TIMESTAMP
                        currentData.child("deliveredAt").value = ServerValue.TIMESTAMP
                        currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                        if (!cont.isActive) return
                        when {
                            error != null -> cont.resumeWithException(error.toException())
                            !committed || snapshot == null -> cont.resumeWithException(
                                IllegalStateException("Parcel already delivered or no longer assigned to you.")
                            )
                            else -> cont.resume(snapshot)
                        }
                    }
                })
            }

            val committedOrder = committedSnapshot.toParcelOrder()
                ?: return Result.failure(IllegalStateException("Could not verify delivered parcel details."))

            val outcome = applyCaptainServiceWalletSettlement(
                serviceKind = ServiceOrderKind.PARCEL,
                orderId = orderId,
                captainUid = captainUid,
                captainName = committedOrder.captainName,
                customerUid = committedOrder.senderUid,
                customerName = committedOrder.senderName,
                totalFareInr = committedOrder.fareInr,
                isOnlinePayment = committedOrder.isPaidOnline,
                paymentGateway = committedOrder.onlinePaymentGateway,
                paymentId = committedOrder.onlinePaymentId.ifBlank { qrPaymentId },
                recordSawariQrLog = isOnlineQrPayment && committedOrder.onlinePaymentGateway.equals("SAWARI_QR", ignoreCase = true),
                liveOpsSettings = liveOpsSettings
            )
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Records a User's online Razorpay payment for an active Parcel order.
     * Preserves mandatory Drop Photo proof: once paid, Captain sees "Paid Online (Razorpay)"
     * and upon capturing the Drop Photo, Captain's wallet is automatically credited.
     */
    suspend fun recordParcelOnlineRazorpayPayment(
        orderId: String,
        user: SawariUser,
        amountInr: Long,
        razorpayPaymentId: String,
        razorpayOrderId: String,
        verificationMode: String
    ): Result<Unit> {
        return try {
            val cleanPaymentId = razorpayPaymentId.trim()
            require(orderId.isNotBlank() && cleanPaymentId.isNotBlank()) { "Parcel ID & Razorpay Payment ID required." }
            require(amountInr > 0L) { "Online payment amount must be positive." }

            val paymentKey = SawariRazorpayHelper.sanitizePaymentKey(cleanPaymentId)
            require(paymentKey.isNotBlank()) { "Invalid Razorpay Payment ID." }

            // Atomic replay-protection lock on razorpayPayments/{paymentKey}
            claimRazorpayPaymentAtomically(
                paymentKey = paymentKey,
                payload = mapOf(
                    "paymentId" to cleanPaymentId,
                    "orderId" to razorpayOrderId.trim(),
                    "gateway" to "RAZORPAY",
                    "purpose" to ServiceOrderKind.PARCEL.razorpayPurposeTag,
                    "referenceId" to orderId,
                    "serviceType" to "PARCEL",
                    "payerRole" to "USER",
                    "payerUid" to user.userId,
                    "payerName" to user.name.take(80),
                    "amountInr" to amountInr,
                    "verificationMode" to verificationMode,
                    "status" to "captured",
                    "createdAt" to ServerValue.TIMESTAMP
                )
            )

            val orderRef = rtdb.getReference("parcel_deliveries").child(orderId)
            val committedSnap: DataSnapshot = suspendCancellableCoroutine { cont ->
                orderRef.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val senderUid = currentData.child("senderUid").getValue(String::class.java).orEmpty()
                        val assignedCap = currentData.child("captainUid").getValue(String::class.java).orEmpty()
                        val status = currentData.child("status").getValue(String::class.java).orEmpty()
                        val existingOnline = ((currentData.child("onlinePaidAmount").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        val bookedFare = ((currentData.child("fareInr").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        if (senderUid != user.userId || assignedCap.isBlank() || existingOnline > 0L) {
                            return Transaction.abort()
                        }
                        if (bookedFare > 0L && amountInr > bookedFare) {
                            return Transaction.abort()
                        }
                        if (status != ServiceBookingStatus.ACCEPTED.wireValue &&
                            status != ServiceBookingStatus.PICKED_UP.wireValue
                        ) {
                            return Transaction.abort()
                        }
                        currentData.child("paymentMethod").value = "ONLINE_GATEWAY"
                        currentData.child("onlinePaidAmount").value = amountInr
                        currentData.child("onlinePaymentId").value = cleanPaymentId
                        currentData.child("onlinePaymentGateway").value = "RAZORPAY"
                        currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                        if (!cont.isActive) return
                        when {
                            error != null -> cont.resumeWithException(error.toException())
                            !committed || snapshot == null -> cont.resumeWithException(
                                IllegalStateException("Parcel is already paid online or not yet assigned to a Captain.")
                            )
                            else -> cont.resume(snapshot)
                        }
                    }
                })
            }

            val order = committedSnap.toParcelOrder()
                ?: return Result.failure(IllegalStateException("Could not verify parcel payment update."))

            val updates = mutableMapOf<String, Any?>()
            updates["razorpayPayments/$paymentKey"] = mapOf(
                "paymentId" to cleanPaymentId,
                "orderId" to razorpayOrderId.trim(),
                "gateway" to "RAZORPAY",
                "purpose" to ServiceOrderKind.PARCEL.razorpayPurposeTag,
                "referenceId" to orderId,
                "serviceType" to "PARCEL",
                "payerRole" to "USER",
                "payerUid" to user.userId,
                "payerName" to user.name.ifBlank { order.senderName },
                "captainUid" to order.captainUid,
                "captainName" to order.captainName,
                "amountInr" to amountInr,
                "verificationMode" to verificationMode,
                "status" to "captured",
                "createdAt" to ServerValue.TIMESTAMP
            )
            if (order.captainUid.isNotBlank()) {
                updates["pushNotifications/captains/${order.captainUid}/parcel_online_paid_$orderId"] = mapOf(
                    "type" to "parcel_online_paid",
                    "title" to "Parcel Paid Online (₹$amountInr)",
                    "body" to "${user.name.ifBlank { "Sender" }} paid ₹$amountInr online via Razorpay. Do NOT collect cash — take Drop Photo at delivery to credit your wallet!",
                    "channelId" to NOTIFICATION_CHANNEL_GENERAL,
                    "rideId" to orderId,
                    "read" to false,
                    "createdAt" to ServerValue.TIMESTAMP
                )
            }
            rootRef.updateChildren(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun captainRejectParcelOrder(orderId: String, captainUid: String): Result<Unit> {
        return try {
            require(orderId.isNotBlank() && captainUid.isNotBlank()) { "Parcel ID and Captain ID required." }
            rootRef.updateChildren(
                mapOf(
                    "parcel_deliveries/$orderId/rejectedBy/$captainUid" to true,
                    "parcel_deliveries/$orderId/updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- 5. HOURLY RENTAL & OUTSTATION BOOKINGS (rental_outstation_bookings/{id}) ----

    private fun DataSnapshot.toRentalOutstationBooking(): RentalOutstationBooking? {
        if (!exists()) return null
        val id = key.orEmpty()
        if (id.isBlank()) return null
        return RentalOutstationBooking(
            id = id,
            passengerUid = str("passengerUid"),
            passengerName = str("passengerName"),
            passengerPhone = str("passengerPhone"),
            tripMode = str("tripMode", TRIP_MODE_RENTAL),
            packageTitle = str("packageTitle"),
            vehicleType = str("vehicleType", VehicleType.AUTO.name),
            pickupAddress = str("pickupAddress"),
            dropAddress = str("dropAddress"),
            destinationCity = str("destinationCity"),
            durationHours = lng("durationHours", 2L).toInt().coerceAtLeast(1),
            includedKm = lng("includedKm", 20L).toInt().coerceAtLeast(5),
            scheduledForMillis = lng("scheduledForMillis", 0L),
            fareInr = lng("fareInr", 249L),
            roundTrip = bool("roundTrip", false),
            notes = str("notes"),
            status = str("status", ServiceBookingStatus.OPEN.wireValue),
            captainUid = str("captainUid"),
            captainName = str("captainName"),
            captainPhone = str("captainPhone"),
            captainVehicle = str("captainVehicle"),
            paymentMethod = str("paymentMethod"),
            onlinePaidAmount = lng("onlinePaidAmount", 0L).coerceAtLeast(0L),
            onlinePaymentId = str("onlinePaymentId"),
            onlinePaymentGateway = str("onlinePaymentGateway"),
            captainEarningInr = lng("captainEarningInr", 0L).coerceAtLeast(0L),
            captainOnlineCreditInr = lng("captainOnlineCreditInr", 0L).coerceAtLeast(0L),
            captainCashDebitInr = lng("captainCashDebitInr", 0L).coerceAtLeast(0L),
            captainWalletDeltaInr = lng("captainWalletDeltaInr", 0L),
            sawariCommissionInr = lng("sawariCommissionInr", 0L).coerceAtLeast(0L),
            walletSettledAt = lng("walletSettledAt", 0L).coerceAtLeast(0L),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    fun observeUserRentalOutstation(userUid: String): Flow<List<RentalOutstationBooking>> =
        observeNode(rtdb.getReference("rental_outstation_bookings")) { snap ->
            snap.children.mapNotNull { it.toRentalOutstationBooking() }
                .filter {
                    it.passengerUid == userUid &&
                        !(it.status == ServiceBookingStatus.CANCELLED.wireValue && it.captainUid.isBlank())
                }
                .sortedByDescending { it.createdAt }
        }

    fun observeCaptainRentalOutstation(captainUid: String): Flow<List<RentalOutstationBooking>> =
        observeNode(rtdb.getReference("rental_outstation_bookings")) { snap ->
            snap.children.mapNotNull { it.toRentalOutstationBooking() }
                .filter { booking ->
                    booking.status == ServiceBookingStatus.OPEN.wireValue ||
                        (booking.captainUid == captainUid && booking.status == ServiceBookingStatus.ACCEPTED.wireValue)
                }
                .sortedByDescending { it.createdAt }
        }

    suspend fun createRentalOutstationBooking(
        passenger: SawariUser,
        tripMode: String,
        packageTitle: String,
        vehicleType: VehicleType,
        pickupAddress: String,
        dropAddress: String,
        destinationCity: String,
        durationHours: Int,
        includedKm: Int,
        scheduledForMillis: Long,
        fareInr: Long,
        roundTrip: Boolean,
        notes: String
    ): Result<String> {
        return try {
            require(pickupAddress.isNotBlank()) { "Please enter your pickup location." }
            require(dropAddress.isNotBlank()) { "Please enter your drop location." }
            require(packageTitle.isNotBlank()) { "Please select a package or route." }

            val ref = rtdb.getReference("rental_outstation_bookings").push()
            val id = ref.key ?: "rent_${System.currentTimeMillis()}"
            ref.setValue(
                mapOf(
                    "passengerUid" to passenger.userId,
                    "passengerName" to passenger.name.ifBlank { "Sawari Rider" }.take(80),
                    "passengerPhone" to passenger.phone.ifBlank { passenger.userId }.take(15),
                    "tripMode" to tripMode,
                    "packageTitle" to packageTitle.trim().take(80),
                    "vehicleType" to vehicleType.name,
                    "pickupAddress" to pickupAddress.trim().take(160),
                    "dropAddress" to dropAddress.trim().take(160),
                    "destinationCity" to destinationCity.trim().take(80),
                    "durationHours" to durationHours.coerceAtLeast(1),
                    "includedKm" to includedKm.coerceAtLeast(5),
                    "scheduledForMillis" to scheduledForMillis,
                    "fareInr" to fareInr.coerceAtLeast(99L),
                    "roundTrip" to roundTrip,
                    "notes" to notes.trim().take(160),
                    "status" to ServiceBookingStatus.OPEN.wireValue,
                    "captainUid" to "",
                    "captainName" to "",
                    "captainPhone" to "",
                    "captainVehicle" to "",
                    "createdAt" to ServerValue.TIMESTAMP,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelRentalOutstationBooking(bookingId: String): Result<Unit> = cancelServiceOrderSafely(
        node = "rental_outstation_bookings",
        id = bookingId
    )

    suspend fun captainAcceptRentalOutstation(bookingId: String, captain: SawariCaptain): Result<Unit> =
        claimServiceOrderAtomically(
            node = "rental_outstation_bookings",
            id = bookingId,
            expectedStatus = ServiceBookingStatus.OPEN.wireValue,
            captain = captain,
            captainUidField = "captainUid",
            captainNameField = "captainName",
            captainPhoneField = "captainPhone",
            captainVehicleField = "captainVehicle",
            vehicleMatches = { data ->
                val bookingVehicleRaw = data.child("vehicleType").getValue(String::class.java)
                VehicleType.fromRaw(bookingVehicleRaw) == VehicleType.fromRaw(captain.vehicleType)
            }
        )

    suspend fun captainCompleteRentalOutstation(bookingId: String): Result<Unit> = updateBookingStatus(
        node = "rental_outstation_bookings",
        id = bookingId,
        newStatus = ServiceBookingStatus.COMPLETED.wireValue
    )

    suspend fun captainCompleteRentalOutstationWithSettlement(
        bookingId: String,
        captainUid: String,
        isOnlineQrPayment: Boolean = false
    ): Result<ParcelDeliveryCompletionResult> {
        return try {
            require(bookingId.isNotBlank()) { "Rental / Outstation booking ID missing." }
            require(captainUid.isNotBlank()) { "Captain ID missing." }

            val liveOpsSettings = fetchLiveOperationsSettings().forCaptainDutyPassStatus(
                fetchCaptainDutyPassWaiver(captainUid)
            )
            val qrPaymentId = if (isOnlineQrPayment) "SAWARI_QR_RENTAL_${System.currentTimeMillis()}" else ""
            val ref = rtdb.getReference("rental_outstation_bookings").child(bookingId)

            val committedSnap: DataSnapshot = suspendCancellableCoroutine { cont ->
                ref.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val currentStatus = currentData.child("status").getValue(String::class.java).orEmpty()
                        val assignedCap = currentData.child("captainUid").getValue(String::class.java).orEmpty()
                        val alreadySettledAt = (currentData.child("walletSettledAt").value as? Number)?.toLong() ?: 0L
                        if (assignedCap.isBlank() || assignedCap != captainUid) return Transaction.abort()
                        if (alreadySettledAt > 0L ||
                            currentStatus == ServiceBookingStatus.COMPLETED.wireValue ||
                            currentStatus == ServiceBookingStatus.CANCELLED.wireValue ||
                            currentStatus == ServiceBookingStatus.OPEN.wireValue
                        ) {
                            return Transaction.abort()
                        }

                        val fare = ((currentData.child("fareInr").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        val existingOnline = ((currentData.child("onlinePaidAmount").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        val existingGateway = currentData.child("onlinePaymentGateway").getValue(String::class.java).orEmpty()
                        val effectiveOnline = existingOnline > 0L || isOnlineQrPayment
                        val resolvedGateway = when {
                            existingGateway.isNotBlank() -> existingGateway
                            isOnlineQrPayment -> "SAWARI_QR"
                            else -> ""
                        }
                        val breakdown = calculateServiceOrderSettlement(
                            fareInr = fare,
                            isOnlinePayment = effectiveOnline,
                            operationsSettings = liveOpsSettings,
                            paymentGateway = resolvedGateway
                        )

                        currentData.child("status").value = ServiceBookingStatus.COMPLETED.wireValue
                        currentData.child("paymentMethod").value = breakdown.paymentMethodWire
                        if (effectiveOnline) {
                            currentData.child("onlinePaidAmount").value = if (existingOnline > 0L) existingOnline else fare
                            if (currentData.child("onlinePaymentId").getValue(String::class.java).isNullOrBlank() && qrPaymentId.isNotBlank()) {
                                currentData.child("onlinePaymentId").value = qrPaymentId
                            }
                            currentData.child("onlinePaymentGateway").value = breakdown.paymentGateway
                        }
                        currentData.child("captainEarningInr").value = breakdown.captainNetEarningInr
                        currentData.child("captainOnlineCreditInr").value = breakdown.captainOnlineCreditInr
                        currentData.child("captainCashDebitInr").value = breakdown.captainCashDebitInr
                        currentData.child("captainWalletDeltaInr").value = breakdown.captainWalletDeltaInr
                        currentData.child("sawariCommissionInr").value = breakdown.sawariDeductionInr
                        currentData.child("walletSettledAt").value = ServerValue.TIMESTAMP
                        currentData.child("completedAt").value = ServerValue.TIMESTAMP
                        currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                        if (!cont.isActive) return
                        when {
                            error != null -> cont.resumeWithException(error.toException())
                            !committed || snapshot == null -> cont.resumeWithException(
                                IllegalStateException("Rental / Outstation trip already completed or no longer assigned to you.")
                            )
                            else -> cont.resume(snapshot)
                        }
                    }
                })
            }

            val booking = committedSnap.toRentalOutstationBooking()
                ?: return Result.failure(IllegalStateException("Could not verify completed rental/outstation trip."))

            val outcome = applyCaptainServiceWalletSettlement(
                serviceKind = ServiceOrderKind.RENTAL_OUTSTATION,
                orderId = bookingId,
                captainUid = captainUid,
                captainName = booking.captainName,
                customerUid = booking.passengerUid,
                customerName = booking.passengerName,
                totalFareInr = booking.fareInr,
                isOnlinePayment = booking.isPaidOnline,
                paymentGateway = booking.onlinePaymentGateway,
                paymentId = booking.onlinePaymentId.ifBlank { qrPaymentId },
                recordSawariQrLog = isOnlineQrPayment && booking.onlinePaymentGateway.equals("SAWARI_QR", ignoreCase = true),
                liveOpsSettings = liveOpsSettings
            )
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun recordRentalOnlineRazorpayPaymentAndComplete(
        bookingId: String,
        user: SawariUser,
        amountInr: Long,
        razorpayPaymentId: String,
        razorpayOrderId: String,
        verificationMode: String
    ): Result<ParcelDeliveryCompletionResult> {
        return try {
            val cleanPaymentId = razorpayPaymentId.trim()
            require(bookingId.isNotBlank() && cleanPaymentId.isNotBlank()) { "Booking & payment ID required." }
            require(amountInr > 0L) { "Online payment amount must be positive." }

            val paymentKey = SawariRazorpayHelper.sanitizePaymentKey(cleanPaymentId)
            require(paymentKey.isNotBlank()) { "Invalid Razorpay Payment ID." }

            // Atomic replay-protection lock on razorpayPayments/{paymentKey}
            claimRazorpayPaymentAtomically(
                paymentKey = paymentKey,
                payload = mapOf(
                    "paymentId" to cleanPaymentId,
                    "orderId" to razorpayOrderId.trim(),
                    "gateway" to "RAZORPAY",
                    "purpose" to ServiceOrderKind.RENTAL_OUTSTATION.razorpayPurposeTag,
                    "referenceId" to bookingId,
                    "serviceType" to ServiceOrderKind.RENTAL_OUTSTATION.name,
                    "payerRole" to "USER",
                    "payerUid" to user.userId,
                    "payerName" to user.name.take(80),
                    "amountInr" to amountInr,
                    "verificationMode" to verificationMode,
                    "status" to "captured",
                    "createdAt" to ServerValue.TIMESTAMP
                )
            )

            val ref = rtdb.getReference("rental_outstation_bookings").child(bookingId)
            val assignedCapUid = runCatching {
                ref.child("captainUid").get().await().value?.toString().orEmpty().trim()
            }.getOrDefault("")
            val liveOpsSettings = fetchLiveOperationsSettings().forCaptainDutyPassStatus(
                fetchCaptainDutyPassWaiver(assignedCapUid)
            )
            val committedSnap: DataSnapshot = suspendCancellableCoroutine { cont ->
                ref.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val currentStatus = currentData.child("status").getValue(String::class.java).orEmpty()
                        val passengerUid = currentData.child("passengerUid").getValue(String::class.java).orEmpty()
                        val assignedCap = currentData.child("captainUid").getValue(String::class.java).orEmpty()
                        val alreadySettledAt = (currentData.child("walletSettledAt").value as? Number)?.toLong() ?: 0L
                        if (passengerUid != user.userId || assignedCap.isBlank()) return Transaction.abort()
                        if (alreadySettledAt > 0L || currentStatus != ServiceBookingStatus.ACCEPTED.wireValue) {
                            return Transaction.abort()
                        }

                        val bookedFare = ((currentData.child("fareInr").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        if (bookedFare > 0L && amountInr > bookedFare) {
                            return Transaction.abort()
                        }
                        val fare = if (bookedFare > 0L) bookedFare else amountInr
                        val breakdown = calculateServiceOrderSettlement(
                            fareInr = fare,
                            isOnlinePayment = true,
                            operationsSettings = liveOpsSettings,
                            paymentGateway = "RAZORPAY"
                        )

                        currentData.child("status").value = ServiceBookingStatus.COMPLETED.wireValue
                        currentData.child("paymentMethod").value = "ONLINE_GATEWAY"
                        currentData.child("onlinePaidAmount").value = amountInr
                        currentData.child("onlinePaymentId").value = cleanPaymentId
                        currentData.child("onlinePaymentGateway").value = "RAZORPAY"
                        currentData.child("captainEarningInr").value = breakdown.captainNetEarningInr
                        currentData.child("captainOnlineCreditInr").value = breakdown.captainOnlineCreditInr
                        currentData.child("captainCashDebitInr").value = 0L
                        currentData.child("captainWalletDeltaInr").value = breakdown.captainWalletDeltaInr
                        currentData.child("sawariCommissionInr").value = breakdown.sawariDeductionInr
                        currentData.child("walletSettledAt").value = ServerValue.TIMESTAMP
                        currentData.child("completedAt").value = ServerValue.TIMESTAMP
                        currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                        if (!cont.isActive) return
                        when {
                            error != null -> cont.resumeWithException(error.toException())
                            !committed || snapshot == null -> cont.resumeWithException(
                                IllegalStateException("Rental / Outstation trip must be assigned to a Captain and not already settled.")
                            )
                            else -> cont.resume(snapshot)
                        }
                    }
                })
            }

            val booking = committedSnap.toRentalOutstationBooking()
                ?: return Result.failure(IllegalStateException("Could not verify rental/outstation booking."))

            val outcome = applyCaptainServiceWalletSettlement(
                serviceKind = ServiceOrderKind.RENTAL_OUTSTATION,
                orderId = bookingId,
                captainUid = booking.captainUid,
                captainName = booking.captainName,
                customerUid = user.userId,
                customerName = user.name.ifBlank { booking.passengerName },
                totalFareInr = booking.fareInr.coerceAtLeast(amountInr),
                isOnlinePayment = true,
                paymentGateway = "RAZORPAY",
                paymentId = cleanPaymentId,
                razorpayOrderId = razorpayOrderId.trim(),
                verificationMode = verificationMode,
                recordRazorpayGatewayLog = true,
                notifyCaptainOnlineCredit = true,
                liveOpsSettings = liveOpsSettings
            )
            Result.success(outcome)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- SHARED UNIFIED SERVICE ORDER WALLET SETTLEMENT ENGINE ----

    private suspend fun fetchLiveOperationsSettings(): OperationsSettings {
        val snap = runCatching {
            rtdb.getReference("appConfig").child("operationsSettings").get().await()
        }.getOrNull() ?: return OperationsSettings()

        val rawPlatformFee = snap.lng("platformFeeInr", DEFAULT_PLATFORM_FEE_INR).coerceAtLeast(0L)
        val rawMaxNeg = snap.lng("captainWalletMaxNegativeLimitInr", DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR)
        val maxNeg = if (rawMaxNeg > 0L) -rawMaxNeg else rawMaxNeg

        val fallbackCommPct = when {
            snap.hasChild("commissionPercent") -> snap.dbl("commissionPercent", 0.0).coerceIn(0.0, 100.0)
            snap.hasChild("captainCommissionPercent") -> snap.dbl("captainCommissionPercent", 0.0).coerceIn(0.0, 100.0)
            else -> 0.0
        }
        val cashMode = snap.str("cashWalletDebitMode", SETTLEMENT_MODE_FLAT)
        val cashFlat = snap.lng("cashWalletDebitFlatInr", -1L)
        val cashPct = if (snap.hasChild("cashWalletDebitPercent")) {
            snap.dbl("cashWalletDebitPercent", 0.0).coerceIn(0.0, 100.0)
        } else fallbackCommPct

        val onlineMode = snap.str("onlineWalletCreditMode", SETTLEMENT_MODE_FLAT)
        val onlineFlat = snap.lng("onlinePlatformDeductionFlatInr", -1L)
        val hasDirectCreditPct = snap.hasChild("onlineCaptainCreditPercent")
        val onlineCreditPct = when {
            hasDirectCreditPct -> snap.dbl("onlineCaptainCreditPercent", 100.0).coerceIn(0.0, 100.0)
            snap.hasChild("onlineCommissionPercent") -> (100.0 - snap.dbl("onlineCommissionPercent", 0.0).coerceIn(0.0, 100.0)).coerceIn(0.0, 100.0)
            fallbackCommPct > 0.0 -> (100.0 - fallbackCommPct).coerceIn(0.0, 100.0)
            else -> 100.0
        }

        return OperationsSettings(
            platformFeeInr = rawPlatformFee,
            captainWalletMaxNegativeLimitInr = maxNeg,
            cashWalletDebitMode = cashMode,
            cashWalletDebitFlatInr = cashFlat,
            cashWalletDebitPercent = cashPct,
            onlineWalletCreditMode = onlineMode,
            onlineCaptainCreditPercent = onlineCreditPct,
            onlinePlatformDeductionFlatInr = onlineFlat
        )
    }

    private suspend fun fetchCaptainDutyPassWaiver(captainUid: String): Boolean {
        val cleanUid = captainUid.trim()
        if (cleanUid.isBlank()) return false
        val nowMillis = System.currentTimeMillis()
        val capSnap = runCatching {
            rtdb.getReference("captains").child(cleanUid).get().await()
        }.getOrNull() ?: return false
        val rawStatus = capSnap.str("status", "active")
        val isSuspended = capSnap.bool("isSuspended", false) ||
            rawStatus.equals("blocked", ignoreCase = true) ||
            rawStatus.equals("suspended", ignoreCase = true)
        val dutyPassPaused = capSnap.bool("dutyPassPaused", false)
        if (isSuspended || dutyPassPaused) return false
        val campaignSnap = runCatching {
            rtdb.getReference("appConfig").child("globalFreePassCampaign").get().await()
        }.getOrNull()
        val globalFreePassActive = if (campaignSnap != null && campaignSnap.bool("enabled", false)) {
            val start = campaignSnap.lng("startTimeMillis", 0L)
            val end = campaignSnap.lng("endTimeMillis", 0L)
            (start <= 0L || nowMillis >= start) && (end <= 0L || nowMillis <= end)
        } else false
        if (globalFreePassActive) return true
        val activeEntryExpiry = capSnap.child("activeDutyPass").lng("expiresAt", 0L)
        val flatExpiry = capSnap.lng("dutyPassExpiresAt", 0L)
        return maxOf(activeEntryExpiry, flatExpiry) > nowMillis
    }

    private suspend fun applyCaptainServiceWalletSettlement(
        serviceKind: ServiceOrderKind,
        orderId: String,
        captainUid: String,
        captainName: String,
        customerUid: String,
        customerName: String,
        totalFareInr: Long,
        isOnlinePayment: Boolean,
        paymentGateway: String,
        paymentId: String,
        razorpayOrderId: String = "",
        verificationMode: String = "CLIENT_CHECKOUT",
        recordSawariQrLog: Boolean = false,
        recordRazorpayGatewayLog: Boolean = false,
        notifyCaptainOnlineCredit: Boolean = false,
        liveOpsSettings: OperationsSettings
    ): ParcelDeliveryCompletionResult {
        val breakdown = calculateServiceOrderSettlement(
            fareInr = totalFareInr,
            isOnlinePayment = isOnlinePayment,
            operationsSettings = liveOpsSettings,
            paymentGateway = paymentGateway
        )
        val maxNegativeLimitInr = liveOpsSettings.effectiveMaxNegativeLimitInr

        val capSnap = runCatching {
            rtdb.getReference("captains").child(captainUid).get().await()
        }.getOrNull()
        val prevWalletBalance = capSnap?.lng("promoWalletBalance", 0L) ?: 0L
        val wasOnline = capSnap?.bool("onlineActive", false) ?: false
        val projectedBalance = prevWalletBalance + breakdown.captainWalletDeltaInr
        var autoOffDutyTriggered = false

        val updates = mutableMapOf<String, Any?>()
        if (breakdown.captainWalletDeltaInr != 0L) {
            updates["captains/$captainUid/promoWalletBalance"] =
                ServerValue.increment(breakdown.captainWalletDeltaInr)
            updates["captains/$captainUid/updatedAt"] = ServerValue.TIMESTAMP
        }

        val txPrefix = serviceKind.feeLogPrefix
        if (isOnlinePayment) {
            if (breakdown.captainOnlineCreditInr > 0L) {
                val gwLabel = if (breakdown.paymentGateway.equals("SAWARI_QR", ignoreCase = true)) "Payment Gateway" else "Razorpay"
                updates["captains/$captainUid/promoTransactions/${txPrefix}_online_credit_$orderId"] = mapOf(
                    "type" to "${txPrefix.uppercase()}_ONLINE_CREDIT",
                    "direction" to "CREDIT",
                    "amount" to breakdown.captainOnlineCreditInr,
                    "description" to "${serviceKind.displayName} Online Credit ($gwLabel ₹${breakdown.totalFareInr} • Sawari Cut ₹${breakdown.sawariDeductionInr}) • #${orderId.takeLast(6)}",
                    "referenceId" to orderId,
                    "status" to "completed",
                    "createdAt" to ServerValue.TIMESTAMP
                )
            }
            if (recordSawariQrLog) {
                val qrKey = "sawari_qr_${txPrefix}_$orderId"
                updates["razorpayPayments/$qrKey"] = mapOf(
                    "paymentId" to paymentId.ifBlank { qrKey },
                    "orderId" to "",
                    "gateway" to "SAWARI_QR",
                    "purpose" to serviceKind.razorpayPurposeTag,
                    "referenceId" to orderId,
                    "serviceType" to serviceKind.name,
                    "payerRole" to "USER",
                    "payerUid" to customerUid,
                    "payerName" to customerName,
                    "captainUid" to captainUid,
                    "captainName" to captainName,
                    "amountInr" to breakdown.totalFareInr,
                    "captainOnlineCreditInr" to breakdown.captainOnlineCreditInr,
                    "sawariCommissionInr" to breakdown.sawariDeductionInr,
                    "verificationMode" to "CAPTAIN_QR_CONFIRMED",
                    "status" to "captured",
                    "createdAt" to ServerValue.TIMESTAMP
                )
            } else if (recordRazorpayGatewayLog && paymentId.isNotBlank()) {
                val payKey = SawariRazorpayHelper.sanitizePaymentKey(paymentId)
                updates["razorpayPayments/$payKey"] = mapOf(
                    "paymentId" to paymentId,
                    "orderId" to razorpayOrderId,
                    "gateway" to "RAZORPAY",
                    "purpose" to serviceKind.razorpayPurposeTag,
                    "referenceId" to orderId,
                    "serviceType" to serviceKind.name,
                    "payerRole" to "USER",
                    "payerUid" to customerUid,
                    "payerName" to customerName,
                    "captainUid" to captainUid,
                    "captainName" to captainName,
                    "amountInr" to breakdown.totalFareInr,
                    "captainOnlineCreditInr" to breakdown.captainOnlineCreditInr,
                    "sawariCommissionInr" to breakdown.sawariDeductionInr,
                    "verificationMode" to verificationMode,
                    "status" to "captured",
                    "createdAt" to ServerValue.TIMESTAMP
                )
            }
            if (notifyCaptainOnlineCredit) {
                updates["pushNotifications/captains/$captainUid/${txPrefix}_online_paid_$orderId"] = mapOf(
                    "type" to "${txPrefix}_online_paid",
                    "title" to "${serviceKind.displayName} Paid Online (+₹${breakdown.captainOnlineCreditInr})",
                    "body" to "${customerName.ifBlank { "Customer" }} paid ₹${breakdown.totalFareInr} via Razorpay. +₹${breakdown.captainOnlineCreditInr} credited to your Captain Wallet!",
                    "channelId" to NOTIFICATION_CHANNEL_GENERAL,
                    "rideId" to orderId,
                    "read" to false,
                    "createdAt" to ServerValue.TIMESTAMP
                )
            }
        } else {
            if (breakdown.captainCashDebitInr > 0L) {
                updates["captains/$captainUid/promoTransactions/${txPrefix}_cash_debit_$orderId"] = mapOf(
                    "type" to "${txPrefix.uppercase()}_CASH_DEBIT",
                    "direction" to "DEBIT",
                    "amount" to breakdown.captainCashDebitInr,
                    "description" to "${serviceKind.displayName} Commission Deducted (Cash ₹${breakdown.totalFareInr} • Rule ${breakdown.ruleSummary} • Net ₹${breakdown.captainNetEarningInr}) • #${orderId.takeLast(6)}",
                    "referenceId" to orderId,
                    "status" to "completed",
                    "createdAt" to ServerValue.TIMESTAMP
                )
            }
            if (wasOnline && shouldAutoOffDutyAfterSettlement(projectedBalance, maxNegativeLimitInr)) {
                autoOffDutyTriggered = true
                updates["captains/$captainUid/onlineActive"] = false
                updates["active_captains/$captainUid"] = null
                updates["pushNotifications/captains/$captainUid/auto_offduty_${txPrefix}_$orderId"] = mapOf(
                    "type" to "auto_off_duty",
                    "title" to "Auto Off-Duty: Wallet Limit Reached",
                    "body" to "Wallet balance (${formatSignedInr(projectedBalance)}) dropped below ${formatSignedInr(maxNegativeLimitInr)} after ${serviceKind.displayName} settlement. Top up to go On-Duty again.",
                    "channelId" to NOTIFICATION_CHANNEL_GENERAL,
                    "rideId" to orderId,
                    "read" to false,
                    "createdAt" to ServerValue.TIMESTAMP
                )
            }
        }

        if (breakdown.sawariDeductionInr > 0L) {
            updates["appStats/platformFeeStats/totalCollectedInr"] =
                ServerValue.increment(breakdown.sawariDeductionInr)
        }
        val counterKey = when (serviceKind) {
            ServiceOrderKind.PARCEL -> "totalParcelsCount"
            ServiceOrderKind.SCHEDULED_RIDE -> "totalScheduledCount"
            ServiceOrderKind.RENTAL_OUTSTATION -> "totalRentalsCount"
        }
        updates["appStats/platformFeeStats/$counterKey"] = ServerValue.increment(1L)
        updates["appStats/platformFeeStats/updatedAt"] = ServerValue.TIMESTAMP

        updates["platformFeeLogs/${txPrefix}_$orderId"] = mapOf(
            "orderId" to orderId,
            "rideId" to orderId,
            "serviceType" to serviceKind.name,
            "captainUid" to captainUid,
            "captainName" to captainName,
            "passengerUid" to customerUid,
            "passengerName" to customerName,
            "platformFeeInr" to breakdown.sawariDeductionInr,
            "sawariCommissionInr" to breakdown.sawariDeductionInr,
            "captainBaseEarningInr" to breakdown.captainNetEarningInr,
            "captainOnlineCreditInr" to breakdown.captainOnlineCreditInr,
            "captainCashDebitInr" to breakdown.captainCashDebitInr,
            "totalFareInr" to breakdown.totalFareInr,
            "paymentMethod" to breakdown.paymentMethodWire,
            "paymentGateway" to breakdown.paymentGateway,
            "settlementRule" to breakdown.ruleSummary,
            "createdAt" to ServerValue.TIMESTAMP
        )

        if (updates.isNotEmpty()) {
            rootRef.updateChildren(updates).await()
        }

        val methodLabel = when {
            isOnlinePayment && breakdown.paymentGateway.equals("SAWARI_QR", ignoreCase = true) -> "Online (Payment Gateway)"
            isOnlinePayment && breakdown.paymentGateway.equals("RAZORPAY", ignoreCase = true) -> "Online (Razorpay)"
            isOnlinePayment -> "Online Paid"
            else -> "Cash"
        }

        return ParcelDeliveryCompletionResult(
            orderId = orderId,
            cashCollectedInr = if (isOnlinePayment) 0L else breakdown.totalFareInr,
            baseFareDeductedInr = breakdown.captainCashDebitInr,
            captainNetEarningInr = breakdown.captainNetEarningInr,
            autoOffDutyTriggered = autoOffDutyTriggered,
            projectedCaptainWalletBalanceInr = projectedBalance,
            maxNegativeLimitInr = maxNegativeLimitInr,
            serviceTitle = serviceKind.displayName,
            totalFareInr = breakdown.totalFareInr,
            isOnlineSettled = isOnlinePayment,
            onlinePaidInr = if (isOnlinePayment) breakdown.totalFareInr else 0L,
            walletCreditedInr = breakdown.captainOnlineCreditInr,
            sawariCommissionInr = breakdown.sawariDeductionInr,
            paymentMethodLabel = methodLabel
        )
    }

    // ---- SHARED ATOMIC CLAIM & STATUS HELPERS ----

    private suspend fun claimRazorpayPaymentAtomically(
        paymentKey: String,
        payload: Map<String, Any>
    ) {
        val ref = rtdb.getReference("razorpayPayments").child(paymentKey)
        suspendCancellableCoroutine<Unit> { cont ->
            ref.runTransaction(object : Transaction.Handler {
                override fun doTransaction(currentData: MutableData): Transaction.Result {
                    if (currentData.value != null) {
                        return Transaction.abort()
                    }
                    currentData.value = payload
                    return Transaction.success(currentData)
                }

                override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                    if (!cont.isActive) return
                    when {
                        error != null -> cont.resumeWithException(error.toException())
                        !committed -> cont.resumeWithException(
                            IllegalStateException("This Razorpay payment has already been processed.")
                        )
                        else -> cont.resume(Unit)
                    }
                }
            })
        }
    }

    private suspend fun cancelServiceOrderSafely(
        node: String,
        id: String
    ): Result<Unit> {
        return try {
            require(id.isNotBlank()) { "Booking ID missing." }
            val ref = rtdb.getReference(node).child(id)
            suspendCancellableCoroutine<Unit> { cont ->
                ref.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        if (currentData.value == null) return Transaction.success(currentData)
                        val status = currentData.child("status").getValue(String::class.java).orEmpty()
                        val onlinePaid = ((currentData.child("onlinePaidAmount").value as? Number)?.toLong() ?: 0L)
                            .coerceAtLeast(0L)
                        val settledAt = ((currentData.child("walletSettledAt").value as? Number)?.toLong() ?: 0L)
                            .coerceAtLeast(0L)
                        if (!SawariAntiFraudGuard.canCancelServiceOrder(status, onlinePaid, settledAt)) {
                            return Transaction.abort()
                        }
                        val assignedCap = currentData.child("captainUid").getValue(String::class.java)
                            .orEmpty()
                            .ifBlank { currentData.child("assignedCaptainUid").getValue(String::class.java).orEmpty() }
                        val isUnaccepted = assignedCap.isBlank() && (
                            status == ServiceBookingStatus.OPEN.wireValue ||
                                status == ServiceBookingStatus.SCHEDULED.wireValue
                            )
                        if (isUnaccepted && onlinePaid == 0L && settledAt == 0L) {
                            currentData.value = null
                            return Transaction.success(currentData)
                        }
                        currentData.child("status").value = ServiceBookingStatus.CANCELLED.wireValue
                        currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                        if (!cont.isActive) return
                        when {
                            error != null -> cont.resumeWithException(error.toException())
                            !committed -> cont.resumeWithException(
                                IllegalStateException("This order cannot be cancelled after pickup, payment, or completion.")
                            )
                            else -> cont.resume(Unit)
                        }
                    }
                })
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun updateBookingStatus(
        node: String,
        id: String,
        newStatus: String
    ): Result<Unit> {
        return try {
            require(id.isNotBlank()) { "Booking ID missing." }
            rootRef.updateChildren(
                mapOf(
                    "$node/$id/status" to newStatus,
                    "$node/$id/updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun fetchSingleValue(ref: DatabaseReference): DataSnapshot? =
        suspendCancellableCoroutine { cont ->
            ref.addListenerForSingleValueEvent(object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    if (cont.isActive) cont.resume(snapshot)
                }

                override fun onCancelled(error: DatabaseError) {
                    if (cont.isActive) cont.resumeWithException(error.toException())
                }
            })
        }

    private suspend fun claimServiceOrderAtomically(
        node: String,
        id: String,
        expectedStatus: String,
        captain: SawariCaptain,
        captainUidField: String,
        captainNameField: String,
        captainPhoneField: String,
        captainVehicleField: String,
        vehicleMatches: (MutableData) -> Boolean = { true },
        onApplyClaim: (MutableData) -> Unit = {}
    ): Result<Unit> = claimServiceOrderSnapshotAtomically(
        node = node,
        id = id,
        expectedStatus = expectedStatus,
        captain = captain,
        captainUidField = captainUidField,
        captainNameField = captainNameField,
        captainPhoneField = captainPhoneField,
        captainVehicleField = captainVehicleField,
        vehicleMatches = vehicleMatches,
        onApplyClaim = onApplyClaim
    ).map { }

    private suspend fun claimServiceOrderSnapshotAtomically(
        node: String,
        id: String,
        expectedStatus: String,
        captain: SawariCaptain,
        captainUidField: String,
        captainNameField: String,
        captainPhoneField: String,
        captainVehicleField: String,
        vehicleMatches: (MutableData) -> Boolean = { true },
        onApplyClaim: (MutableData) -> Unit = {}
    ): Result<DataSnapshot> {
        return try {
            require(captain.kycStatus == KycStatus.APPROVED.wireValue) { "Approved KYC required to accept orders." }
            require(!captain.isEffectivelySuspended) { "Account suspended." }
            val liveMaxNegLimit = fetchLiveOperationsSettings().effectiveMaxNegativeLimitInr
            require(!captain.isBelowNegativeWalletLimit(liveMaxNegLimit)) {
                "Wallet balance (${captain.formattedPromoWalletBalance}) is below the allowed limit (${formatSignedInr(liveMaxNegLimit)}). Please top up first."
            }

            // Anti-Fraud: Block Captain from accepting their own service order (same phone OR same physical device)
            val preSnap = fetchSingleValue(rtdb.getReference(node).child(id))
            val customerUid = preSnap?.child("passengerUid")?.getValue(String::class.java).orEmpty()
                .ifBlank { preSnap?.child("senderUid")?.getValue(String::class.java).orEmpty() }
            val customerPhone = preSnap?.child("passengerPhone")?.getValue(String::class.java).orEmpty()
                .ifBlank { preSnap?.child("senderPhone")?.getValue(String::class.java).orEmpty() }
            val customerDeviceId = if (customerUid.isNotBlank()) {
                runCatching {
                    fetchSingleValue(rtdb.getReference("users").child(customerUid).child("trustedDeviceId"))
                        ?.value?.toString().orEmpty().trim()
                }.getOrDefault("")
            } else {
                ""
            }
            require(
                !SawariAntiFraudGuard.isSelfBookingAttempt(
                    passengerUid = customerUid,
                    passengerPhone = customerPhone,
                    passengerDeviceId = customerDeviceId,
                    captainUid = captain.userId,
                    captainPhone = captain.phone,
                    captainDeviceId = captain.trustedDeviceId
                )
            ) {
                "Self-booking from your own account or device is not allowed."
            }

            val targetRef = rtdb.getReference(node).child(id)
            var vehicleMismatch = false
            var selfBookingBlocked = false
            val committedSnap = suspendCancellableCoroutine<DataSnapshot> { cont ->
                targetRef.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val currentStatus = currentData.child("status").getValue(String::class.java)
                        val existingCap = currentData.child(captainUidField).getValue(String::class.java).orEmpty()
                        if (currentStatus != expectedStatus || existingCap.isNotBlank()) {
                            return Transaction.abort()
                        }
                        val txCustomerUid = currentData.child("passengerUid").getValue(String::class.java).orEmpty()
                            .ifBlank { currentData.child("senderUid").getValue(String::class.java).orEmpty() }
                        val txCustomerPhone = currentData.child("passengerPhone").getValue(String::class.java).orEmpty()
                            .ifBlank { currentData.child("senderPhone").getValue(String::class.java).orEmpty() }
                        if (SawariAntiFraudGuard.isSelfBookingAttempt(
                                passengerUid = txCustomerUid,
                                passengerPhone = txCustomerPhone,
                                passengerDeviceId = customerDeviceId,
                                captainUid = captain.userId,
                                captainPhone = captain.phone,
                                captainDeviceId = captain.trustedDeviceId
                            )
                        ) {
                            selfBookingBlocked = true
                            return Transaction.abort()
                        }
                        if (!vehicleMatches(currentData)) {
                            vehicleMismatch = true
                            return Transaction.abort()
                        }
                        currentData.child("status").value = ServiceBookingStatus.ACCEPTED.wireValue
                        currentData.child(captainUidField).value = captain.userId
                        currentData.child(captainNameField).value = captain.name.take(80)
                        currentData.child(captainPhoneField).value = captain.phone.ifBlank { captain.userId }.take(15)
                        currentData.child(captainVehicleField).value =
                            listOf(captain.vehicleType, captain.vehicleNumber).filter { it.isNotBlank() }.joinToString(" • ").take(40)
                        onApplyClaim(currentData)
                        currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                        if (!cont.isActive) return
                        when {
                            error != null -> cont.resumeWithException(error.toException())
                            !committed || snapshot == null -> cont.resumeWithException(
                                IllegalStateException(
                                    when {
                                        selfBookingBlocked -> "Self-booking from your own account or device is not allowed."
                                        vehicleMismatch -> "This order is booked for a different vehicle category."
                                        else -> "Already accepted by another Captain or cancelled."
                                    }
                                )
                            )
                            else -> cont.resume(snapshot)
                        }
                    }
                })
            }
            Result.success(committedSnap)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
