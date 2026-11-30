package Sawari.com.data

import Sawari.com.model.BookingCategory
import Sawari.com.model.DEFAULT_CAPTAIN_DAILY_GOAL_INR
import Sawari.com.model.DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
import Sawari.com.model.DEFAULT_PARCEL_BASE_FARE_INR
import Sawari.com.model.DEFAULT_PARCEL_MAX_WEIGHT_KG
import Sawari.com.model.DEFAULT_PARCEL_PER_KM_INR
import Sawari.com.model.DemandHotspotConfig
import Sawari.com.model.KycStatus
import Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL
import Sawari.com.model.NOTIFICATION_CHANNEL_OTP
import Sawari.com.model.OutstationRouteConfig
import Sawari.com.model.PARCEL_OTP_NOTIFICATION_TITLE
import Sawari.com.model.ParcelDeliveryCompletionResult
import Sawari.com.model.ParcelDeliveryOrder
import Sawari.com.model.ParcelSettingsConfig
import Sawari.com.model.ParcelVehicleTierConfig
import Sawari.com.model.ParcelVehicleType
import Sawari.com.model.RentalOutstationBooking
import Sawari.com.model.RentalPackageConfig
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariUser
import Sawari.com.model.ScheduledRideBooking
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.TRIP_MODE_RENTAL
import Sawari.com.model.VehicleType
import Sawari.com.model.calculateParcelCashSettlement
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
import Sawari.com.model.resolveParcelSettingsFromMaps
import Sawari.com.model.shouldAutoOffDutyAfterSettlement
import Sawari.com.model.validateFourDigitPickupOtp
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
        when (val v = child(key).value) {
            is Boolean -> v
            is Long -> v != 0L
            is Int -> v != 0
            is String -> when (v.trim().lowercase()) {
                "true", "1", "yes", "on", "enabled" -> true
                "false", "0", "no", "off", "disabled" -> false
                else -> default
            }
            else -> default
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
     * Observes `appConfig/featureSettings` (and merges root `featureSettings` if Admin updates there) in real time.
     * Dynamically parses Admin-configured parcel base fares, per-km rates, max weights, cm/in dimension thresholds,
     * and vehicle enabled flags for Bike, E-Ricksha, and Mini-Truck with instant updates.
     */
    fun observeFeatureConfig(): Flow<SawariFeatureConfig> {
        val appConfigFeatureFlow = observeNode(rtdb.getReference("appConfig").child("featureSettings")) { it }
        val rootFeatureFlow = observeNode(rtdb.getReference("featureSettings")) { it }

        return combine(appConfigFeatureFlow, rootFeatureFlow) { appConfigSnap, rootSnap ->
            if (!appConfigSnap.exists() && !rootSnap.exists()) {
                return@combine SawariFeatureConfig()
            }

            val appUpdatedAt = appConfigSnap.lng("updatedAt", appConfigSnap.lng("updated_at", 0L))
            val rootUpdatedAt = rootSnap.lng("updatedAt", rootSnap.lng("updated_at", 0L))
            val orderedSnaps = when {
                rootSnap.exists() && !appConfigSnap.exists() -> listOf(rootSnap)
                rootSnap.exists() && rootUpdatedAt > appUpdatedAt -> listOf(rootSnap, appConfigSnap)
                appConfigSnap.exists() && rootSnap.exists() -> listOf(appConfigSnap, rootSnap)
                else -> listOf(appConfigSnap)
            }
            val primarySnap = orderedSnaps.first()

            fun firstBool(key: String, default: Boolean): Boolean {
                for (s in orderedSnaps) {
                    if (s.hasChild(key)) return s.bool(key, default)
                }
                return default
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

            SawariFeatureConfig(
                liveTripShareEnabled = firstBool("liveTripShareEnabled", true),
                scheduledRidesEnabled = firstBool("scheduledRidesEnabled", true),
                parcelDeliveryEnabled = firstBool("parcelDeliveryEnabled", true),
                rentalsOutstationEnabled = firstBool("rentalsOutstationEnabled", true),
                captainDemandAlertsEnabled = firstBool("captainDemandAlertsEnabled", true),
                rideReceiptsEnabled = firstBool("rideReceiptsEnabled", true),
                parcelBaseFareInr = parcelSettings.bike.baseFareInr,
                parcelPerKmInr = parcelSettings.bike.perKmInr,
                parcelMaxWeightKg = primarySnap.lng("parcelMaxWeightKg", parcelSettings.bike.maxWeightKg.toLong()).toInt().coerceIn(1, 5000),
                parcelSettings = parcelSettings,
                defaultCaptainDailyGoalInr = (firstLongOrNull("defaultCaptainDailyGoalInr") ?: DEFAULT_CAPTAIN_DAILY_GOAL_INR).coerceIn(200L, 10_000L),
                rentalPackages = parsedRentals.ifEmpty { defaultRentalPackages() },
                outstationRoutes = parsedOutstation.ifEmpty { defaultOutstationRoutes() },
                demandHotspots = parsedHotspots.ifEmpty { defaultBijnorDemandHotspots() }
            )
        }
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
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    fun observeUserScheduledRides(userUid: String): Flow<List<ScheduledRideBooking>> =
        observeNode(rtdb.getReference("scheduled_rides")) { snap ->
            snap.children.mapNotNull { it.toScheduledRide() }
                .filter { it.passengerUid == userUid }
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

    suspend fun cancelScheduledRide(bookingId: String): Result<Unit> = updateBookingStatus(
        node = "scheduled_rides",
        id = bookingId,
        newStatus = ServiceBookingStatus.CANCELLED.wireValue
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
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    fun observeUserParcels(userUid: String): Flow<List<ParcelDeliveryOrder>> =
        observeNode(rtdb.getReference("parcel_deliveries")) { snap ->
            snap.children.mapNotNull { it.toParcelOrder() }
                .filter { it.senderUid == userUid }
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

    suspend fun cancelParcelOrder(orderId: String): Result<Unit> = updateBookingStatus(
        node = "parcel_deliveries",
        id = orderId,
        newStatus = ServiceBookingStatus.CANCELLED.wireValue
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
        enteredOtp: String
    ): Result<Unit> {
        return try {
            require(orderId.isNotBlank()) { "Parcel order ID missing." }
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
                "parcel_deliveries/$orderId/pickedUpAt" to ServerValue.TIMESTAMP,
                "parcel_deliveries/$orderId/updatedAt" to ServerValue.TIMESTAMP
            )
            if (senderUid.isNotBlank()) {
                updates["pushNotifications/users/$senderUid/parcel_picked_$orderId"] = mapOf(
                    "type" to "parcel_picked_up",
                    "title" to "Parcel Picked Up • In Progress",
                    "body" to "Captain has verified your OTP and picked up the parcel.",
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
        parcelSettings: ParcelSettingsConfig = ParcelSettingsConfig()
    ): Result<ParcelDeliveryCompletionResult> {
        return try {
            require(orderId.isNotBlank()) { "Parcel order ID missing." }
            require(captainUid.isNotBlank()) { "Captain ID missing." }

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
                        val storedBaseFare = ((currentData.child("baseFareInr").value as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
                        val vehicleRaw = currentData.child("vehicleType").getValue(String::class.java).orEmpty()
                        val resolvedBaseFare = if (storedBaseFare > 0L) {
                            storedBaseFare
                        } else {
                            parcelSettings.configFor(ParcelVehicleType.fromRaw(vehicleRaw)).baseFareInr
                        }
                        val settlement = calculateParcelCashSettlement(
                            totalFareInr = totalFare,
                            baseFareInr = resolvedBaseFare
                        )

                        currentData.child("status").value = ServiceBookingStatus.DELIVERED.wireValue
                        currentData.child("cashCollected").value = true
                        currentData.child("baseFareInr").value = settlement.platformBaseFareDebitInr
                        currentData.child("captainEarningInr").value = settlement.captainPerKmEarningInr
                        currentData.child("baseFareDeductedInr").value = settlement.platformBaseFareDebitInr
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
            val settlement = calculateParcelCashSettlement(
                totalFareInr = committedOrder.fareInr,
                baseFareInr = committedOrder.effectiveBaseFareInr(parcelSettings)
            )

            val liveOpsSnap = runCatching {
                rtdb.getReference("appConfig").child("operationsSettings").get().await()
            }.getOrNull()
            val rawMaxNeg = liveOpsSnap?.lng("captainWalletMaxNegativeLimitInr", DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR)
                ?: DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
            val maxNegativeLimitInr = if (rawMaxNeg > 0L) -rawMaxNeg else rawMaxNeg

            val capSnap = runCatching {
                rtdb.getReference("captains").child(captainUid).get().await()
            }.getOrNull()
            val prevWalletBalance = capSnap?.lng("promoWalletBalance", 0L) ?: 0L
            val wasOnline = capSnap?.bool("onlineActive", false) ?: false
            val projectedBalance = prevWalletBalance + settlement.captainNetWalletDeltaInr
            var autoOffDutyTriggered = false

            if (settlement.platformBaseFareDebitInr > 0L) {
                val updates = mutableMapOf<String, Any?>()
                updates["captains/$captainUid/promoWalletBalance"] =
                    ServerValue.increment(settlement.captainNetWalletDeltaInr)
                updates["captains/$captainUid/updatedAt"] = ServerValue.TIMESTAMP

                val txKey = "parcel_base_fare_$orderId"
                updates["captains/$captainUid/promoTransactions/$txKey"] = mapOf(
                    "type" to "PARCEL_BASE_FARE_DEDUCTION",
                    "direction" to "DEBIT",
                    "amount" to settlement.platformBaseFareDebitInr,
                    "description" to "Parcel Base Fare Deducted (Cash ₹${settlement.totalCashCollectedInr} collected • Your km earning ₹${settlement.captainPerKmEarningInr}) • Parcel #${orderId.takeLast(6)}",
                    "referenceId" to orderId,
                    "status" to "completed",
                    "createdAt" to ServerValue.TIMESTAMP
                )

                updates["appStats/platformFeeStats/totalCollectedInr"] =
                    ServerValue.increment(settlement.platformBaseFareDebitInr)
                updates["appStats/platformFeeStats/totalParcelsCount"] = ServerValue.increment(1L)
                updates["appStats/platformFeeStats/updatedAt"] = ServerValue.TIMESTAMP

                updates["platformFeeLogs/parcel_$orderId"] = mapOf(
                    "orderId" to orderId,
                    "rideId" to orderId,
                    "serviceType" to "PARCEL",
                    "captainUid" to captainUid,
                    "captainName" to committedOrder.captainName,
                    "passengerUid" to committedOrder.senderUid,
                    "passengerName" to committedOrder.senderName,
                    "platformFeeInr" to settlement.platformBaseFareDebitInr,
                    "captainBaseEarningInr" to settlement.captainPerKmEarningInr,
                    "totalFareInr" to settlement.totalCashCollectedInr,
                    "paymentMethod" to "CASH",
                    "createdAt" to ServerValue.TIMESTAMP
                )

                if (wasOnline && shouldAutoOffDutyAfterSettlement(projectedBalance, maxNegativeLimitInr)) {
                    autoOffDutyTriggered = true
                    updates["captains/$captainUid/onlineActive"] = false
                    updates["active_captains/$captainUid"] = null
                    updates["pushNotifications/captains/$captainUid/auto_offduty_parcel_$orderId"] = mapOf(
                        "type" to "auto_off_duty",
                        "title" to "Auto Off-Duty: Wallet Limit Reached",
                        "body" to "Wallet balance (${formatSignedInr(projectedBalance)}) dropped below ${formatSignedInr(maxNegativeLimitInr)} after parcel base fare deduction. Top up to ₹0 or positive to go On-Duty again.",
                        "channelId" to NOTIFICATION_CHANNEL_GENERAL,
                        "rideId" to orderId,
                        "read" to false,
                        "createdAt" to ServerValue.TIMESTAMP
                    )
                }

                rootRef.updateChildren(updates).await()
            }

            Result.success(
                ParcelDeliveryCompletionResult(
                    orderId = orderId,
                    cashCollectedInr = settlement.totalCashCollectedInr,
                    baseFareDeductedInr = settlement.platformBaseFareDebitInr,
                    captainNetEarningInr = settlement.captainPerKmEarningInr,
                    autoOffDutyTriggered = autoOffDutyTriggered,
                    projectedCaptainWalletBalanceInr = projectedBalance,
                    maxNegativeLimitInr = maxNegativeLimitInr
                )
            )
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
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    fun observeUserRentalOutstation(userUid: String): Flow<List<RentalOutstationBooking>> =
        observeNode(rtdb.getReference("rental_outstation_bookings")) { snap ->
            snap.children.mapNotNull { it.toRentalOutstationBooking() }
                .filter { it.passengerUid == userUid }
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

    suspend fun cancelRentalOutstationBooking(bookingId: String): Result<Unit> = updateBookingStatus(
        node = "rental_outstation_bookings",
        id = bookingId,
        newStatus = ServiceBookingStatus.CANCELLED.wireValue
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

    // ---- SHARED ATOMIC CLAIM & STATUS HELPERS ----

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
            require(!captain.hasNegativeWalletBalance) { "Clear negative Captain Wallet balance first." }

            val targetRef = rtdb.getReference(node).child(id)
            var vehicleMismatch = false
            val committedSnap = suspendCancellableCoroutine<DataSnapshot> { cont ->
                targetRef.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        val currentStatus = currentData.child("status").getValue(String::class.java)
                        val existingCap = currentData.child(captainUidField).getValue(String::class.java).orEmpty()
                        if (currentStatus != expectedStatus || existingCap.isNotBlank()) {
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
                                    if (vehicleMismatch) {
                                        "This order is booked for a different vehicle category."
                                    } else {
                                        "Already accepted by another Captain or cancelled."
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
