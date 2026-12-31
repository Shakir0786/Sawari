package Sawari.com.model

import androidx.annotation.Keep
import com.google.firebase.database.IgnoreExtraProperties

enum class VehicleType(
    val displayName: String,
    val tagline: String,
    val baseFareInr: Int,
    val perKmInr: Int,
    val avgSpeedKmh: Double,
    val seats: String
) {
    BIKE("Bike", "Fast solo commute", 20, 7, 32.0, "1 Seat"),
    E_RICKSHAW("E-Rickshaw", "Eco neighborhood ride", 25, 9, 20.0, "4 Seats"),
    AUTO("Auto", "Quick 3-wheeler", 35, 12, 26.0, "3 Seats"),
    MINI_CAB("Car / Taxi", "AC comfort ride", 80, 12, 36.0, "4 Seats"),
    MINI_TRUCK("Mini-Truck", "Heavy parcel & cargo", 200, 18, 28.0, "Cargo");

    companion object {
        fun fromRaw(raw: String?): VehicleType = when (raw?.trim()?.uppercase()) {
            "BIKE", "TWO_WHEELER" -> BIKE
            "E_RICKSHAW", "ERICKSHAW", "E-RICKSHA", "E-RICKSHAW", "ERICKSHA" -> E_RICKSHAW
            "AUTO", "AUTO_RICKSHAW" -> AUTO
            "MINI_CAB", "CAR", "CAR_TAXI", "TAXI", "CAB" -> MINI_CAB
            "MINI_TRUCK", "MINITRUCK", "MINI-TRUCK", "TRUCK" -> MINI_TRUCK
            else -> entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: BIKE
        }
    }
}

const val VEHICLE_SUBTYPE_STANDARD = "standard"
const val VEHICLE_SUBTYPE_LOW_SPEED_EV = "low_speed_ev"

enum class BookingCategory(
    val displayName: String,
    val tagline: String,
    val captainVehicleType: VehicleType,
    val isSharing: Boolean,
    val maxSeats: Int,
    val seatsLabel: String,
    val firebaseKey: String
) {
    BIKE_TAXI(
        displayName = "Bike Taxi",
        tagline = "Fast solo ride",
        captainVehicleType = VehicleType.BIKE,
        isSharing = false,
        maxSeats = 1,
        seatsLabel = "1 Seat",
        firebaseKey = "bikeTaxi"
    ),
    E_RICKSHAW_SHARING(
        displayName = "E-Rickshaw (Sharing)",
        tagline = "Per-seat eco ride",
        captainVehicleType = VehicleType.E_RICKSHAW,
        isSharing = true,
        maxSeats = 4,
        seatsLabel = "Per Seat",
        firebaseKey = "eRickshawSharing"
    ),
    E_RICKSHAW_FULL(
        displayName = "E-Rickshaw (Full)",
        tagline = "Full reserved e-rickshaw",
        captainVehicleType = VehicleType.E_RICKSHAW,
        isSharing = false,
        maxSeats = 4,
        seatsLabel = "Full • 4 Seats",
        firebaseKey = "eRickshawFull"
    ),
    AUTO_SHARING(
        displayName = "Auto (Sharing)",
        tagline = "Per-seat auto ride",
        captainVehicleType = VehicleType.AUTO,
        isSharing = true,
        maxSeats = 3,
        seatsLabel = "Per Seat",
        firebaseKey = "autoSharing"
    ),
    AUTO_FULL(
        displayName = "Auto (Full)",
        tagline = "Full reserved auto",
        captainVehicleType = VehicleType.AUTO,
        isSharing = false,
        maxSeats = 3,
        seatsLabel = "Full • 3 Seats",
        firebaseKey = "autoFull"
    ),
    CAR_TAXI(
        displayName = "Car / Taxi",
        tagline = "AC 4-seater reserve",
        captainVehicleType = VehicleType.MINI_CAB,
        isSharing = false,
        maxSeats = 4,
        seatsLabel = "Full • 4 Seats",
        firebaseKey = "carTaxi"
    );

    companion object {
        fun fromRaw(raw: String?, fallbackVehicleType: String? = null): BookingCategory {
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) || it.firebaseKey.equals(raw, ignoreCase = true) }
                ?.let { return it }
            return when (VehicleType.fromRaw(fallbackVehicleType)) {
                VehicleType.BIKE -> BIKE_TAXI
                VehicleType.E_RICKSHAW -> E_RICKSHAW_FULL
                VehicleType.AUTO -> AUTO_FULL
                VehicleType.MINI_CAB -> CAR_TAXI
                VehicleType.MINI_TRUCK -> AUTO_FULL
            }
        }
    }
}

enum class KycStatus(val wireValue: String) {
    NOT_SUBMITTED("not_submitted"),
    PENDING("pending"),
    APPROVED("approved"),
    REJECTED("rejected");

    companion object {
        fun fromRaw(raw: String?): KycStatus =
            entries.firstOrNull { it.wireValue == raw } ?: NOT_SUBMITTED
    }
}

enum class RideStatus(val wireValue: String) {
    SEARCHING("searching"),
    ACCEPTED("accepted"),
    ONGOING("ongoing"),
    REACHED_DROP("reached_drop"),
    AWAITING_PAYMENT("awaiting_payment"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        fun fromRaw(raw: String?): RideStatus =
            entries.firstOrNull { it.wireValue == raw } ?: SEARCHING
    }
}

enum class DutyPassOption(val label: String, val days: Int) {
    ONE_DAY("1 Day", 1),
    SEVEN_DAYS("7 Days", 7),
    FIFTEEN_DAYS("15 Days", 15),
    ONE_MONTH("1 Month", 30)
}

@Keep
@IgnoreExtraProperties
data class SuspensionHistoryEntry(
    val id: String = "",
    val reason: String = "",
    val suspendedAt: Long = 0L,
    val unsuspendedAt: Long = 0L,
    val suspendedBy: String = "Owener",
    val actionByName: String = "",
    val actionById: String = ""
)

@Keep
@IgnoreExtraProperties
data class UserWalletTransaction(
    val id: String = "",
    val type: String = "ADMIN_CREDIT", // WELCOME_LOCKED, WELCOME_UNLOCKED, WELCOME_EXPIRED, REFERRAL_BONUS, RIDE_BOOKING_PAYMENT, RIDE_CANCELLED_REFUND, ADMIN_CREDIT, ADMIN_DEBIT
    val title: String = "",
    val direction: String = "CREDIT", // CREDIT, DEBIT, INFO
    val amount: Long = 0L,
    val exactAmount: Double = amount.toDouble(),
    val description: String = "",
    val referenceId: String = "",
    val createdAt: Long = 0L
)

enum class UserMainTab {
    HOME,
    ALL_SERVICES,
    WALLET,
    RIDE_HISTORY,
    RIDE_BOOKING
}

enum class CaptainMainTab {
    HOME,
    SEARCH_RIDE,
    WALLET,
    RIDE_HISTORY
}

@Keep
@IgnoreExtraProperties
data class UserNotificationItem(
    val id: String = "",
    val type: String = "general",
    val title: String = "",
    val body: String = "",
    val rideId: String = "",
    val createdAt: Long = 0L,
    val isRead: Boolean = false,
    val isDismissed: Boolean = false
)

@Keep
@IgnoreExtraProperties
data class SawariUser(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val totalRides: Long = 0L,
    val walletBalance: Long = 0L,
    val walletBalanceExact: Double = walletBalance.toDouble(),
    val bonusWalletBalance: Long = 0L,
    val bonusWalletBalanceExact: Double = bonusWalletBalance.toDouble(),
    val lockedBonusBalance: Long = 0L,
    val lockedBonusExpiresAt: Long = 0L,
    val hasCompletedFirstRide: Boolean = false,
    val referredByUid: String = "",
    val referralBonusRewarded: Boolean = false,
    val status: String = "active",
    val isSuspended: Boolean = false,
    val suspendReason: String = "",
    val suspendedAt: Long = 0L,
    val suspendCount: Int = 0,
    val suspensionHistory: List<SuspensionHistoryEntry> = emptyList(),
    val fcmToken: String = "",
    val trustedDeviceId: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val formattedWalletBalance: String
        get() = formatWalletInr(walletBalanceExact)

    val effectiveBonusWalletBalanceExact: Double
        get() = if (kotlin.math.floor(bonusWalletBalanceExact + 1e-6).toLong() == bonusWalletBalance) {
            bonusWalletBalanceExact.coerceAtLeast(0.0)
        } else {
            bonusWalletBalance.coerceAtLeast(0L).toDouble()
        }

    val formattedBonusWalletBalance: String
        get() = formatWalletInr(effectiveBonusWalletBalanceExact)

    /**
     * Combined usable balance for Ride Bookings: Main Wallet + Non-Withdrawable Bonus Wallet.
     * Bonus Wallet is deducted first on OTP start.
     */
    val totalRideUsableWalletBalance: Long
        get() = walletBalance.coerceAtLeast(0L) + bonusWalletBalance.coerceAtLeast(0L)

    val isEffectivelySuspended: Boolean
        get() = isSuspended || status.equals("blocked", ignoreCase = true) || status.equals("suspended", ignoreCase = true)

    fun hasActiveLockedBonus(nowMillis: Long = System.currentTimeMillis()): Boolean =
        !hasCompletedFirstRide && lockedBonusBalance > 0L && lockedBonusExpiresAt > nowMillis

    fun isLockedBonusExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        !hasCompletedFirstRide && lockedBonusBalance > 0L && lockedBonusExpiresAt > 0L && nowMillis >= lockedBonusExpiresAt

    fun lockedBonusRemainingMs(nowMillis: Long = System.currentTimeMillis()): Long =
        if (hasActiveLockedBonus(nowMillis)) (lockedBonusExpiresAt - nowMillis).coerceAtLeast(0L) else 0L
}

enum class DutyPassEntryStatus(val wireValue: String) {
    ACTIVE("active"),
    QUEUED("queued"),
    EXPIRED("expired")
}

@Keep
@IgnoreExtraProperties
data class CaptainDutyPassEntry(
    val id: String = "",
    val planId: String = "",
    val planName: String = "",
    val durationHours: Long = 24L,
    val durationMs: Long = durationHours * 3_600_000L,
    val priceInr: Long = 0L,
    val status: String = DutyPassEntryStatus.QUEUED.wireValue,
    val purchasedAt: Long = 0L,
    val activatedAt: Long = 0L,
    val expiresAt: Long = 0L,
    val source: String = "WALLET"
) {
    val effectiveDurationMs: Long
        get() = if (durationMs > 0L) durationMs else durationHours.coerceAtLeast(1L) * 3_600_000L

    fun formattedDuration(): String = when {
        durationHours >= 24L && durationHours % 24L == 0L -> {
            val days = durationHours / 24L
            if (days == 1L) "1 Day (24h)" else "$days Days"
        }
        durationHours > 0L -> "$durationHours Hours"
        else -> {
            val hrs = (effectiveDurationMs / 3_600_000L).coerceAtLeast(1L)
            if (hrs == 24L) "1 Day (24h)" else "$hrs Hours"
        }
    }

    fun isActiveAt(nowMillis: Long = System.currentTimeMillis()): Boolean = expiresAt > nowMillis

    fun remainingMs(nowMillis: Long = System.currentTimeMillis()): Long =
        (expiresAt - nowMillis).coerceAtLeast(0L)
}

data class DutyPassPurchaseResult(
    val entry: CaptainDutyPassEntry,
    val wasQueued: Boolean,
    val queuePosition: Int = 0
)

data class DutyPassQueueResolution(
    val activePass: CaptainDutyPassEntry?,
    val remainingQueue: List<CaptainDutyPassEntry>,
    val newlyActivatedPass: CaptainDutyPassEntry?,
    val effectiveExpiresAt: Long,
    val changed: Boolean
)

data class DutyPassPurchasePlan(
    val resultingActivePass: CaptainDutyPassEntry?,
    val resultingQueue: List<CaptainDutyPassEntry>,
    val newEntry: CaptainDutyPassEntry,
    val wasQueued: Boolean,
    val queuePosition: Int,
    val effectiveExpiresAt: Long,
    val autoActivatedBeforePurchase: CaptainDutyPassEntry? = null
)

fun sortQueuedDutyPassesFifo(queuedPasses: List<CaptainDutyPassEntry>): List<CaptainDutyPassEntry> =
    queuedPasses.sortedWith(
        compareBy<CaptainDutyPassEntry> { if (it.purchasedAt > 0L) it.purchasedAt else Long.MAX_VALUE }
            .thenBy { it.id }
    )

/**
 * Pure, deterministic state machine for Captain Duty Pass active/standby queue transitions.
 * - Preserves an active unexpired pass without touching the standby queue.
 * - Does not consume queued passes while Admin pause is active.
 * - Automatically promotes the earliest FIFO queued pass when the current pass has expired.
 */
fun resolveDutyPassQueueState(
    currentActive: CaptainDutyPassEntry?,
    legacyExpiresAt: Long,
    queuedPasses: List<CaptainDutyPassEntry>,
    isPaused: Boolean,
    nowMillis: Long = System.currentTimeMillis()
): DutyPassQueueResolution {
    val sortedQueue = sortQueuedDutyPassesFifo(queuedPasses)
    val effectiveCurrent: CaptainDutyPassEntry? = when {
        currentActive != null -> {
            val syncedExpiry = maxOf(currentActive.expiresAt, legacyExpiresAt)
            currentActive.copy(expiresAt = syncedExpiry)
        }
        legacyExpiresAt > nowMillis -> {
            CaptainDutyPassEntry(
                id = "legacy_active",
                planName = "Active Duty Pass",
                durationHours = ((legacyExpiresAt - nowMillis) / 3_600_000L).coerceAtLeast(1L),
                durationMs = (legacyExpiresAt - nowMillis).coerceAtLeast(3_600_000L),
                status = DutyPassEntryStatus.ACTIVE.wireValue,
                expiresAt = legacyExpiresAt,
                source = "LEGACY"
            )
        }
        else -> null
    }

    if (isPaused) {
        return DutyPassQueueResolution(
            activePass = effectiveCurrent,
            remainingQueue = sortedQueue,
            newlyActivatedPass = null,
            effectiveExpiresAt = effectiveCurrent?.expiresAt ?: legacyExpiresAt,
            changed = false
        )
    }

    if (effectiveCurrent != null && effectiveCurrent.expiresAt > nowMillis) {
        return DutyPassQueueResolution(
            activePass = effectiveCurrent.copy(status = DutyPassEntryStatus.ACTIVE.wireValue),
            remainingQueue = sortedQueue,
            newlyActivatedPass = null,
            effectiveExpiresAt = effectiveCurrent.expiresAt,
            changed = false
        )
    }

    if (sortedQueue.isEmpty()) {
        return DutyPassQueueResolution(
            activePass = null,
            remainingQueue = emptyList(),
            newlyActivatedPass = null,
            effectiveExpiresAt = 0L,
            changed = currentActive != null && currentActive.status == DutyPassEntryStatus.ACTIVE.wireValue
        )
    }

    val nextPass = sortedQueue.first()
    val activatedPass = nextPass.copy(
        status = DutyPassEntryStatus.ACTIVE.wireValue,
        activatedAt = nowMillis,
        expiresAt = nowMillis + nextPass.effectiveDurationMs
    )
    return DutyPassQueueResolution(
        activePass = activatedPass,
        remainingQueue = sortedQueue.drop(1),
        newlyActivatedPass = activatedPass,
        effectiveExpiresAt = activatedPass.expiresAt,
        changed = true
    )
}

/**
 * Computes the exact active/queued Duty Pass state when a Captain purchases or claims a new pass.
 * - First advances any expired pass if a standby pass was already waiting in queue.
 * - If an active pass is running (or paused), the new pass is queued in FIFO standby order.
 * - Otherwise, the new pass activates immediately.
 */
fun planDutyPassPurchase(
    currentActive: CaptainDutyPassEntry?,
    legacyExpiresAt: Long,
    queuedPasses: List<CaptainDutyPassEntry>,
    isPaused: Boolean,
    newPassId: String,
    plan: DutyPassPlan,
    source: String = "WALLET",
    priceInr: Long = plan.activePrice,
    nowMillis: Long = System.currentTimeMillis()
): DutyPassPurchasePlan {
    val resolved = resolveDutyPassQueueState(
        currentActive = currentActive,
        legacyExpiresAt = legacyExpiresAt,
        queuedPasses = queuedPasses,
        isPaused = isPaused,
        nowMillis = nowMillis
    )
    val durationHours = plan.durationHours.coerceAtLeast(1L)
    val durationMs = durationHours * 3_600_000L
    val hasRunningPass = isPaused || (resolved.activePass != null && resolved.effectiveExpiresAt > nowMillis)

    return if (hasRunningPass) {
        val queuedEntry = CaptainDutyPassEntry(
            id = newPassId,
            planId = plan.id,
            planName = plan.name.ifBlank { "${durationHours}h Duty Pass" },
            durationHours = durationHours,
            durationMs = durationMs,
            priceInr = priceInr.coerceAtLeast(0L),
            status = DutyPassEntryStatus.QUEUED.wireValue,
            purchasedAt = nowMillis,
            activatedAt = 0L,
            expiresAt = 0L,
            source = source
        )
        val updatedQueue = resolved.remainingQueue + queuedEntry
        DutyPassPurchasePlan(
            resultingActivePass = resolved.activePass,
            resultingQueue = updatedQueue,
            newEntry = queuedEntry,
            wasQueued = true,
            queuePosition = updatedQueue.size,
            effectiveExpiresAt = resolved.effectiveExpiresAt,
            autoActivatedBeforePurchase = resolved.newlyActivatedPass
        )
    } else {
        val activeEntry = CaptainDutyPassEntry(
            id = newPassId,
            planId = plan.id,
            planName = plan.name.ifBlank { "${durationHours}h Duty Pass" },
            durationHours = durationHours,
            durationMs = durationMs,
            priceInr = priceInr.coerceAtLeast(0L),
            status = DutyPassEntryStatus.ACTIVE.wireValue,
            purchasedAt = nowMillis,
            activatedAt = nowMillis,
            expiresAt = nowMillis + durationMs,
            source = source
        )
        DutyPassPurchasePlan(
            resultingActivePass = activeEntry,
            resultingQueue = resolved.remainingQueue,
            newEntry = activeEntry,
            wasQueued = false,
            queuePosition = 0,
            effectiveExpiresAt = activeEntry.expiresAt,
            autoActivatedBeforePurchase = null
        )
    }
}

@Keep
@IgnoreExtraProperties
data class SawariCaptain(
    val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val vehicleType: String = VehicleType.BIKE.name,
    val vehicleSubType: String = VEHICLE_SUBTYPE_STANDARD,
    val vehicleNumber: String = "",
    val panNumber: String = "",
    val chassisNumber: String = "",
    val kycStatus: String = KycStatus.NOT_SUBMITTED.wireValue,
    val rejectionReason: String = "",
    val status: String = "active",
    val isSuspended: Boolean = false,
    val suspendReason: String = "",
    val suspendedAt: Long = 0L,
    val suspendCount: Int = 0,
    val suspensionHistory: List<SuspensionHistoryEntry> = emptyList(),
    val pausedDutyPassRemainingMs: Long = 0L,
    val dutyPassPaused: Boolean = false,
    val dutyPassRemainingMs: Long = 0L,
    val onlineActive: Boolean = false,
    val dutyPassExpiresAt: Long = 0L,
    val activeDutyPass: CaptainDutyPassEntry? = null,
    val queuedDutyPasses: List<CaptainDutyPassEntry> = emptyList(),
    val freeTrialUsed: Boolean = false,
    val promoWalletBalance: Long = 0L,
    val promoWalletBalanceExact: Double = promoWalletBalance.toDouble(),
    val bonusWalletBalance: Long = 0L,
    val bonusWalletBalanceExact: Double = bonusWalletBalance.toDouble(),
    val topUpBlockedUntil: Long = 0L,
    val challengeId: String = "",
    val challengeStartedAt: Long = 0L,
    val challengeCompletedRides: Long = 0L,
    val challengeRewardedAt: Long = 0L,
    val lat: Double = 29.3724,
    val lng: Double = 78.3700,
    val selfieBase64: String = "",
    val fcmToken: String = "",
    val trustedDeviceId: String = "",
    val hasCompletedFirstRide: Boolean = false,
    val referredByCaptainUid: String = "",
    val referralBonusRewarded: Boolean = false,
    val reKycRequired: Boolean = false,
    val reKycStatus: String = "",
    val reKycRequestedDocs: List<String> = emptyList(),
    val reKycReason: String = "",
    val reKycRequestedAt: Long = 0L,
    val reKycSubmittedAt: Long = 0L,
    val isDemoAccount: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val isLowSpeedEv: Boolean
        get() = vehicleSubType.equals(VEHICLE_SUBTYPE_LOW_SPEED_EV, ignoreCase = true)

    val isEffectivelySuspended: Boolean
        get() = isSuspended || status.equals("blocked", ignoreCase = true) || status.equals("suspended", ignoreCase = true)

    val sortedQueuedDutyPasses: List<CaptainDutyPassEntry>
        get() = sortQueuedDutyPassesFifo(queuedDutyPasses)

    fun effectiveDutyPassExpiresAt(): Long =
        maxOf(dutyPassExpiresAt, activeDutyPass?.expiresAt ?: 0L)

    fun effectiveActiveDutyPass(nowMillis: Long = System.currentTimeMillis()): CaptainDutyPassEntry? {
        val maxExpiry = effectiveDutyPassExpiresAt()
        if (dutyPassPaused) {
            return activeDutyPass ?: if (dutyPassRemainingMs > 0L) {
                CaptainDutyPassEntry(
                    id = "paused_active",
                    planName = "Active Duty Pass",
                    durationMs = dutyPassRemainingMs,
                    status = DutyPassEntryStatus.ACTIVE.wireValue,
                    source = "LEGACY"
                )
            } else null
        }
        if (activeDutyPass != null && maxExpiry > nowMillis) {
            return activeDutyPass.copy(
                expiresAt = maxExpiry,
                status = DutyPassEntryStatus.ACTIVE.wireValue
            )
        }
        if (maxExpiry > nowMillis) {
            return CaptainDutyPassEntry(
                id = "legacy_active",
                planName = "Active Duty Pass",
                durationHours = ((maxExpiry - nowMillis) / 3_600_000L).coerceAtLeast(1L),
                durationMs = (maxExpiry - nowMillis).coerceAtLeast(3_600_000L),
                status = DutyPassEntryStatus.ACTIVE.wireValue,
                expiresAt = maxExpiry,
                source = "LEGACY"
            )
        }
        return null
    }

    fun hasValidDutyPass(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (isEffectivelySuspended) return pausedDutyPassRemainingMs > 0L
        if (dutyPassPaused) return false
        return effectiveDutyPassExpiresAt() > nowMillis
    }

    fun hasActiveOrPausedDutyPass(nowMillis: Long = System.currentTimeMillis()): Boolean =
        dutyPassPaused || effectiveDutyPassExpiresAt() > nowMillis

    fun needsQueuedPassAutoActivation(nowMillis: Long = System.currentTimeMillis()): Boolean =
        !isEffectivelySuspended &&
            !dutyPassPaused &&
            !hasValidDutyPass(nowMillis) &&
            queuedDutyPasses.isNotEmpty()

    fun effectiveDutyPassRemainingMs(nowMillis: Long = System.currentTimeMillis()): Long {
        if (isEffectivelySuspended) return pausedDutyPassRemainingMs.coerceAtLeast(0L)
        if (dutyPassPaused) return dutyPassRemainingMs.coerceAtLeast(0L)
        return (effectiveDutyPassExpiresAt() - nowMillis).coerceAtLeast(0L)
    }

    val effectivePromoWalletBalanceExact: Double
        get() = if (kotlin.math.floor(promoWalletBalanceExact + 1e-6).toLong() == promoWalletBalance) {
            promoWalletBalanceExact
        } else {
            promoWalletBalance.toDouble()
        }

    val formattedPromoWalletBalance: String
        get() = formatWalletInr(effectivePromoWalletBalanceExact)

    val effectiveBonusWalletBalanceExact: Double
        get() = if (kotlin.math.floor(bonusWalletBalanceExact + 1e-6).toLong() == bonusWalletBalance) {
            bonusWalletBalanceExact.coerceAtLeast(0.0)
        } else {
            bonusWalletBalance.coerceAtLeast(0L).toDouble()
        }

    val formattedBonusWalletBalance: String
        get() = formatWalletInr(effectiveBonusWalletBalanceExact)

    /**
     * Combined usable balance for buying Duty Pass plans: Non-Withdrawable Bonus Wallet + positive Main Wallet.
     * Bonus Wallet is deducted first; Bonus Wallet can NEVER be withdrawn to UPI.
     */
    val totalDutyPassUsableBalance: Long
        get() = bonusWalletBalance.coerceAtLeast(0L) + promoWalletBalance.coerceAtLeast(0L)

    val hasNegativeWalletBalance: Boolean
        get() = effectivePromoWalletBalanceExact < -1e-6 || promoWalletBalance < 0L

    /**
     * True only when Captain's wallet drops strictly below the Admin-configured max negative limit
     * (e.g., limit = -100 -> -2 and -100 are allowed; -101 or lower is blocked).
     */
    fun isBelowNegativeWalletLimit(
        maxNegativeLimitInr: Long = DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
    ): Boolean {
        val normalizedLimit = if (maxNegativeLimitInr > 0L) -maxNegativeLimitInr else maxNegativeLimitInr
        return effectivePromoWalletBalanceExact < normalizedLimit.toDouble() - 1e-6
    }

    /**
     * True when the Captain is covered by an active (non-paused) Duty Pass or active
     * Global Free Pass Campaign, qualifying for 0% commission (Platform Fee only).
     */
    fun hasDutyPassCommissionWaiver(
        nowMillis: Long = System.currentTimeMillis(),
        globalFreePassActive: Boolean = false
    ): Boolean = !isEffectivelySuspended &&
        !dutyPassPaused &&
        (globalFreePassActive || hasValidDutyPass(nowMillis))

    fun canGoOnline(
        nowMillis: Long = System.currentTimeMillis(),
        globalFreePassActive: Boolean = false,
        maxNegativeLimitInr: Long = DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
    ): Boolean {
        if (isEffectivelySuspended) return false
        if (isBelowNegativeWalletLimit(maxNegativeLimitInr)) return false
        if (dutyPassPaused) return false
        return true
    }

    fun isTopUpBlocked(nowMillis: Long = System.currentTimeMillis()): Boolean =
        topUpBlockedUntil > nowMillis

    fun topUpBlockRemainingMs(nowMillis: Long = System.currentTimeMillis()): Long =
        (topUpBlockedUntil - nowMillis).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class ActiveCaptain(
    val id: String = "",
    val captainId: String = "",
    val name: String = "",
    val vehicleType: String = VehicleType.BIKE.name,
    val vehicleNumber: String = "",
    val onlineActive: Boolean = false,
    val lat: Double = 29.3724,
    val lng: Double = 78.3700,
    val bearingDeg: Double? = null,
    val updatedAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class KycRequest(
    val id: String = "",
    val captainId: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val vehicleType: String = VehicleType.BIKE.name,
    val vehicleSubType: String = VEHICLE_SUBTYPE_STANDARD,
    val vehicleNumber: String = "",
    val aadhaarNumber: String = "",
    val panNumber: String = "",
    val dlNumber: String = "",
    val chassisNumber: String = "",
    val aadhaarFrontBase64: String = "",
    val aadhaarBackBase64: String = "",
    val panPhotoBase64: String = "",
    val dlFrontBase64: String = "",
    val dlBackBase64: String = "",
    val rcPhotoBase64: String = "",
    val evPurchaseBillBase64: String = "",
    val captainWithEvPhotoBase64: String = "",
    val selfieBase64: String = "",
    val status: String = KycStatus.PENDING.wireValue,
    val rejectionReason: String = "",
    val referredByCaptainUid: String = "",
    val actionByName: String = "",
    val actionById: String = "",
    val reKycRequired: Boolean = false,
    val reKycStatus: String = "",
    val reKycRequestedDocs: List<String> = emptyList(),
    val reKycReason: String = "",
    val reKycRequestedAt: Long = 0L,
    val reKycSubmittedAt: Long = 0L,
    val reKycUploads: Map<String, String> = emptyMap(),
    val trustedDeviceId: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val isLowSpeedEv: Boolean
        get() = vehicleSubType.equals(VEHICLE_SUBTYPE_LOW_SPEED_EV, ignoreCase = true)
}

enum class KycDocumentType(
    val wireKey: String,
    val firebaseBase64Field: String,
    val displayTitle: String,
    val subtitle: String,
    val optionalIdFieldKey: String? = null,
    val optionalIdLabel: String? = null,
    val aliases: Set<String> = emptySet()
) {
    AADHAAR_FRONT(
        wireKey = "aadhaar_front",
        firebaseBase64Field = "aadhaarFrontBase64",
        displayTitle = "Aadhaar Card (Front)",
        subtitle = "Clear front photo of Aadhaar Card",
        optionalIdFieldKey = "aadhaarNumber",
        optionalIdLabel = "Aadhaar Number (12 digits)",
        aliases = setOf("aadhaar_front", "aadhaarfront", "aadhaarfrontbase64", "aadhaar", "aadhar", "aadhar_front", "aadharfront")
    ),
    AADHAAR_BACK(
        wireKey = "aadhaar_back",
        firebaseBase64Field = "aadhaarBackBase64",
        displayTitle = "Aadhaar Card (Back)",
        subtitle = "Clear back photo of Aadhaar Card with address",
        optionalIdFieldKey = "aadhaarNumber",
        optionalIdLabel = "Aadhaar Number (12 digits)",
        aliases = setOf("aadhaar_back", "aadhaarback", "aadhaarbackbase64", "aadhar_back", "aadharback")
    ),
    PAN_CARD(
        wireKey = "pan_card",
        firebaseBase64Field = "panPhotoBase64",
        displayTitle = "PAN Card",
        subtitle = "Clear photo of original PAN Card",
        optionalIdFieldKey = "panNumber",
        optionalIdLabel = "PAN Card Number",
        aliases = setOf("pan_card", "pancard", "pan", "pan_photo", "panphoto", "panphotobase64")
    ),
    DL_FRONT(
        wireKey = "dl_front",
        firebaseBase64Field = "dlFrontBase64",
        displayTitle = "Driving Licence (Front)",
        subtitle = "Clear front photo of valid Driving Licence",
        optionalIdFieldKey = "dlNumber",
        optionalIdLabel = "Driving Licence Number",
        aliases = setOf("dl_front", "dlfront", "dlfrontbase64", "dl", "driving_license", "driving_licence", "license", "licence")
    ),
    DL_BACK(
        wireKey = "dl_back",
        firebaseBase64Field = "dlBackBase64",
        displayTitle = "Driving Licence (Back)",
        subtitle = "Clear back photo of Driving Licence",
        optionalIdFieldKey = "dlNumber",
        optionalIdLabel = "Driving Licence Number",
        aliases = setOf("dl_back", "dlback", "dlbackbase64")
    ),
    RC_PHOTO(
        wireKey = "rc_photo",
        firebaseBase64Field = "rcPhotoBase64",
        displayTitle = "Vehicle RC / Registration",
        subtitle = "Clear photo of Vehicle Registration Certificate",
        optionalIdFieldKey = "vehicleNumber",
        optionalIdLabel = "Vehicle Registration Number",
        aliases = setOf("rc_photo", "rcphoto", "rcphotobase64", "rc", "vehicle_rc", "registration_certificate")
    ),
    EV_PURCHASE_BILL(
        wireKey = "ev_purchase_bill",
        firebaseBase64Field = "evPurchaseBillBase64",
        displayTitle = "EV Purchase Bill / Invoice",
        subtitle = "Clear photo of Low-Speed EV purchase invoice",
        optionalIdFieldKey = "chassisNumber",
        optionalIdLabel = "EV Chassis Number",
        aliases = setOf("ev_purchase_bill", "evpurchasebill", "evpurchasebillbase64", "ev_bill", "purchase_bill")
    ),
    CAPTAIN_WITH_EV(
        wireKey = "captain_with_ev",
        firebaseBase64Field = "captainWithEvPhotoBase64",
        displayTitle = "Captain with Vehicle Photo",
        subtitle = "Photo of Captain standing beside the vehicle",
        optionalIdFieldKey = null,
        optionalIdLabel = null,
        aliases = setOf("captain_with_ev", "captainwithev", "captainwithevphoto", "captainwithevphotobase64", "vehicle_photo")
    ),
    SELFIE(
        wireKey = "selfie",
        firebaseBase64Field = "selfieBase64",
        displayTitle = "Captain Live Selfie",
        subtitle = "Clear front-facing selfie of the Captain",
        optionalIdFieldKey = null,
        optionalIdLabel = null,
        aliases = setOf("selfie", "selfiebase64", "live_selfie", "captain_selfie", "photo", "profile_photo")
    );

    fun readExistingBase64(kycRequest: KycRequest?, captain: SawariCaptain?): String = when (this) {
        AADHAAR_FRONT -> kycRequest?.aadhaarFrontBase64.orEmpty()
        AADHAAR_BACK -> kycRequest?.aadhaarBackBase64.orEmpty()
        PAN_CARD -> kycRequest?.panPhotoBase64.orEmpty()
        DL_FRONT -> kycRequest?.dlFrontBase64.orEmpty()
        DL_BACK -> kycRequest?.dlBackBase64.orEmpty()
        RC_PHOTO -> kycRequest?.rcPhotoBase64.orEmpty()
        EV_PURCHASE_BILL -> kycRequest?.evPurchaseBillBase64.orEmpty()
        CAPTAIN_WITH_EV -> kycRequest?.captainWithEvPhotoBase64.orEmpty()
        SELFIE -> kycRequest?.selfieBase64?.ifBlank { captain?.selfieBase64.orEmpty() }
            ?: captain?.selfieBase64.orEmpty()
    }

    companion object {
        fun fromRawOrNull(raw: String?): KycDocumentType? {
            val normalized = raw?.trim()?.lowercase()?.replace("-", "_")?.replace(" ", "_")
                ?.takeIf { it.isNotBlank() } ?: return null
            val compact = normalized.replace("_", "")
            return entries.firstOrNull { entry ->
                entry.wireKey == normalized ||
                    entry.name.lowercase() == normalized ||
                    entry.firebaseBase64Field.lowercase() == compact ||
                    normalized in entry.aliases ||
                    compact in entry.aliases
            }
        }
    }
}

data class RequestedKycDocItem(
    val docId: String,
    val knownType: KycDocumentType?,
    val displayTitle: String,
    val subtitle: String,
    val optionalIdFieldKey: String? = null,
    val optionalIdLabel: String? = null
)

fun formatCustomKycDocTitle(rawDocId: String): String {
    val tokens = rawDocId.trim()
        .replace("-", " ")
        .replace("_", " ")
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }
    if (tokens.isEmpty()) return "Requested Document"
    return tokens.joinToString(" ") { token ->
        token.lowercase().replaceFirstChar { ch -> ch.titlecase() }
    }
}

fun sanitizeFirebaseKycDocKey(rawDocId: String): String {
    val known = KycDocumentType.fromRawOrNull(rawDocId)
    if (known != null) return known.wireKey
    val cleaned = rawDocId.trim()
        .lowercase()
        .replace(Regex("[^a-z0-9_]+"), "_")
        .trim('_')
        .take(48)
    return cleaned.ifBlank { "custom_document" }
}

fun parseRequestedKycDocItems(
    rawDocIds: List<String>,
    isLowSpeedEv: Boolean = false,
    fallbackWhenEmptyAndRequired: Boolean = false
): List<RequestedKycDocItem> {
    val parsed = LinkedHashMap<String, RequestedKycDocItem>()
    rawDocIds.forEach { raw ->
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return@forEach
        val known = KycDocumentType.fromRawOrNull(trimmed)
        if (known != null) {
            parsed.putIfAbsent(
                known.wireKey,
                RequestedKycDocItem(
                    docId = known.wireKey,
                    knownType = known,
                    displayTitle = known.displayTitle,
                    subtitle = known.subtitle,
                    optionalIdFieldKey = known.optionalIdFieldKey,
                    optionalIdLabel = known.optionalIdLabel
                )
            )
        } else {
            val safeKey = sanitizeFirebaseKycDocKey(trimmed)
            parsed.putIfAbsent(
                safeKey,
                RequestedKycDocItem(
                    docId = safeKey,
                    knownType = null,
                    displayTitle = formatCustomKycDocTitle(trimmed),
                    subtitle = "Requested by Admin (ID: $trimmed)"
                )
            )
        }
    }
    if (parsed.isEmpty() && fallbackWhenEmptyAndRequired) {
        val defaultTypes = if (isLowSpeedEv) {
            listOf(
                KycDocumentType.AADHAAR_FRONT,
                KycDocumentType.AADHAAR_BACK,
                KycDocumentType.EV_PURCHASE_BILL,
                KycDocumentType.CAPTAIN_WITH_EV,
                KycDocumentType.SELFIE
            )
        } else {
            listOf(
                KycDocumentType.AADHAAR_FRONT,
                KycDocumentType.AADHAAR_BACK,
                KycDocumentType.DL_FRONT,
                KycDocumentType.RC_PHOTO,
                KycDocumentType.SELFIE
            )
        }
        defaultTypes.forEach { type ->
            parsed[type.wireKey] = RequestedKycDocItem(
                docId = type.wireKey,
                knownType = type,
                displayTitle = type.displayTitle,
                subtitle = type.subtitle,
                optionalIdFieldKey = type.optionalIdFieldKey,
                optionalIdLabel = type.optionalIdLabel
            )
        }
    }
    return parsed.values.toList()
}

enum class CaptainKycUiStatus {
    VERIFIED,
    PENDING,
    RE_KYC_REQUESTED,
    RE_KYC_SUBMITTED,
    REJECTED
}

data class CaptainKycUiSummary(
    val status: CaptainKycUiStatus,
    val badgeLabel: String,
    val headline: String,
    val description: String,
    val adminReason: String,
    val showReUploadButton: Boolean,
    val requestedDocs: List<RequestedKycDocItem>
)

fun resolveCaptainKycUiSummary(
    captain: SawariCaptain,
    kycRequest: KycRequest?
): CaptainKycUiSummary {
    val capReStatus = captain.reKycStatus.trim().lowercase()
    val kycReStatus = kycRequest?.reKycStatus?.trim()?.lowercase().orEmpty()
    val mergedRawDocs = (captain.reKycRequestedDocs + (kycRequest?.reKycRequestedDocs ?: emptyList()))
        .map { it.trim() }
        .filter { it.isNotBlank() }
        .distinct()
    val adminReason = captain.reKycReason.ifBlank {
        kycRequest?.reKycReason.orEmpty()
    }.ifBlank {
        captain.rejectionReason.ifBlank { kycRequest?.rejectionReason.orEmpty() }
    }

    val isReKycSubmitted = (capReStatus == "submitted" || kycReStatus == "submitted") &&
        !captain.reKycRequired &&
        !(kycRequest?.reKycRequired ?: false) &&
        capReStatus != "requested" &&
        kycReStatus != "requested"

    val isReKycRequested = captain.reKycRequired ||
        (kycRequest?.reKycRequired == true) ||
        capReStatus == "requested" ||
        kycReStatus == "requested" ||
        (mergedRawDocs.isNotEmpty() &&
            capReStatus != "submitted" && kycReStatus != "submitted" &&
            capReStatus != "approved" && kycReStatus != "approved")

    if (isReKycRequested) {
        val docs = parseRequestedKycDocItems(
            rawDocIds = mergedRawDocs,
            isLowSpeedEv = captain.isLowSpeedEv || (kycRequest?.isLowSpeedEv == true),
            fallbackWhenEmptyAndRequired = true
        )
        return CaptainKycUiSummary(
            status = CaptainKycUiStatus.RE_KYC_REQUESTED,
            badgeLabel = "Re-KYC Required",
            headline = "Admin Requested KYC Documents",
            description = "Please upload the requested document(s) below so Admin can re-verify your Captain profile.",
            adminReason = adminReason,
            showReUploadButton = true,
            requestedDocs = docs
        )
    }

    if (isReKycSubmitted) {
        return CaptainKycUiSummary(
            status = CaptainKycUiStatus.RE_KYC_SUBMITTED,
            badgeLabel = "Pending Review",
            headline = "Re-KYC Documents Submitted",
            description = "Your updated KYC document(s) have been sent to Admin and are currently pending approval.",
            adminReason = adminReason,
            showReUploadButton = false,
            requestedDocs = emptyList()
        )
    }

    val primaryStatus = when {
        KycStatus.fromRaw(captain.kycStatus) == KycStatus.APPROVED ||
            KycStatus.fromRaw(kycRequest?.status) == KycStatus.APPROVED -> KycStatus.APPROVED
        KycStatus.fromRaw(captain.kycStatus) == KycStatus.REJECTED ||
            KycStatus.fromRaw(kycRequest?.status) == KycStatus.REJECTED -> KycStatus.REJECTED
        else -> KycStatus.PENDING
    }

    return when (primaryStatus) {
        KycStatus.APPROVED -> CaptainKycUiSummary(
            status = CaptainKycUiStatus.VERIFIED,
            badgeLabel = "Approved",
            headline = "KYC Verified & Approved",
            description = "Your identity and vehicle documents are verified by Sawari Admin.",
            adminReason = "",
            showReUploadButton = false,
            requestedDocs = emptyList()
        )
        KycStatus.REJECTED -> CaptainKycUiSummary(
            status = CaptainKycUiStatus.REJECTED,
            badgeLabel = "Rejected",
            headline = "KYC Verification Rejected",
            description = "Your KYC documents were rejected. Please upload clear documents for review.",
            adminReason = adminReason,
            showReUploadButton = true,
            requestedDocs = parseRequestedKycDocItems(
                rawDocIds = mergedRawDocs,
                isLowSpeedEv = captain.isLowSpeedEv || (kycRequest?.isLowSpeedEv == true),
                fallbackWhenEmptyAndRequired = true
            )
        )
        else -> CaptainKycUiSummary(
            status = CaptainKycUiStatus.PENDING,
            badgeLabel = "Pending",
            headline = "KYC Pending Approval",
            description = "Your submitted documents are currently under Admin verification.",
            adminReason = adminReason,
            showReUploadButton = false,
            requestedDocs = emptyList()
        )
    }
}

/**
 * Pure validation helper for Captain KYC submission supporting Standard vehicles, Car / Taxi,
 * and Low-Speed Electric Bikes (no number plate / no DL required).
 * Returns null when valid, or a clear user-facing error message.
 */
fun validateCaptainKycSubmission(
    vehicleType: String,
    vehicleSubType: String,
    vehicleNumber: String,
    aadhaarNumber: String,
    panNumber: String,
    dlNumber: String,
    chassisNumber: String,
    aadhaarFront: String,
    aadhaarBack: String,
    panPhoto: String,
    dlFront: String,
    dlBack: String,
    rcPhoto: String,
    evPurchaseBill: String,
    captainWithEvPhoto: String,
    selfie: String,
    captainName: String? = null
): String? {
    if (captainName != null && captainName.trim().length < 2) {
        return "Please enter your full name."
    }
    val isLowSpeedEv = vehicleType == VehicleType.BIKE.name &&
        vehicleSubType.equals(VEHICLE_SUBTYPE_LOW_SPEED_EV, ignoreCase = true)
    val isCarTaxi = vehicleType == VehicleType.MINI_CAB.name

    val cleanAadhaar = aadhaarNumber.filter { it.isDigit() }
    if (cleanAadhaar.length !in 12..16) return "Please enter a valid 12-digit Aadhaar number."
    if (aadhaarFront.isBlank() || aadhaarBack.isBlank()) return "Please upload both Aadhaar Front & Back photos."
    if (selfie.isBlank()) return "Please capture your live Captain selfie."

    if (isLowSpeedEv) {
        if (panNumber.trim().length < 10 || panPhoto.isBlank()) {
            return "PAN Card number & photo are required for Low-Speed EV KYC."
        }
        if (captainWithEvPhoto.isBlank()) {
            return "Please capture a live photo of you with your EV Bike."
        }
        if (evPurchaseBill.isBlank() && chassisNumber.trim().length < 5) {
            return "Please provide EV Purchase Bill/Invoice photo or Vehicle Chassis Number."
        }
        return null
    }

    if (isCarTaxi && (panNumber.trim().length < 10 || panPhoto.isBlank())) {
        return "PAN Card number & photo are required for Car / Taxi KYC."
    }
    if (vehicleNumber.trim().length < 4) return "Please enter your Vehicle RC / Number Plate."
    if (dlNumber.trim().length < 4) return "Please enter your Driving License (DL) number."
    if (dlFront.isBlank() || dlBack.isBlank()) return "Please upload both Driving License Front & Back photos."
    if (rcPhoto.isBlank()) return "Please upload your Vehicle RC photo."
    return null
}

@Keep
@IgnoreExtraProperties
data class DutyPass(
    val id: String = "",
    val captainId: String = "",
    val captainName: String = "",
    val durationLabel: String = "1 Day",
    val durationDays: Long = 1L,
    val activatedAt: Long = 0L,
    val expiresAt: Long = 0L,
    val activatedBy: String = ""
)

const val MIN_CAPTAIN_WALLET_TOPUP_INR = 200L
const val FAKE_PROOF_TOPUP_BLOCK_MS = 24L * 3_600_000L
const val SAWARI_PRIVACY_POLICY_URL = "https://shakir0786.github.io/Sawari/privacy.html"
const val SAWARI_SUPPORT_EMAIL = "sawaribijnor@gmail.com"
const val NOTIFICATION_CHANNEL_GENERAL = "sawari_general_updates"
const val NOTIFICATION_CHANNEL_RIDE_ALERTS = "sawari_ride_alerts"
const val NOTIFICATION_CHANNEL_OTP = "sawari_otp_alerts"
const val INCOMING_RIDE_ALERT_TIMEOUT_SECONDS = 30
const val RIDE_OTP_NOTIFICATION_TITLE = "Sawari Ride OTP"
const val PARCEL_OTP_NOTIFICATION_TITLE = "Sawari Parcel OTP"

fun generateFourDigitOtp(): String = (1000..9999).random().toString()

fun validateFourDigitPickupOtp(expectedOtp: String, enteredOtp: String): Boolean {
    val cleanExpected = expectedOtp.trim()
    val cleanEntered = enteredOtp.trim()
    return cleanExpected.length == 4 &&
        cleanExpected.all { it.isDigit() } &&
        cleanEntered == cleanExpected
}

fun formatRideOtpNotificationBody(otp: String): String =
    "Aapka ride start OTP ${otp.trim()} hai"

fun formatParcelOtpNotificationBody(otp: String): String =
    "Aapka parcel pickup OTP ${otp.trim()} hai"

@Keep
@IgnoreExtraProperties
data class DutyPassPlan(
    val id: String = "",
    val name: String = "",
    val originalPrice: Long = 0L,
    val offerPrice: Long = 0L,
    val durationHours: Long = 24L,
    val offerBadgeText: String = "",
    val isActive: Boolean = true,
    val updatedAt: Long = 0L
) {
    val activePrice: Long get() = offerPrice.coerceAtLeast(0L)
    val hasDiscount: Boolean get() = originalPrice > offerPrice
    val isFreeTrial: Boolean get() = activePrice == 0L

    fun formattedDuration(): String = when {
        durationHours % 24L == 0L && durationHours >= 24L -> {
            val days = durationHours / 24L
            if (days == 1L) "24 Hours (1 Day)" else "$days Days (${durationHours}h)"
        }
        else -> "$durationHours Hours"
    }
}

@Keep
@IgnoreExtraProperties
data class DutyPassRequest(
    val id: String = "",
    val captainUid: String = "",
    val captainName: String = "",
    val captainPhone: String = "",
    val planId: String = "",
    val planName: String = "",
    val durationHours: Long = 24L,
    val amountPaid: Long = 0L,
    val utrNumber: String = "",
    val screenshotBase64: String = "",
    val status: String = "pending",
    val rejectionReason: String = "",
    val actionByName: String = "",
    val actionById: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class WalletTopUpRequest(
    val id: String = "",
    val captainUid: String = "",
    val captainName: String = "",
    val captainPhone: String = "",
    val amount: Long = 0L,
    val utrNumber: String = "",
    val screenshotBase64: String = "",
    val status: String = "pending", // pending, approved, rejected
    val isFakeProof: Boolean = false,
    val rejectionReason: String = "",
    val actionByName: String = "",
    val actionById: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/**
 * Pure validation helper shared between UI and repository/tests for Captain Wallet Top-Up anti-spam rules.
 * Returns a human-readable error message or null when valid.
 */
fun validateCaptainTopUpSubmission(
    amount: Long,
    utrNumber: String,
    screenshotBase64: String,
    hasPendingRequest: Boolean,
    topUpBlockedUntil: Long,
    nowMillis: Long = System.currentTimeMillis()
): String? {
    if (topUpBlockedUntil > nowMillis) {
        return "Wallet top-up submissions are temporarily blocked for 24 hours due to fake proof."
    }
    if (hasPendingRequest) {
        return "You already have a pending top-up request awaiting Admin verification."
    }
    if (amount < MIN_CAPTAIN_WALLET_TOPUP_INR) {
        return "Minimum wallet top-up is ₹$MIN_CAPTAIN_WALLET_TOPUP_INR"
    }
    val cleanUtr = utrNumber.filter { it.isDigit() }
    if (cleanUtr.length != 12) {
        return "Please enter a valid 12-digit UTR / Transaction ID."
    }
    if (screenshotBase64.isBlank()) {
        return "Payment screenshot is mandatory."
    }
    return null
}

const val MIN_USER_WALLET_TOPUP_INR = 50L
const val MAX_USER_WALLET_TOPUP_INR = 10_000L

@Keep
@IgnoreExtraProperties
data class UserWalletTopUpRequest(
    val id: String = "",
    val userUid: String = "",
    val userName: String = "",
    val userPhone: String = "",
    val amount: Long = 0L,
    val utrNumber: String = "",
    val screenshotBase64: String = "",
    val paymentGateway: String = "UPI",
    val gatewayPaymentId: String = "",
    val status: String = "pending", // pending, approved, rejected
    val rejectionReason: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

/**
 * Pure validation helper shared between UI, repository, and tests for Passenger Wallet Add Money.
 */
fun validateUserWalletTopUpSubmission(
    amount: Long,
    utrNumber: String,
    screenshotBase64: String,
    hasPendingRequest: Boolean
): String? {
    if (hasPendingRequest) {
        return "You already have a pending Add Money request awaiting verification."
    }
    if (amount < MIN_USER_WALLET_TOPUP_INR) {
        return "Minimum Add Money amount is ₹$MIN_USER_WALLET_TOPUP_INR."
    }
    if (amount > MAX_USER_WALLET_TOPUP_INR) {
        return "Maximum Add Money amount per transaction is ₹$MAX_USER_WALLET_TOPUP_INR."
    }
    val cleanUtr = utrNumber.filter { it.isDigit() }
    if (cleanUtr.length != 12) {
        return "Please enter a valid 12-digit UTR / Transaction ID."
    }
    if (screenshotBase64.isBlank()) {
        return "Payment screenshot is mandatory."
    }
    return null
}

@Keep
@IgnoreExtraProperties
data class SawariRide(
    val id: String = "",
    val passengerUid: String = "",
    val passengerName: String = "",
    val passengerPhone: String = "",
    val captainUid: String = "",
    val captainName: String = "",
    val captainPhone: String = "",
    val captainVehicleNumber: String = "",
    val captainSelfieBase64: String = "",
    val captainLat: Double = 0.0,
    val captainLng: Double = 0.0,
    val captainBearingDeg: Double? = null,
    val captainLocationUpdatedAt: Long = 0L,
    val vehicleType: String = VehicleType.BIKE.name,
    val bookingCategory: String = "",
    val seatsCount: Int = 1,
    val pickupAddress: String = "",
    val pickupLat: Double = 29.3724,
    val pickupLng: Double = 78.3700,
    val dropAddress: String = "",
    val dropLat: Double = 29.4050,
    val dropLng: Double = 78.4200,
    val distanceKm: Double = 0.0,
    val etaMinutes: Long = 1L,
    val originalFareInr: Long = 0L,
    val discountInr: Long = 0L,
    val promoCode: String = "",
    val fareInr: Long = 20L,
    val baseFareInr: Long = 0L,
    val distanceChargeInr: Long = 0L,
    val platformFeeInr: Long = 0L,
    val captainEarningInr: Long = 0L,
    val extraTipInr: Long = 0L,
    val tipInr: Long = 0L,
    val useWallet: Boolean = false,
    val walletPaidAmount: Long = 0L,
    val onlinePaidAmount: Long = 0L,
    val onlinePaymentId: String = "",
    val onlinePaymentGateway: String = "",
    val onlinePaymentRequestedAt: Long = 0L,
    val cashToPay: Long = 0L,
    val captainWalletDeltaInr: Long = 0L,
    val captainOnlineCreditInr: Long = 0L,
    val captainCashDebitInr: Long = 0L,
    val sawariCommissionInr: Long = 0L,
    val walletDeducted: Boolean = false,
    val walletRefunded: Boolean = false,
    val emergencyEnded: Boolean = false,
    val emergencyEndReason: String = "",
    val flaggedForAdminReview: Boolean = false,
    val arrivedAtPickupAt: Long = 0L,
    val rideStartedAt: Long = 0L,
    val waitingChargeInr: Long = 0L,
    val waitingChargeRatePerMin: Long = 2L,
    val freeWaitingMinutes: Long = 3L,
    val rideOtp: String = "",
    val status: String = RideStatus.SEARCHING.wireValue,
    val cancelledBy: String = "",
    val cancellationReason: String = "",
    val cancelledAt: Long = 0L,
    val paymentMethod: String = "",
    val rating: Long = 0L,
    val ratingSkipped: Boolean = false,
    val passengerRating: Long = 0L,
    val passengerRatingSkipped: Boolean = false,
    val rejectedBy: List<String> = emptyList(),
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val totalRideFareInr: Long
        get() = if (originalFareInr > 0L) originalFareInr else (fareInr + discountInr)

    val hasValidCaptainLocation: Boolean
        get() = captainLat != 0.0 &&
            captainLng != 0.0 &&
            Sawari.com.geo.BijnorGeoFence.isInsideBijnorBounds(captainLat, captainLng)

    val effectiveCaptainEarningInr: Long
        get() = when {
            captainEarningInr > 0L -> captainEarningInr + waitingChargeInr.coerceAtLeast(0L)
            else -> (totalRideFareInr - platformFeeInr.coerceAtLeast(0L)).coerceAtLeast(0L)
        }

    val effectiveCaptainTotalWithTipInr: Long
        get() = effectiveCaptainEarningInr + tipInr.coerceAtLeast(0L)

    val totalOnlineOrWalletPaidInr: Long
        get() = walletPaidAmount.coerceAtLeast(0L) + onlinePaidAmount.coerceAtLeast(0L)

    val effectiveCashToPayInr: Long
        get() = if (totalOnlineOrWalletPaidInr > 0L) {
            (fareInr - totalOnlineOrWalletPaidInr).coerceAtLeast(0L)
        } else if (cashToPay > 0L) {
            cashToPay
        } else {
            fareInr.coerceAtLeast(0L)
        }

    val isOnlinePaidRide: Boolean
        get() = effectiveCashToPayInr == 0L && totalOnlineOrWalletPaidInr > 0L

    val paymentMethodDisplayLabel: String
        get() = when {
            (onlinePaymentGateway.equals("RAZORPAY", ignoreCase = true) || onlinePaymentGateway.equals("SAWARI_QR", ignoreCase = true)) &&
                effectiveCashToPayInr == 0L && walletPaidAmount > 0L -> "Online + Wallet"
            onlinePaymentGateway.equals("RAZORPAY", ignoreCase = true) && effectiveCashToPayInr == 0L -> "Online (Razorpay)"
            onlinePaymentGateway.equals("SAWARI_QR", ignoreCase = true) && effectiveCashToPayInr == 0L -> "Online (Payment Gateway)"
            paymentMethod.equals("ONLINE_GATEWAY", ignoreCase = true) -> "Online Payment"
            paymentMethod.equals("ONLINE_AND_WALLET", ignoreCase = true) -> "Online + Wallet"
            paymentMethod.equals("WALLET", ignoreCase = true) || (effectiveCashToPayInr == 0L && walletPaidAmount > 0L) -> "Sawari Wallet"
            paymentMethod.equals("HYBRID", ignoreCase = true) || (effectiveCashToPayInr > 0L && totalOnlineOrWalletPaidInr > 0L) -> "Online + Cash"
            else -> "Cash"
        }

    /**
     * Exact net amount the Captain earned from this ride (Cash kept minus Wallet deduction,
     * OR Online/Wallet credit into Captain Wallet + Promo credit + Tip).
     */
    val netSettledCaptainEarningInr: Long
        get() {
            val tip = tipInr.coerceAtLeast(0L)
            val hasSettledAuditFields = captainOnlineCreditInr > 0L ||
                captainCashDebitInr > 0L ||
                sawariCommissionInr > 0L ||
                captainWalletDeltaInr != 0L
            if (hasSettledAuditFields) {
                val baseNet = when {
                    isOnlinePaidRide -> (captainOnlineCreditInr + discountInr).coerceAtLeast(0L)
                    totalOnlineOrWalletPaidInr > 0L && effectiveCashToPayInr > 0L ->
                        (effectiveCashToPayInr + captainOnlineCreditInr + discountInr - captainCashDebitInr).coerceAtLeast(0L)
                    else -> (effectiveCashToPayInr + discountInr - captainCashDebitInr).coerceAtLeast(0L)
                }
                return baseNet + tip
            }
            return effectiveCaptainTotalWithTipInr
        }

    /**
     * True while a ride is actively in progress (accepted, arrived at pickup, ongoing,
     * reached drop location, or awaiting payment collection).
     * Used to safely keep both screens synced and defer Suspended Lock Screen until settled.
     */
    fun isRideInProgress(): Boolean = status.equals(RideStatus.ACCEPTED.wireValue, ignoreCase = true) ||
        status.equals("arrived", ignoreCase = true) ||
        status.equals(RideStatus.ONGOING.wireValue, ignoreCase = true) ||
        status.equals(RideStatus.REACHED_DROP.wireValue, ignoreCase = true) ||
        status.equals(RideStatus.AWAITING_PAYMENT.wireValue, ignoreCase = true)

    /**
     * True once Captain confirms payment (COMPLETED) and User hasn't submitted or skipped rating yet.
     */
    fun needsUserRating(): Boolean =
        status.equals(RideStatus.COMPLETED.wireValue, ignoreCase = true) &&
            rating == 0L &&
            !ratingSkipped

    fun freeWaitingRemainingSeconds(
        nowMillis: Long = System.currentTimeMillis(),
        freeMinutesOverride: Long? = null
    ): Long {
        if (arrivedAtPickupAt <= 0L) return (freeMinutesOverride ?: freeWaitingMinutes).coerceAtLeast(1L) * 60L
        val freeSecs = (freeMinutesOverride ?: freeWaitingMinutes).coerceAtLeast(1L) * 60L
        val elapsedSecs = ((nowMillis - arrivedAtPickupAt) / 1000L).coerceAtLeast(0L)
        return (freeSecs - elapsedSecs).coerceAtLeast(0L)
    }

    fun paidWaitingOvertimeSeconds(
        nowMillis: Long = System.currentTimeMillis(),
        freeMinutesOverride: Long? = null
    ): Long {
        if (arrivedAtPickupAt <= 0L) return 0L
        val freeSecs = (freeMinutesOverride ?: freeWaitingMinutes).coerceAtLeast(1L) * 60L
        val elapsedSecs = ((nowMillis - arrivedAtPickupAt) / 1000L).coerceAtLeast(0L)
        return (elapsedSecs - freeSecs).coerceAtLeast(0L)
    }

    /**
     * Calculates waiting fee in INR.
     * - Before arrival: 0
     * - Once ride is ONGOING/REACHED_DROP/AWAITING_PAYMENT/COMPLETED: locked waitingChargeInr
     * - While ACCEPTED & arrived: ₹0 during free minutes, then ratePerMin per started minute after free window.
     */
    fun calculateLiveWaitingCharge(
        nowMillis: Long = System.currentTimeMillis(),
        freeMinutesOverride: Long? = null,
        ratePerMinOverride: Long? = null
    ): Long {
        if (status == RideStatus.ONGOING.wireValue ||
            status == RideStatus.REACHED_DROP.wireValue ||
            status == RideStatus.AWAITING_PAYMENT.wireValue ||
            status == RideStatus.COMPLETED.wireValue
        ) {
            return waitingChargeInr.coerceAtLeast(0L)
        }
        if (arrivedAtPickupAt <= 0L) return 0L
        val overtimeSecs = paidWaitingOvertimeSeconds(nowMillis, freeMinutesOverride)
        if (overtimeSecs <= 0L) return 0L
        val billableMinutes = ((overtimeSecs - 1L) / 60L) + 1L
        val rate = (ratePerMinOverride ?: waitingChargeRatePerMin).coerceAtLeast(0L)
        return billableMinutes * rate
    }
}

@Keep
@IgnoreExtraProperties
data class DispatchRequest(
    val id: String = "",
    val passengerUid: String = "",
    val passengerName: String = "",
    val passengerPhone: String = "",
    val vehicleType: String = VehicleType.BIKE.name,
    val bookingCategory: String = "",
    val seatsCount: Int = 1,
    val pickupAddress: String = "",
    val pickupLat: Double = 29.3724,
    val pickupLng: Double = 78.3700,
    val dropAddress: String = "",
    val dropLat: Double = 29.4050,
    val dropLng: Double = 78.4200,
    val distanceKm: Double = 0.0,
    val etaMinutes: Long = 1L,
    val originalFareInr: Long = 0L,
    val discountInr: Long = 0L,
    val promoCode: String = "",
    val fareInr: Long = 20L,
    val baseFareInr: Long = 0L,
    val distanceChargeInr: Long = 0L,
    val platformFeeInr: Long = 0L,
    val captainEarningInr: Long = 0L,
    val extraTipInr: Long = 0L,
    val dispatchRadiusKm: Double = DEFAULT_AUTO_DISPATCH_RADIUS_KM,
    val useWallet: Boolean = false,
    val walletPaidAmount: Long = 0L,
    val cashToPay: Long = 0L,
    val walletDeducted: Boolean = false,
    val walletRefunded: Boolean = false,
    val claimedBy: String = "",
    val rejectedBy: List<String> = emptyList(),
    val createdAt: Long = 0L
) {
    val totalRideFareInr: Long
        get() = if (originalFareInr > 0L) originalFareInr else (fareInr + discountInr)

    val effectiveCaptainEarningInr: Long
        get() = when {
            captainEarningInr > 0L -> captainEarningInr
            else -> (totalRideFareInr - platformFeeInr.coerceAtLeast(0L)).coerceAtLeast(0L)
        }

    val effectiveCashToPayInr: Long
        get() = if (walletPaidAmount > 0L) {
            (fareInr - walletPaidAmount).coerceAtLeast(0L)
        } else if (cashToPay > 0L) {
            cashToPay
        } else {
            fareInr.coerceAtLeast(0L)
        }
}

@Keep
@IgnoreExtraProperties
data class UserPromo(
    val id: String = "",
    val code: String = "",
    val discountType: String = "FLAT", // FLAT or PERCENT
    val discountValue: Long = 0L,
    val maxDiscountInr: Long = 0L,
    val minRideFare: Long = 0L,
    val description: String = "",
    val isActive: Boolean = true,
    val updatedAt: Long = 0L
) {
    fun calculateDiscount(originalFare: Long): Long {
        if (!isActive || originalFare <= 0L || originalFare < minRideFare || discountValue <= 0L) return 0L
        val raw = if (discountType.equals("PERCENT", ignoreCase = true)) {
            val pct = (originalFare * discountValue) / 100L
            if (maxDiscountInr > 0L) minOf(pct, maxDiscountInr) else pct
        } else {
            discountValue
        }
        return raw.coerceIn(0L, originalFare)
    }

    fun summaryLabel(): String = if (discountType.equals("PERCENT", ignoreCase = true)) {
        val cap = if (maxDiscountInr > 0L) " up to ₹$maxDiscountInr" else ""
        "${discountValue}% OFF$cap"
    } else {
        "Flat ₹$discountValue OFF"
    }
}

@Keep
@IgnoreExtraProperties
data class PromoTransaction(
    val id: String = "",
    val type: String = "RIDE_CREDIT", // RIDE_CREDIT, DUTY_PASS_REDEEM, PAYOUT_WITHDRAWAL
    val direction: String = "CREDIT", // CREDIT or DEBIT
    val amount: Long = 0L,
    val exactAmount: Double = amount.toDouble(),
    val description: String = "",
    val referenceId: String = "",
    val status: String = "completed", // completed, pending, paid, rejected
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class PromoPayoutRequest(
    val id: String = "",
    val captainUid: String = "",
    val captainName: String = "",
    val captainPhone: String = "",
    val captainUpiId: String = "",
    val amount: Long = 0L,
    val status: String = "pending", // pending, paid, rejected
    val rejectionReason: String = "",
    val actionByName: String = "",
    val actionById: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class GlobalFreePassCampaign(
    val enabled: Boolean = false,
    val title: String = "Global Free Pass Campaign",
    val startTimeMillis: Long = 0L,
    val endTimeMillis: Long = 0L,
    val updatedAt: Long = 0L
) {
    fun isCurrentlyActive(nowMillis: Long = System.currentTimeMillis()): Boolean {
        if (!enabled) return false
        if (startTimeMillis > 0L && nowMillis < startTimeMillis) return false
        if (endTimeMillis > 0L && nowMillis > endTimeMillis) return false
        return true
    }
}

@Keep
@IgnoreExtraProperties
data class RideChallenge(
    val id: String = "default_challenge",
    val title: String = "Captain Ride Challenge",
    val description: String = "",
    val targetRides: Long = 15L,
    val durationHours: Long = 72L,
    val rewardHours: Long = 24L,
    val rewardCashInr: Long = 0L,
    val isActive: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val effectivePublishedAt: Long get() = if (createdAt > 0L) createdAt else updatedAt
}

@Keep
@IgnoreExtraProperties
data class CaptainChallengeProgress(
    val challengeId: String = "",
    val title: String = "",
    val description: String = "",
    val targetRides: Long = 15L,
    val durationHours: Long = 72L,
    val rewardHours: Long = 24L,
    val rewardCashInr: Long = 0L,
    val joinedAt: Long = 0L,
    val expiresAt: Long = 0L,
    val completedRides: Long = 0L,
    val rewardedAt: Long = 0L,
    val status: String = "active" // "active", "completed", "expired"
) {
    val isCompleted: Boolean
        get() = rewardedAt > 0L || status.equals("completed", ignoreCase = true) || completedRides >= targetRides

    fun isExpired(nowMillis: Long = System.currentTimeMillis()): Boolean =
        !isCompleted && (
            status.equals("expired", ignoreCase = true) ||
                (expiresAt > 0L && nowMillis > expiresAt)
            )

    fun remainingMs(nowMillis: Long = System.currentTimeMillis()): Long =
        (expiresAt - nowMillis).coerceAtLeast(0L)

    fun progressFraction(): Float =
        if (targetRides <= 0L) 0f else (completedRides.toFloat() / targetRides.toFloat()).coerceIn(0f, 1f)
}

data class CaptainHomeChallengeSelection(
    val latestActiveChallenge: RideChallenge?,
    val latestJoinedProgress: CaptainChallengeProgress?
) {
    val hasVisibleCard: Boolean
        get() = latestJoinedProgress != null || latestActiveChallenge != null
}

fun resolveCaptainHomeChallengeSelection(
    allRideChallenges: List<RideChallenge>,
    joinedChallenges: List<CaptainChallengeProgress>,
    nowMillis: Long = System.currentTimeMillis()
): CaptainHomeChallengeSelection {
    val nonExpiredJoined = joinedChallenges.filter { !it.isExpired(nowMillis) }
    val activeJoinedById = nonExpiredJoined.associateBy { it.challengeId }
    val expiredJoinedIds = joinedChallenges
        .filter { it.isExpired(nowMillis) }
        .map { it.challengeId }
        .toSet()

    val latestActiveChallenge = allRideChallenges
        .filter { it.isActive && it.id !in expiredJoinedIds }
        .maxByOrNull { it.effectivePublishedAt }

    val latestJoinedProgress = latestActiveChallenge?.let { ch ->
        activeJoinedById[ch.id]
    } ?: nonExpiredJoined.maxByOrNull { it.joinedAt }

    return CaptainHomeChallengeSelection(
        latestActiveChallenge = latestActiveChallenge,
        latestJoinedProgress = latestJoinedProgress
    )
}

fun formatChallengeDurationPrimary(hours: Long, isHindi: Boolean): String {
    val safe = hours.coerceAtLeast(1L)
    return if (safe >= 24L && safe % 24L == 0L) {
        val days = safe / 24L
        if (isHindi) "$days दिन" else if (days == 1L) "1 Day" else "$days Days"
    } else {
        if (isHindi) "$safe घंटे" else if (safe == 1L) "1 Hour" else "${safe}h"
    }
}

fun formatChallengeDurationCompact(hours: Long, isHindi: Boolean): String {
    val safe = hours.coerceAtLeast(1L)
    return if (safe >= 24L && safe % 24L == 0L) {
        val days = safe / 24L
        if (isHindi) "$days दिन (${safe}घं)" else if (days == 1L) "1d (${safe}h)" else "${days}d (${safe}h)"
    } else {
        if (isHindi) "${safe}घं" else "${safe}h"
    }
}

fun formatChallengeRewardPrimary(
    rewardHours: Long,
    rewardCashInr: Long = 0L,
    isHindi: Boolean
): String {
    val safeHours = rewardHours.coerceAtLeast(0L)
    val passPart = when {
        safeHours >= 24L && safeHours % 24L == 0L -> {
            val days = safeHours / 24L
            if (isHindi) "$days दिन फ्री पास"
            else if (days == 1L) "1d Free Pass"
            else "${days}d Free Pass"
        }
        safeHours > 0L -> {
            if (isHindi) "${safeHours}घं फ्री पास" else "${safeHours}h Free Pass"
        }
        else -> ""
    }
    val cashPart = if (rewardCashInr > 0L) {
        if (isHindi) "₹$rewardCashInr कैश" else "₹$rewardCashInr Cash"
    } else ""
    return listOf(cashPart, passPart).filter { it.isNotBlank() }.joinToString(" + ")
        .ifBlank { if (isHindi) "फ्री ड्यूटी पास" else "Free Duty Pass" }
}

fun formatChallengeRewardSub(
    rewardHours: Long,
    isHindi: Boolean
): String {
    val safeHours = rewardHours.coerceAtLeast(0L)
    return if (safeHours > 0L) {
        if (isHindi) "${safeHours}घं ड्यूटी पास" else "${safeHours}h Duty Pass"
    } else {
        if (isHindi) "बोनस इनाम" else "Bonus Reward"
    }
}

fun countUnseenActiveChallenges(
    allChallenges: List<RideChallenge>,
    joinedChallengeIds: Set<String>,
    lastSeenTimestamp: Long
): Int = allChallenges.count { challenge ->
    challenge.isActive &&
        challenge.id.isNotBlank() &&
        challenge.id !in joinedChallengeIds &&
        challenge.effectivePublishedAt > lastSeenTimestamp
}

enum class SawariAppTheme(
    val wireValue: String,
    val displayName: String,
    val hindiDisplayName: String,
    val badgeLabel: String,
    val description: String,
    val isDark: Boolean,
    val hasNeonGlow: Boolean
) {
    STANDARD_LIGHT(
        wireValue = "standard_light",
        displayName = "Standard Light",
        hindiDisplayName = "स्टैंडर्ड लाइट",
        badgeLabel = "DAYLIGHT",
        description = "High-contrast sunlight-readable light layout with crisp white cards & Sawari Amber.",
        isDark = false,
        hasNeonGlow = false
    ),
    DARK_NEON_GAMING(
        wireValue = "dark_neon_gaming",
        displayName = "Dark Neon Gaming",
        hindiDisplayName = "डार्क नियॉन गेमिंग",
        badgeLabel = "NEON HUD",
        description = "Cyber dark gaming interface with electric cyan & magenta glowing borders and HUD cards.",
        isDark = true,
        hasNeonGlow = true
    ),
    MIDNIGHT_ROYAL_GOLD(
        wireValue = "midnight_royal_gold",
        displayName = "Midnight Royal Gold",
        hindiDisplayName = "मिडनाइट रॉयल गोल्ड",
        badgeLabel = "DARK LUXE",
        description = "Velvet obsidian dark theme with luminous champagne gold glowing accents.",
        isDark = true,
        hasNeonGlow = true
    ),
    FOREST_EMERALD_PRO(
        wireValue = "forest_emerald_pro",
        displayName = "Emerald Executive",
        hindiDisplayName = "एमरल्ड प्रो",
        badgeLabel = "ECO PRO",
        description = "Fresh mint-alabaster daylight layout with deep executive emerald accents.",
        isDark = false,
        hasNeonGlow = false
    ),
    SUNSET_CORAL_MODERN(
        wireValue = "sunset_coral_modern",
        displayName = "Sunset Ember",
        hindiDisplayName = "सनसेट एम्बर",
        badgeLabel = "MODERN",
        description = "Warm sandstone light theme with bold sunset orange, coral & royal blue highlights.",
        isDark = false,
        hasNeonGlow = false
    );

    companion object {
        fun fromWireValueOrNull(raw: String?): SawariAppTheme? {
            val cleaned = raw?.trim().orEmpty()
            if (cleaned.isBlank()) return null
            return entries.firstOrNull { it.wireValue.equals(cleaned, ignoreCase = true) }
        }

        fun fromWireValue(raw: String?): SawariAppTheme =
            fromWireValueOrNull(raw) ?: STANDARD_LIGHT
    }
}

/**
 * Resolves the effective theme for the current device only:
 * - If the user/captain has selected a personal theme on this device, that theme takes precedence.
 * - Otherwise, the device follows the Admin's live global theme automatically.
 */
fun resolveDeviceAppTheme(
    adminDefaultTheme: SawariAppTheme,
    localOverrideTheme: SawariAppTheme?
): SawariAppTheme = localOverrideTheme ?: adminDefaultTheme

@Keep
@IgnoreExtraProperties
data class AppSettings(
    val maintenanceMode: Boolean = false,
    val maintenanceMessage: String = "Sawari is currently undergoing scheduled maintenance. Please check back shortly.",
    val requiredVersionCode: Long = 1L,
    val requiredVersionName: String = "1.0",
    val latestVersionCode: Long = 0L,
    val latestVersionName: String = "",
    val updateUrl: String = "",
    val appTheme: String = SawariAppTheme.STANDARD_LIGHT.wireValue,
    val spinAndWinEnabled: Boolean = false,
    val captainSpinAndWinEnabled: Boolean = false,
    val updatedAt: Long = 0L
) {
    val resolvedAppTheme: SawariAppTheme
        get() = SawariAppTheme.fromWireValue(appTheme)

    fun effectiveLatestVersionCode(): Long = maxOf(latestVersionCode, requiredVersionCode).coerceAtLeast(1L)

    fun effectiveLatestVersionName(): String = latestVersionName.trim().ifBlank { requiredVersionName.ifBlank { "1.0" } }

    fun requiresForceUpdate(currentVersionCode: Int, currentVersionName: String): Boolean {
        if (requiredVersionCode > currentVersionCode.toLong()) return true
        return isVersionNewer(requiredVersionName, currentVersionName)
    }

    fun hasUpdateAvailable(currentVersionCode: Int, currentVersionName: String): Boolean {
        if (requiresForceUpdate(currentVersionCode, currentVersionName)) return true
        if (effectiveLatestVersionCode() > currentVersionCode.toLong()) return true
        return isVersionNewer(effectiveLatestVersionName(), currentVersionName)
    }

    private fun isVersionNewer(targetVersion: String, currentVersion: String): Boolean {
        val reqParts = targetVersion.trim().split(".").mapNotNull { it.toIntOrNull() }
        val curParts = currentVersion.trim().split(".").mapNotNull { it.toIntOrNull() }
        if (reqParts.isEmpty() || curParts.isEmpty()) return false
        val maxLen = maxOf(reqParts.size, curParts.size)
        for (i in 0 until maxLen) {
            val req = reqParts.getOrElse(i) { 0 }
            val cur = curParts.getOrElse(i) { 0 }
            if (req > cur) return true
            if (req < cur) return false
        }
        return false
    }
}

@Keep
@IgnoreExtraProperties
data class FareSlabConfig(
    val slab1LimitKm: Double = 3.0,
    val slab1BaseFareInr: Double = 20.0,
    val slab2LimitKm: Double = 15.0,
    val slab2RatePerKmInr: Double = 3.0,
    val slab3RatePerKmInr: Double = 6.0
)

@Keep
@IgnoreExtraProperties
data class FareSettings(
    val freeWaitingMinutes: Long = 3L,
    val waitingChargePerMinuteInr: Long = 2L,
    val adminHelplinePhone: String = "",
    val bikeBaseFareInr: Long = 20L,
    val bikePerKmInr: Long = 7L,
    val autoBaseFareInr: Long = 35L,
    val autoPerKmInr: Long = 12L,
    val surgeEnabled: Boolean = false,
    val surgePercent: Long = 20L,
    val bikeTaxiSlab: FareSlabConfig = FareSlabConfig(
        slab1LimitKm = 3.0, slab1BaseFareInr = 20.0,
        slab2LimitKm = 15.0, slab2RatePerKmInr = 3.0, slab3RatePerKmInr = 6.0
    ),
    val eRickshawSharingSlab: FareSlabConfig = FareSlabConfig(
        slab1LimitKm = 4.0, slab1BaseFareInr = 15.0,
        slab2LimitKm = 15.0, slab2RatePerKmInr = 1.5, slab3RatePerKmInr = 2.5
    ),
    val eRickshawFullSlab: FareSlabConfig = FareSlabConfig(
        slab1LimitKm = 4.0, slab1BaseFareInr = 50.0,
        slab2LimitKm = 15.0, slab2RatePerKmInr = 6.0, slab3RatePerKmInr = 10.0
    ),
    val autoSharingSlab: FareSlabConfig = FareSlabConfig(
        slab1LimitKm = 4.0, slab1BaseFareInr = 15.0,
        slab2LimitKm = 15.0, slab2RatePerKmInr = 2.0, slab3RatePerKmInr = 3.5
    ),
    val autoFullSlab: FareSlabConfig = FareSlabConfig(
        slab1LimitKm = 3.0, slab1BaseFareInr = 40.0,
        slab2LimitKm = 15.0, slab2RatePerKmInr = 7.0, slab3RatePerKmInr = 12.0
    ),
    val carTaxiSlab: FareSlabConfig = FareSlabConfig(
        slab1LimitKm = 3.0, slab1BaseFareInr = 80.0,
        slab2LimitKm = 15.0, slab2RatePerKmInr = 12.0, slab3RatePerKmInr = 15.0
    ),
    val updatedAt: Long = 0L
) {
    fun slabFor(category: BookingCategory): FareSlabConfig = when (category) {
        BookingCategory.BIKE_TAXI -> bikeTaxiSlab
        BookingCategory.E_RICKSHAW_SHARING -> eRickshawSharingSlab
        BookingCategory.E_RICKSHAW_FULL -> eRickshawFullSlab
        BookingCategory.AUTO_SHARING -> autoSharingSlab
        BookingCategory.AUTO_FULL -> autoFullSlab
        BookingCategory.CAR_TAXI -> carTaxiSlab
    }
}

@Keep
@IgnoreExtraProperties
data class DutySelfieLog(
    val id: String = "",
    val captainUid: String = "",
    val captainName: String = "",
    val captainPhone: String = "",
    val vehicleNumber: String = "",
    val dateKey: String = "",
    val matched: Boolean = false,
    val livenessPassed: Boolean = false,
    val confidenceScore: Double = 0.0,
    val failureReason: String = "",
    val selfieBase64: String = "",
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class ReferralSettings(
    val enabled: Boolean = true,
    val passengerReferralEnabled: Boolean = true,
    val passengerRewardAmount: Long = 25L,
    val captainReferralEnabled: Boolean = true,
    val captainRewardAmount: Long = 50L,
    val welcomeBonusAmount: Long = 50L,
    val welcomeBonusValidityHours: Long = 48L,
    val userReferralBonusInr: Long = passengerRewardAmount,
    val captainReferralRewardHours: Long = 24L,
    val appDownloadUrl: String = "",
    val updatedAt: Long = 0L
) {
    val effectivePassengerRewardInr: Long
        get() = passengerRewardAmount.coerceAtLeast(0L)

    val effectiveCaptainRewardInr: Long
        get() = captainRewardAmount.coerceAtLeast(0L)
}

const val REFERRAL_ROLE_USER = "USER"
const val REFERRAL_ROLE_CAPTAIN = "CAPTAIN"
const val REFERRAL_STATUS_PENDING = "PENDING"
const val REFERRAL_STATUS_REWARDED = "REWARDED"
const val REFERRAL_STATUS_FAILED = "FAILED"
const val REFERRAL_EXPIRY_DAYS = 15L
const val REFERRAL_EXPIRY_WINDOW_MS = REFERRAL_EXPIRY_DAYS * 24L * 60L * 60L * 1000L

enum class ReferralUiStatus {
    SUCCESS,
    PENDING,
    FAILED
}

@Keep
@IgnoreExtraProperties
data class ReferralRecord(
    val id: String = "",
    val referrerUid: String = "",
    val referredUid: String = "",
    val referredName: String = "",
    val referredPhone: String = "",
    val role: String = REFERRAL_ROLE_USER,
    val status: String = REFERRAL_STATUS_PENDING,
    val rewardAmountInr: Long = 0L,
    val rewardHours: Long = 0L,
    val createdAt: Long = 0L,
    val expiresAt: Long = 0L,
    val rewardedAt: Long = 0L,
    val failedAt: Long = 0L,
    val failedReason: String = ""
) {
    val isRewarded: Boolean
        get() = status.equals(REFERRAL_STATUS_REWARDED, ignoreCase = true) ||
            status.equals("SUCCESS", ignoreCase = true)

    val isExplicitlyFailed: Boolean
        get() = status.equals(REFERRAL_STATUS_FAILED, ignoreCase = true) ||
            status.equals("EXPIRED", ignoreCase = true)

    val effectiveExpiresAt: Long
        get() = when {
            expiresAt > 0L -> expiresAt
            createdAt > 0L -> createdAt + REFERRAL_EXPIRY_WINDOW_MS
            else -> 0L
        }

    fun effectiveStatus(nowMillis: Long = System.currentTimeMillis()): ReferralUiStatus = when {
        isRewarded -> ReferralUiStatus.SUCCESS
        isExplicitlyFailed -> ReferralUiStatus.FAILED
        effectiveExpiresAt > 0L && nowMillis > effectiveExpiresAt -> ReferralUiStatus.FAILED
        else -> ReferralUiStatus.PENDING
    }

    fun isExpiredPending(nowMillis: Long = System.currentTimeMillis()): Boolean =
        !isRewarded && !isExplicitlyFailed && effectiveExpiresAt > 0L && nowMillis > effectiveExpiresAt

    fun remainingMs(nowMillis: Long = System.currentTimeMillis()): Long {
        val deadline = effectiveExpiresAt
        if (deadline <= 0L) return REFERRAL_EXPIRY_WINDOW_MS
        return (deadline - nowMillis).coerceAtLeast(0L)
    }

    fun remainingWindowLabel(nowMillis: Long = System.currentTimeMillis()): String {
        val rem = remainingMs(nowMillis)
        if (rem <= 0L) return "Expired"
        val days = rem / 86_400_000L
        val hours = (rem % 86_400_000L) / 3_600_000L
        return when {
            days >= 1L -> "${days}d ${hours}h left"
            hours >= 1L -> "${hours}h left"
            else -> "<1h left"
        }
    }
}

/**
 * Pure 15-day eligibility rule:
 * Returns true ONLY if the referred user/captain completes their 1st successful ride
 * on or before the 15-day referral expiry deadline.
 */
fun isReferralEligibleForFirstRideBonus(
    referralCreatedAt: Long,
    referralExpiresAt: Long = 0L,
    nowMillis: Long = System.currentTimeMillis()
): Boolean {
    val deadline = when {
        referralExpiresAt > 0L -> referralExpiresAt
        referralCreatedAt > 0L -> referralCreatedAt + REFERRAL_EXPIRY_WINDOW_MS
        else -> Long.MAX_VALUE
    }
    return nowMillis <= deadline
}

data class ReferralSummary(
    val totalInvited: Int = 0,
    val pendingCount: Int = 0,
    val rewardedCount: Int = 0,
    val failedCount: Int = 0,
    val totalEarnedInr: Long = 0L,
    val totalEarnedHours: Long = 0L
)

/**
 * Extracts a clean 10-digit Sawari referral code from user input
 * (accepts raw 10-digit mobile numbers, +91-prefixed numbers, or SAW-XXXXXXXXXX codes).
 */
fun normalizeReferralCode(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return if (digits.length >= 10) digits.takeLast(10) else digits
}

fun formatDisplayReferralCode(phoneOrUid: String): String =
    normalizeReferralCode(phoneOrUid).ifBlank { phoneOrUid.trim() }

fun maskReferralPhone(phone: String): String {
    val digits = normalizeReferralCode(phone)
    if (digits.length != 10) return phone
    return "+91 ${digits.take(2)}*** **${digits.takeLast(3)}"
}

fun computeReferralSummary(
    records: List<ReferralRecord>,
    nowMillis: Long = System.currentTimeMillis()
): ReferralSummary {
    val succeeded = records.filter { it.effectiveStatus(nowMillis) == ReferralUiStatus.SUCCESS }
    val failed = records.filter { it.effectiveStatus(nowMillis) == ReferralUiStatus.FAILED }
    val pending = (records.size - succeeded.size - failed.size).coerceAtLeast(0)
    return ReferralSummary(
        totalInvited = records.size,
        pendingCount = pending,
        rewardedCount = succeeded.size,
        failedCount = failed.size,
        totalEarnedInr = succeeded.sumOf { it.rewardAmountInr.coerceAtLeast(0L) },
        totalEarnedHours = succeeded.sumOf { it.rewardHours.coerceAtLeast(0L) }
    )
}

/**
 * Validates applying a friend's referral code post-signup (before completing 1st ride).
 * Returns null if valid, or a clear user-facing error message if invalid.
 */
fun validateApplyReferralCode(
    currentUid: String,
    currentReferredBy: String,
    hasCompletedFirstRide: Boolean,
    inputCode: String
): String? {
    if (currentReferredBy.isNotBlank()) {
        return "You have already linked a referral code."
    }
    if (hasCompletedFirstRide) {
        return "Referral code can only be applied before your 1st completed ride."
    }
    val cleanCode = normalizeReferralCode(inputCode)
    if (cleanCode.length != 10) {
        return "Enter a valid 10-digit Sawari referral mobile number."
    }
    if (cleanCode == normalizeReferralCode(currentUid)) {
        return "You cannot use your own referral code."
    }
    return null
}

fun resolveReferralInviteUrl(
    referralCode: String,
    settings: ReferralSettings,
    packageName: String = "com.sawari.bijnor"
): String {
    val configured = settings.appDownloadUrl.trim()
    if (configured.isNotBlank()) {
        return if (configured.startsWith("http://", ignoreCase = true) ||
            configured.startsWith("https://", ignoreCase = true)
        ) {
            configured
        } else {
            "https://$configured"
        }
    }
    val cleanPkg = packageName.trim().ifBlank { "com.sawari.bijnor" }
    val cleanCode = normalizeReferralCode(referralCode)
    return if (cleanCode.isNotBlank()) {
        "https://play.google.com/store/apps/details?id=$cleanPkg&referrer=$cleanCode"
    } else {
        "https://play.google.com/store/apps/details?id=$cleanPkg"
    }
}

fun buildPassengerReferralShareText(
    referrerName: String,
    referralCode: String,
    settings: ReferralSettings,
    isHindi: Boolean,
    packageName: String = "com.sawari.bijnor"
): String {
    val cleanCode = formatDisplayReferralCode(referralCode)
    val sender = referrerName.trim().ifBlank { if (isHindi) "आपका दोस्त" else "Your friend" }
    val passengerBonus = settings.effectivePassengerRewardInr
    val inviteUrl = resolveReferralInviteUrl(cleanCode, settings, packageName)
    return if (isHindi) {
        "नमस्ते! $sender आपको Sawari (बिजनौर की लोकल राइड ऐप) पर आमंत्रित कर रहे हैं।\n\n" +
            "साइन अप करते समय मेरा रेफरल कोड डालें: $cleanCode\n" +
            "• आपको ₹${settings.welcomeBonusAmount} वेलकम बोनस मिलेगा (पहली सवारी के बाद बोनस वॉलेट में अनलॉक) और रेफरर को ₹$passengerBonus बोनस वॉलेट में!\n" +
            "• बाइक, ई-रिक्शा, ऑटो और कार तुरंत बुक करें!\n\n" +
            "Sawari ऐप डाउनलोड करें:\n$inviteUrl"
    } else {
        "Hey! $sender invited you to ride with Sawari (Bijnor's local ride app).\n\n" +
            "Use my Referral Code during Sign Up: $cleanCode\n" +
            "• Get ₹${settings.welcomeBonusAmount} Welcome Bonus (unlocks into Bonus Wallet after your 1st ride) while your friend earns ₹$passengerBonus in Bonus Wallet!\n" +
            "• Book Bike, E-Rickshaw, Auto & Car rides instantly!\n\n" +
            "Download Sawari App:\n$inviteUrl"
    }
}

fun buildCaptainReferralShareText(
    captainName: String,
    referralCode: String,
    settings: ReferralSettings,
    isHindi: Boolean,
    packageName: String = "com.sawari.bijnor"
): String {
    val cleanCode = formatDisplayReferralCode(referralCode)
    val sender = captainName.trim().ifBlank { if (isHindi) "सवारी कैप्टन" else "A Sawari Captain" }
    val captainBonus = settings.effectiveCaptainRewardInr
    val inviteUrl = resolveReferralInviteUrl(cleanCode, settings, packageName)
    return if (isHindi) {
        "नमस्ते! कैप्टन $sender आपको Sawari Captain (बिजनौर) से जुड़ने के लिए आमंत्रित कर रहे हैं।\n\n" +
            "कैप्टन साइन अप के समय मेरा रेफरल कोड डालें: $cleanCode\n" +
            "• 15 दिन के अंदर पहली सवारी पूरी करते ही ₹$captainBonus कैप्टन बोनस वॉलेट में रेफरल इनाम!\n" +
            "• ज़ीरो कमीशन के साथ अपनी पूरी कमाई अपने पास रखें!\n\n" +
            "Sawari ऐप डाउनलोड करें:\n$inviteUrl"
    } else {
        "Hey! Captain $sender invited you to drive with Sawari Captain in Bijnor.\n\n" +
            "Enter my Referral Code during Captain Sign Up: $cleanCode\n" +
            "• Complete your 1st ride within 15 days to unlock ₹$captainBonus Captain Bonus Wallet referral reward!\n" +
            "• Keep 100% of your ride earnings with zero commission!\n\n" +
            "Download Sawari App:\n$inviteUrl"
    }
}


const val DEFAULT_PLATFORM_FEE_INR = 2L
const val DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR = -50L
const val DEFAULT_AUTO_DISPATCH_RADIUS_KM = 5.0
const val MIN_AUTO_DISPATCH_RADIUS_KM = 1.0
const val MAX_AUTO_DISPATCH_RADIUS_KM = 30.0
const val MAX_PASSENGER_TIP_INR = 500L
const val SETTLEMENT_MODE_FLAT = "FLAT"
const val SETTLEMENT_MODE_PERCENT = "PERCENT"
const val SETTLEMENT_MODE_FLAT_PLUS_PERCENT = "FLAT_PLUS_PERCENT"

@Keep
@IgnoreExtraProperties
data class OperationsSettings(
    val minCaptainWithdrawalInr: Long = 100L,
    val acceptingNewRideBookings: Boolean = true,
    val platformFeeInr: Long = DEFAULT_PLATFORM_FEE_INR,
    val captainWalletMaxNegativeLimitInr: Long = DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR,
    val autoDispatchRadiusKm: Double = DEFAULT_AUTO_DISPATCH_RADIUS_KM,
    // Admin-configurable Cash ride wallet deduction (User pays Cash -> deducted from Captain Wallet)
    val cashWalletDebitMode: String = SETTLEMENT_MODE_FLAT,
    val cashWalletDebitFlatInr: Long = -1L,
    val cashWalletDebitPercent: Double = 0.0,
    // Admin-configurable Online ride wallet credit (User pays Online -> paid to Sawari, credited to Captain Wallet)
    val onlineWalletCreditMode: String = SETTLEMENT_MODE_FLAT,
    val onlinePlatformDeductionFlatInr: Long = -1L,
    val onlineCaptainCreditPercent: Double = 100.0,
    // Admin-configurable public Razorpay Checkout Key ID (rzp_test_... / rzp_live_... — NEVER key secret!)
    val razorpayKeyId: String = "",
    // Optional public HTTPS backend URL for Razorpay order creation & HMAC verification
    val razorpayBackendUrl: String = "",
    val updatedAt: Long = 0L
) {
    val effectivePlatformFeeInr: Long
        get() = platformFeeInr.coerceAtLeast(0L)

    /** Always normalized to <= 0 (e.g. -50). */
    val effectiveMaxNegativeLimitInr: Long
        get() = if (captainWalletMaxNegativeLimitInr > 0L) {
            -captainWalletMaxNegativeLimitInr
        } else {
            captainWalletMaxNegativeLimitInr
        }

    val effectiveDispatchRadiusKm: Double
        get() = autoDispatchRadiusKm.coerceIn(MIN_AUTO_DISPATCH_RADIUS_KM, MAX_AUTO_DISPATCH_RADIUS_KM)

    val effectiveCashWalletDebitMode: String
        get() = when {
            cashWalletDebitMode.equals(SETTLEMENT_MODE_FLAT_PLUS_PERCENT, ignoreCase = true) -> SETTLEMENT_MODE_FLAT_PLUS_PERCENT
            cashWalletDebitMode.equals(SETTLEMENT_MODE_PERCENT, ignoreCase = true) -> SETTLEMENT_MODE_PERCENT
            else -> SETTLEMENT_MODE_FLAT
        }

    val effectiveOnlineWalletCreditMode: String
        get() = when {
            onlineWalletCreditMode.equals(SETTLEMENT_MODE_FLAT_PLUS_PERCENT, ignoreCase = true) -> SETTLEMENT_MODE_FLAT_PLUS_PERCENT
            onlineWalletCreditMode.equals(SETTLEMENT_MODE_PERCENT, ignoreCase = true) -> SETTLEMENT_MODE_PERCENT
            else -> SETTLEMENT_MODE_FLAT
        }

    val hasCustomSettlementRules: Boolean
        get() = effectiveCashWalletDebitMode != SETTLEMENT_MODE_FLAT ||
            cashWalletDebitFlatInr >= 0L ||
            effectiveOnlineWalletCreditMode != SETTLEMENT_MODE_FLAT ||
            onlinePlatformDeductionFlatInr >= 0L

    /** Amount (in ₹) deducted from Captain's Wallet when the User pays Cash directly to the Captain. */
    fun resolveCashRideWalletDebitInr(
        cashAmountInr: Long,
        fallbackPlatformFeeInr: Long = effectivePlatformFeeInr
    ): Long {
        val safeCash = cashAmountInr.coerceAtLeast(0L)
        if (safeCash == 0L) return 0L
        return when (effectiveCashWalletDebitMode) {
            SETTLEMENT_MODE_FLAT_PLUS_PERCENT -> {
                val flatDebit = (if (cashWalletDebitFlatInr >= 0L) cashWalletDebitFlatInr else fallbackPlatformFeeInr).coerceAtLeast(0L)
                val percentDebit = kotlin.math.round(safeCash * cashWalletDebitPercent.coerceIn(0.0, 100.0) / 100.0)
                    .toLong()
                    .coerceAtLeast(0L)
                (flatDebit + percentDebit).coerceIn(0L, safeCash)
            }
            SETTLEMENT_MODE_PERCENT -> {
                kotlin.math.round(safeCash * cashWalletDebitPercent.coerceIn(0.0, 100.0) / 100.0)
                    .toLong()
                    .coerceIn(0L, safeCash)
            }
            else -> {
                val flatDebit = if (cashWalletDebitFlatInr >= 0L) cashWalletDebitFlatInr else fallbackPlatformFeeInr
                flatDebit.coerceAtLeast(0L)
            }
        }
    }

    /** Amount (in ₹) credited into Captain's Wallet when the User pays Online (QR / Razorpay / Sawari Wallet). */
    fun resolveOnlineRideCaptainCreditInr(
        onlinePaidAmountInr: Long,
        fallbackPlatformFeeInr: Long = effectivePlatformFeeInr
    ): Long {
        val safeOnline = onlinePaidAmountInr.coerceAtLeast(0L)
        if (safeOnline == 0L) return 0L
        return when (effectiveOnlineWalletCreditMode) {
            SETTLEMENT_MODE_FLAT_PLUS_PERCENT -> {
                val flatCut = (if (onlinePlatformDeductionFlatInr >= 0L) onlinePlatformDeductionFlatInr else fallbackPlatformFeeInr).coerceAtLeast(0L)
                val commissionPct = (100.0 - onlineCaptainCreditPercent.coerceIn(0.0, 100.0)).coerceIn(0.0, 100.0)
                val percentCut = kotlin.math.round(safeOnline * commissionPct / 100.0)
                    .toLong()
                    .coerceAtLeast(0L)
                val totalSawariCut = (flatCut + percentCut).coerceIn(0L, safeOnline)
                (safeOnline - totalSawariCut).coerceAtLeast(0L)
            }
            SETTLEMENT_MODE_PERCENT -> {
                kotlin.math.round(safeOnline * onlineCaptainCreditPercent.coerceIn(0.0, 100.0) / 100.0)
                    .toLong()
                    .coerceIn(0L, safeOnline)
            }
            else -> {
                val flatCut = if (onlinePlatformDeductionFlatInr >= 0L) onlinePlatformDeductionFlatInr else fallbackPlatformFeeInr
                (safeOnline - flatCut.coerceAtLeast(0L)).coerceAtLeast(0L)
            }
        }
    }

    private fun formatPercentLabel(pct: Double): String {
        val clamped = pct.coerceIn(0.0, 100.0)
        return if (clamped % 1.0 == 0.0) "${clamped.toLong()}%" else "$clamped%"
    }

    fun cashDebitSummaryLabel(fallbackPlatformFeeInr: Long = effectivePlatformFeeInr): String =
        when (effectiveCashWalletDebitMode) {
            SETTLEMENT_MODE_FLAT_PLUS_PERCENT -> {
                val flat = (if (cashWalletDebitFlatInr >= 0L) cashWalletDebitFlatInr else fallbackPlatformFeeInr).coerceAtLeast(0L)
                "₹$flat + ${formatPercentLabel(cashWalletDebitPercent)}"
            }
            SETTLEMENT_MODE_PERCENT -> formatPercentLabel(cashWalletDebitPercent)
            else -> {
                val flat = if (cashWalletDebitFlatInr >= 0L) cashWalletDebitFlatInr else fallbackPlatformFeeInr
                "₹${flat.coerceAtLeast(0L)}"
            }
        }

    /**
     * Applies the Duty Pass vs No-Pass commission rule:
     * - With active Duty Pass (or active Global Free Pass Campaign): deducts ONLY the flat
     *   Platform Fee (`platformFeeInr`) with 0% commission on both Cash & Online orders.
     * - Without active Duty Pass: deducts the Admin-configured Commission % PLUS the flat
     *   Platform Fee (`platformFeeInr`) on both Cash & Online orders.
     */
    fun forCaptainDutyPassStatus(hasActiveDutyPass: Boolean): OperationsSettings {
        if (hasActiveDutyPass) {
            return copy(
                cashWalletDebitMode = SETTLEMENT_MODE_FLAT,
                cashWalletDebitFlatInr = -1L,
                cashWalletDebitPercent = 0.0,
                onlineWalletCreditMode = SETTLEMENT_MODE_FLAT,
                onlinePlatformDeductionFlatInr = -1L,
                onlineCaptainCreditPercent = 100.0
            )
        }
        val cashPct = cashWalletDebitPercent.coerceIn(0.0, 100.0)
        val onlineCommPct = (100.0 - onlineCaptainCreditPercent.coerceIn(0.0, 100.0)).coerceIn(0.0, 100.0)
        val cashMode = if (cashPct > 0.0) SETTLEMENT_MODE_FLAT_PLUS_PERCENT else effectiveCashWalletDebitMode
        val onlineMode = if (onlineCommPct > 0.0) SETTLEMENT_MODE_FLAT_PLUS_PERCENT else effectiveOnlineWalletCreditMode
        val cashFlat = if (effectiveCashWalletDebitMode == SETTLEMENT_MODE_PERCENT && cashWalletDebitFlatInr <= 0L) -1L else cashWalletDebitFlatInr
        val onlineFlat = if (effectiveOnlineWalletCreditMode == SETTLEMENT_MODE_PERCENT && onlinePlatformDeductionFlatInr <= 0L) -1L else onlinePlatformDeductionFlatInr
        return copy(
            cashWalletDebitMode = cashMode,
            cashWalletDebitFlatInr = cashFlat,
            cashWalletDebitPercent = cashPct,
            onlineWalletCreditMode = onlineMode,
            onlinePlatformDeductionFlatInr = onlineFlat,
            onlineCaptainCreditPercent = (100.0 - onlineCommPct).coerceIn(0.0, 100.0)
        )
    }

    fun onlineCreditSummaryLabel(fallbackPlatformFeeInr: Long = effectivePlatformFeeInr): String =
        when (effectiveOnlineWalletCreditMode) {
            SETTLEMENT_MODE_FLAT_PLUS_PERCENT -> {
                val flatCut = (if (onlinePlatformDeductionFlatInr >= 0L) onlinePlatformDeductionFlatInr else fallbackPlatformFeeInr).coerceAtLeast(0L)
                val commissionPct = (100.0 - onlineCaptainCreditPercent.coerceIn(0.0, 100.0)).coerceIn(0.0, 100.0)
                "Fare - (₹$flatCut + ${formatPercentLabel(commissionPct)})"
            }
            SETTLEMENT_MODE_PERCENT -> "${formatPercentLabel(onlineCaptainCreditPercent)} of fare"
            else -> {
                val flatCut = if (onlinePlatformDeductionFlatInr >= 0L) onlinePlatformDeductionFlatInr else fallbackPlatformFeeInr
                "Fare - ₹${flatCut.coerceAtLeast(0L)}"
            }
        }
}

@Keep
@IgnoreExtraProperties
data class PlatformFeeStats(
    val totalCollectedInr: Long = 0L,
    val totalRidesCount: Long = 0L,
    val updatedAt: Long = 0L
)

/**
 * Pure settlement breakdown for a completed Sawari ride with Admin-configurable Cash & Online wallet rules:
 * - On Cash rides: User pays Cash directly to Captain -> Admin-configured Cash deduction (FLAT ₹, %, or FLAT + %)
 *   is debited from Captain's wallet.
 * - On Online rides (QR / Razorpay / Sawari Wallet): Money goes directly to Sawari -> Admin-configured
 *   Online credit (% of fare, Fare - FLAT ₹, or Fare - FLAT ₹ - %) is credited into Captain's wallet.
 * - On Hybrid rides (Partial Wallet/Online + Cash + optional Promo): combines both rules atomically.
 */
data class RideSettlementBreakdown(
    val captainBaseEarningInr: Long,
    val platformFeeInr: Long,
    val discountInr: Long,
    val walletPaidInr: Long,
    val cashCollectedByCaptainInr: Long,
    val isPureWalletRide: Boolean,
    val isPureCashRide: Boolean,
    val walletEarningCreditInr: Long,
    val promoCreditInr: Long,
    val platformFeeDebitInr: Long,
    val captainNetWalletDeltaInr: Long,
    val onlinePaidInr: Long = 0L,
    val sawariRetainedInr: Long = platformFeeInr,
    val captainNetRideEarningInr: Long = captainBaseEarningInr
)

fun calculateRideSettlement(
    baseFareInr: Long,
    platformFeeInr: Long,
    discountInr: Long,
    walletPaidInr: Long,
    cashToCollectInr: Long,
    onlinePaidInr: Long = 0L,
    operationsSettings: OperationsSettings = OperationsSettings(platformFeeInr = platformFeeInr)
): RideSettlementBreakdown {
    val safeBase = baseFareInr.coerceAtLeast(0L)
    val safeFee = platformFeeInr.coerceAtLeast(0L)
    val safeDiscount = discountInr.coerceAtLeast(0L)
    val safeWalletPaid = walletPaidInr.coerceAtLeast(0L)
    val safeOnlinePaid = onlinePaidInr.coerceAtLeast(0L)
    val totalOnlineReceived = safeWalletPaid + safeOnlinePaid
    val safeCash = cashToCollectInr.coerceAtLeast(0L)

    val isPureOnline = totalOnlineReceived > 0L && safeCash == 0L
    val isPureCash = totalOnlineReceived == 0L && safeCash > 0L

    return when {
        isPureOnline -> {
            // User paid Online / QR / Wallet directly to Sawari -> credit Captain Wallet per Admin Online rule
            val captainCredit = operationsSettings.resolveOnlineRideCaptainCreditInr(
                onlinePaidAmountInr = totalOnlineReceived,
                fallbackPlatformFeeInr = safeFee
            )
            val sawariCut = (totalOnlineReceived - captainCredit).coerceAtLeast(0L)
            RideSettlementBreakdown(
                captainBaseEarningInr = safeBase,
                platformFeeInr = sawariCut,
                discountInr = safeDiscount,
                walletPaidInr = totalOnlineReceived,
                cashCollectedByCaptainInr = 0L,
                isPureWalletRide = true,
                isPureCashRide = false,
                walletEarningCreditInr = captainCredit,
                promoCreditInr = safeDiscount,
                platformFeeDebitInr = 0L,
                captainNetWalletDeltaInr = captainCredit + safeDiscount,
                onlinePaidInr = safeOnlinePaid,
                sawariRetainedInr = sawariCut,
                captainNetRideEarningInr = (captainCredit + safeDiscount).coerceAtLeast(0L)
            )
        }
        isPureCash -> {
            // User paid Cash directly to Captain -> deduct Admin-configured Cash commission/fee from Captain Wallet
            val cashDebit = operationsSettings.resolveCashRideWalletDebitInr(
                cashAmountInr = safeCash,
                fallbackPlatformFeeInr = safeFee
            )
            RideSettlementBreakdown(
                captainBaseEarningInr = safeBase,
                platformFeeInr = cashDebit,
                discountInr = safeDiscount,
                walletPaidInr = 0L,
                cashCollectedByCaptainInr = safeCash,
                isPureWalletRide = false,
                isPureCashRide = true,
                walletEarningCreditInr = 0L,
                promoCreditInr = safeDiscount,
                platformFeeDebitInr = cashDebit,
                captainNetWalletDeltaInr = safeDiscount - cashDebit,
                onlinePaidInr = 0L,
                sawariRetainedInr = cashDebit,
                captainNetRideEarningInr = (safeCash + safeDiscount - cashDebit).coerceAtLeast(0L)
            )
        }
        !operationsSettings.hasCustomSettlementRules -> {
            // Legacy Hybrid (Partial Wallet + Cash + optional Promo) with default platformFeeInr
            val netDelta = (totalOnlineReceived + safeDiscount) - safeFee
            RideSettlementBreakdown(
                captainBaseEarningInr = safeBase,
                platformFeeInr = safeFee,
                discountInr = safeDiscount,
                walletPaidInr = totalOnlineReceived,
                cashCollectedByCaptainInr = safeCash,
                isPureWalletRide = false,
                isPureCashRide = false,
                walletEarningCreditInr = totalOnlineReceived,
                promoCreditInr = safeDiscount,
                platformFeeDebitInr = safeFee,
                captainNetWalletDeltaInr = netDelta,
                onlinePaidInr = safeOnlinePaid,
                sawariRetainedInr = safeFee,
                captainNetRideEarningInr = (safeCash + totalOnlineReceived + safeDiscount - safeFee).coerceAtLeast(0L)
            )
        }
        else -> {
            // Custom Admin Rules Hybrid (Partial Online/Wallet + Partial Cash)
            val onlinePartCredit = operationsSettings.resolveOnlineRideCaptainCreditInr(
                onlinePaidAmountInr = totalOnlineReceived,
                fallbackPlatformFeeInr = 0L
            )
            val onlineRetained = (totalOnlineReceived - onlinePartCredit).coerceAtLeast(0L)
            val cashPartDebit = operationsSettings.resolveCashRideWalletDebitInr(
                cashAmountInr = safeCash,
                fallbackPlatformFeeInr = safeFee
            )
            val totalRetained = onlineRetained + cashPartDebit
            RideSettlementBreakdown(
                captainBaseEarningInr = safeBase,
                platformFeeInr = totalRetained,
                discountInr = safeDiscount,
                walletPaidInr = totalOnlineReceived,
                cashCollectedByCaptainInr = safeCash,
                isPureWalletRide = false,
                isPureCashRide = false,
                walletEarningCreditInr = onlinePartCredit,
                promoCreditInr = safeDiscount,
                platformFeeDebitInr = cashPartDebit,
                captainNetWalletDeltaInr = (onlinePartCredit + safeDiscount) - cashPartDebit,
                onlinePaidInr = safeOnlinePaid,
                sawariRetainedInr = totalRetained,
                captainNetRideEarningInr = (safeCash + onlinePartCredit + safeDiscount - cashPartDebit).coerceAtLeast(0L)
            )
        }
    }
}

/**
 * Returns true when an On-Duty Captain's wallet balance drops strictly below the configured
 * max negative limit (e.g., limit = -50 -> -50 stays online, -52 triggers Auto Off-Duty).
 */
fun shouldAutoOffDutyAfterSettlement(
    newCaptainWalletBalanceInr: Long,
    maxNegativeLimitInr: Long = DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
): Boolean {
    val normalizedLimit = if (maxNegativeLimitInr > 0L) -maxNegativeLimitInr else maxNegativeLimitInr
    return newCaptainWalletBalanceInr < normalizedLimit
}

fun formatSignedInr(amount: Long): String =
    if (amount < 0L) "-₹${kotlin.math.abs(amount)}" else "₹$amount"

// =====================================================================
// Admin-Controlled Local Banner Ads (Default Hidden)
// =====================================================================

const val BANNER_TARGET_USER = "USER_HOME"
const val BANNER_TARGET_CAPTAIN = "CAPTAIN_DASHBOARD"
const val BANNER_TARGET_BOTH = "BOTH"

@Keep
@IgnoreExtraProperties
data class BannerAd(
    val id: String = "",
    val title: String = "",
    val imageUrl: String = "",
    val imageBase64: String = "",
    val actionLink: String = "",
    val targetScreen: String = BANNER_TARGET_BOTH, // USER_HOME, CAPTAIN_DASHBOARD, BOTH
    val isActive: Boolean = false, // Default OFF / Hidden
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    val hasVisualAsset: Boolean
        get() = imageBase64.isNotBlank() || imageUrl.isNotBlank()

    fun matchesTargetScreen(screenTarget: String): Boolean {
        val normTarget = targetScreen.trim().uppercase()
        val normScreen = screenTarget.trim().uppercase()
        return normTarget == BANNER_TARGET_BOTH || normTarget == normScreen
    }
}

fun filterActiveBannerAdsForScreen(
    ads: List<BannerAd>,
    screenTarget: String
): List<BannerAd> = ads
    .filter { it.isActive && it.hasVisualAsset && it.matchesTargetScreen(screenTarget) }
    .sortedByDescending { it.updatedAt.takeIf { ts -> ts > 0L } ?: it.createdAt }

/**
 * Validates and normalizes an optional Banner Ad click action link into a safe launch URI string.
 * Supports:
 * - Phone numbers ("+91 9876543210", "9876543210", "tel:+919876543210") -> "tel:..."
 * - WhatsApp links ("wa.me/...", "https://wa.me/...", "https://api.whatsapp.com/...") -> "https://..."
 * - Standard web URLs ("https://...", "http://...", "www.example.com") -> "https://..."
 * Rejects unsafe schemes like javascript:, file:, content:, intent:.
 */
fun resolveSafeBannerActionUri(rawLink: String): String? {
    val trimmed = rawLink.trim()
    if (trimmed.isBlank()) return null
    val lower = trimmed.lowercase()

    // Reject dangerous URI schemes explicitly
    if (lower.startsWith("javascript:") ||
        lower.startsWith("file:") ||
        lower.startsWith("content:") ||
        lower.startsWith("data:") ||
        lower.startsWith("intent:")
    ) {
        return null
    }

    if (lower.startsWith("tel:")) {
        val digits = trimmed.substringAfter(":").filter { it.isDigit() || it == '+' }
        return if (digits.count { it.isDigit() } >= 6) "tel:$digits" else null
    }

    if (lower.startsWith("https://") || lower.startsWith("http://")) {
        return trimmed
    }

    if (lower.startsWith("wa.me/") || lower.startsWith("www.")) {
        return "https://$trimmed"
    }

    // Pure phone number fallback (e.g. "+91 98765 43210" or "9876543210")
    val phoneCandidate = trimmed.filter { it.isDigit() || it == '+' }
    val onlyAllowedPhoneChars = trimmed.all { it.isDigit() || it == '+' || it == ' ' || it == '-' || it == '(' || it == ')' }
    if (onlyAllowedPhoneChars && phoneCandidate.count { it.isDigit() } in 7..15) {
        return "tel:$phoneCandidate"
    }

    // Domain-like string (e.g. "bijnorshop.in")
    if (!trimmed.contains(" ") && trimmed.contains(".") && !trimmed.contains(":")) {
        return "https://$trimmed"
    }

    return null
}

/**
 * Pure split helper ensuring ONLY usable walletBalance (never lockedBonusBalance)
 * is deducted for a ride booking. Returns Pair(walletPaidAmount, cashToPay).
 */
fun calculateWalletPaymentSplit(
    payableFareInr: Long,
    usableWalletBalanceInr: Long,
    useWallet: Boolean
): Pair<Long, Long> {
    val safeFare = payableFareInr.coerceAtLeast(0L)
    val safeWallet = usableWalletBalanceInr.coerceAtLeast(0L)
    if (!useWallet || safeFare <= 0L || safeWallet <= 0L) {
        return 0L to safeFare
    }
    val walletPaid = minOf(safeWallet, safeFare)
    val cashRemaining = (safeFare - walletPaid).coerceAtLeast(0L)
    return walletPaid to cashRemaining
}

data class BonusAndMainWalletSplit(
    val bonusDeductedInr: Long,
    val mainDeductedInr: Long,
    val totalDeductedInr: Long,
    val remainingShortfallInr: Long
)

/**
 * Pure bonus-first deduction split for both:
 * - Captain Duty Pass purchases (uses non-withdrawable Bonus Wallet first, then Main Captain Wallet)
 * - Passenger Ride Booking payments (uses non-withdrawable Bonus Wallet first, then Main Sawari Wallet)
 * Guarantees bonusDeductedInr never exceeds bonusWalletBalanceInr (Bonus Wallet never goes negative).
 */
fun calculateBonusAndMainWalletDeduction(
    amountToDeductInr: Long,
    bonusWalletBalanceInr: Long,
    mainWalletBalanceInr: Long
): BonusAndMainWalletSplit {
    val safeAmount = amountToDeductInr.coerceAtLeast(0L)
    val safeBonus = bonusWalletBalanceInr.coerceAtLeast(0L)
    val safeMain = mainWalletBalanceInr.coerceAtLeast(0L)
    val bonusUsed = minOf(safeAmount, safeBonus)
    val remainingAfterBonus = (safeAmount - bonusUsed).coerceAtLeast(0L)
    val mainUsed = minOf(remainingAfterBonus, safeMain)
    val totalUsed = bonusUsed + mainUsed
    val shortfall = (safeAmount - totalUsed).coerceAtLeast(0L)
    return BonusAndMainWalletSplit(
        bonusDeductedInr = bonusUsed,
        mainDeductedInr = mainUsed,
        totalDeductedInr = totalUsed,
        remainingShortfallInr = shortfall
    )
}

data class OtpWalletDeductionPlan(
    val shouldDeductNow: Boolean,
    val walletPaidAmountInr: Long,
    val cashToPayInr: Long,
    val walletDeductedAfterOtp: Boolean
)

/**
 * Pure helper invoked when Captain verifies the 4-digit ride start OTP.
 * - New deferred-wallet rides (walletDeducted=false, useWallet=true or planned walletPaidAmount>0):
 *   deducts min(liveUsableWalletBalanceInr, updatedFinalFareInr) right when OTP is verified.
 * - Legacy pre-deducted rides (walletDeducted=true): never double-deducts; preserves already-paid wallet amount.
 * - Cash-only rides: deducts ₹0 and keeps full updatedFinalFareInr as cashToPayInr.
 */
fun resolveOtpWalletDeduction(
    updatedFinalFareInr: Long,
    plannedWalletPaidAmountInr: Long,
    useWallet: Boolean,
    alreadyDeducted: Boolean,
    liveUsableWalletBalanceInr: Long
): OtpWalletDeductionPlan {
    val safeFare = updatedFinalFareInr.coerceAtLeast(0L)
    val safePlanned = plannedWalletPaidAmountInr.coerceAtLeast(0L)
    if (alreadyDeducted) {
        val cashRemaining = (safeFare - safePlanned).coerceAtLeast(0L)
        return OtpWalletDeductionPlan(
            shouldDeductNow = false,
            walletPaidAmountInr = safePlanned,
            cashToPayInr = cashRemaining,
            walletDeductedAfterOtp = safePlanned > 0L
        )
    }
    val wantsWallet = useWallet || safePlanned > 0L
    if (!wantsWallet || safeFare <= 0L) {
        return OtpWalletDeductionPlan(
            shouldDeductNow = false,
            walletPaidAmountInr = 0L,
            cashToPayInr = safeFare,
            walletDeductedAfterOtp = false
        )
    }
    val (deductedNow, cashRemaining) = calculateWalletPaymentSplit(
        payableFareInr = safeFare,
        usableWalletBalanceInr = liveUsableWalletBalanceInr,
        useWallet = true
    )
    return OtpWalletDeductionPlan(
        shouldDeductNow = deductedNow > 0L,
        walletPaidAmountInr = deductedNow,
        cashToPayInr = cashRemaining,
        walletDeductedAfterOtp = deductedNow > 0L
    )
}

/**
 * Returns the exact wallet refund amount on pre-OTP cancellation.
 * Only legacy/already-deducted rides (walletDeducted=true && !walletRefunded) require a refund;
 * deferred-wallet rides cancelled before OTP never deducted balance, so refund is strictly ₹0
 * (avoiding unnecessary debit/refund entries in Wallet Transaction History).
 */
fun resolvePreOtpCancelWalletRefundInr(
    walletPaidAmountInr: Long,
    walletDeducted: Boolean,
    walletRefunded: Boolean
): Long = if (walletDeducted && !walletRefunded && walletPaidAmountInr > 0L) {
    walletPaidAmountInr
} else {
    0L
}

@Keep
@IgnoreExtraProperties
data class RideChatMessage(
    val id: String = "",
    val senderRole: String = "", // USER or CAPTAIN
    val senderName: String = "",
    val text: String = "",
    val createdAt: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class SupportComplaint(
    val id: String = "",
    val ticketNumber: String = "",
    val status: String = "open", // open or resolved
    val closingNote: String = "",
    // Ride Record Snapshot
    val rideId: String = "",
    val rideDate: Long = 0L,
    val pickupAddress: String = "",
    val dropAddress: String = "",
    val totalFare: Long = 0L,
    val finalPaidFare: Long = 0L,
    val promoCodeUsed: String = "",
    val paymentMethod: String = "",
    // Captain Full Record Snapshot
    val captainUid: String = "",
    val captainName: String = "",
    val captainPhone: String = "",
    val vehicleNumber: String = "",
    val vehicleModel: String = "",
    // User Full Record Snapshot
    val userUid: String = "",
    val userName: String = "",
    val userPhone: String = "",
    // Reporter Info
    val reporterUid: String = "",
    val reporterRole: String = "user", // "user" or "captain"
    val accusedUid: String = "",
    // Complaint Details
    val reason: String = "",
    val description: String = "",
    val proofImageBase64: String = "",
    // Unread Alerts
    val unreadForUser: Int = 0,
    val unreadForCaptain: Int = 0,
    val unreadForAdminFromUser: Int = 0,
    val unreadForAdminFromCaptain: Int = 0,
    val lastMessagePreview: String = "",
    val actionByName: String = "",
    val actionById: String = "",
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
    val resolvedAt: Long = 0L
) {
    val isOpen: Boolean get() = !status.equals("resolved", ignoreCase = true)
    val totalAdminUnread: Int get() = (unreadForAdminFromUser + unreadForAdminFromCaptain).coerceAtLeast(0)
}

@Keep
@IgnoreExtraProperties
data class SupportChatMessage(
    val id: String = "",
    val senderUid: String = "",
    val senderRole: String = "", // "user", "captain", "admin"
    val senderName: String = "",
    val text: String = "",
    val imageBase64: String = "",
    val createdAt: Long = 0L
)

sealed interface CreateComplaintResult {
    data class Created(val complaint: SupportComplaint) : CreateComplaintResult
    data class ExistingOpenTicket(val complaint: SupportComplaint) : CreateComplaintResult
}

data class RideCompletionOutcome(
    val ride: SawariRide,
    val promoCreditedInr: Long = 0L,
    val walletCreditedInr: Long = 0L,
    val cashToCollectInr: Long = ride.effectiveCashToPayInr,
    val platformFeeAdjustedInr: Long = ride.platformFeeInr,
    val sawariRetainedInr: Long = platformFeeAdjustedInr,
    val captainEarningInr: Long = ride.effectiveCaptainEarningInr,
    val captainNetRideEarningInr: Long = ride.netSettledCaptainEarningInr,
    val isOnlineSettled: Boolean = ride.isOnlinePaidRide,
    val paymentMethodLabel: String = ride.paymentMethodDisplayLabel,
    val autoOffDutyTriggered: Boolean = false,
    val newCaptainWalletBalance: Long = 0L,
    val maxNegativeLimitInr: Long = DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR,
    val emergencyEnded: Boolean = ride.emergencyEnded,
    val challengeRewardGranted: Boolean = false,
    val challengeProgressText: String = ""
)

sealed interface CaptainLookupResult {
    data class Approved(val captain: SawariCaptain) : CaptainLookupResult
    data class KycApplication(val kyc: KycRequest) : CaptainLookupResult
    data object NotFound : CaptainLookupResult
}

sealed interface DirectLoginLookupResult {
    data class UserAccount(val user: SawariUser) : DirectLoginLookupResult
    data class CaptainApproved(val captain: SawariCaptain) : DirectLoginLookupResult
    data class CaptainKycApplication(val kyc: KycRequest) : DirectLoginLookupResult
    data object WrongPortalUseUser : DirectLoginLookupResult
    data object WrongPortalUseCaptain : DirectLoginLookupResult
    data object NotRegistered : DirectLoginLookupResult
}

/**
 * Resolves the target account for direct phone-number login without OTP while strictly
 * enforcing that the registered account type matches the active login portal.
 * - On the User portal ([preferCaptain] = false): only a User account may log in; if the
 *   number belongs only to a Captain, returns [DirectLoginLookupResult.WrongPortalUseCaptain].
 * - On the Captain portal ([preferCaptain] = true): only a Captain account (approved or KYC)
 *   may log in; if the number belongs only to a User, returns [DirectLoginLookupResult.WrongPortalUseUser].
 */
fun resolveDirectLoginAccount(
    user: SawariUser?,
    captain: SawariCaptain?,
    kyc: KycRequest?,
    preferCaptain: Boolean
): DirectLoginLookupResult {
    val captainResult: DirectLoginLookupResult? = when {
        captain != null -> DirectLoginLookupResult.CaptainApproved(captain)
        kyc != null -> DirectLoginLookupResult.CaptainKycApplication(kyc)
        else -> null
    }
    val userResult: DirectLoginLookupResult? = user?.let { DirectLoginLookupResult.UserAccount(it) }
    return if (preferCaptain) {
        when {
            captainResult != null -> captainResult
            userResult != null -> DirectLoginLookupResult.WrongPortalUseUser
            else -> DirectLoginLookupResult.NotRegistered
        }
    } else {
        when {
            userResult != null -> userResult
            captainResult != null -> DirectLoginLookupResult.WrongPortalUseCaptain
            else -> DirectLoginLookupResult.NotRegistered
        }
    }
}

data class BijnorLocation(
    val displayName: String,
    val lat: Double,
    val lng: Double
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

// ---------- Favorites Locations ----------

const val FAV_TAG_HOME = "HOME"
const val FAV_TAG_WORK = "WORK"
const val FAV_TAG_OTHER = "OTHER"

@Keep
@IgnoreExtraProperties
data class FavoriteLocation(
    val id: String = "",
    val label: String = "",
    val address: String = "",
    val lat: Double = 29.3724,
    val lng: Double = 78.3700,
    val tag: String = FAV_TAG_OTHER,
    val createdAt: Long = 0L
) {
    val normalizedTag: String
        get() = when (tag.trim().uppercase()) {
            FAV_TAG_HOME -> FAV_TAG_HOME
            FAV_TAG_WORK -> FAV_TAG_WORK
            else -> FAV_TAG_OTHER
        }
}

// ---------- Strict On-Duty Challenge Acceptance Guard ----------

fun canCaptainAcceptChallenge(captainOnlineActive: Boolean): Boolean = captainOnlineActive

fun clampPassengerTipInr(tipInr: Long): Long = tipInr.coerceIn(0L, MAX_PASSENGER_TIP_INR)

// ---------- Auto-Dispatch Radius & Nearest Captain Ranking ----------

fun distanceKmBetween(
    lat1: Double,
    lng1: Double,
    lat2: Double,
    lng2: Double
): Double {
    val earthRadiusKm = 6371.0
    val dLat = Math.toRadians(lat2 - lat1)
    val dLng = Math.toRadians(lng2 - lng1)
    val a = kotlin.math.sin(dLat / 2.0) * kotlin.math.sin(dLat / 2.0) +
        kotlin.math.cos(Math.toRadians(lat1)) * kotlin.math.cos(Math.toRadians(lat2)) *
        kotlin.math.sin(dLng / 2.0) * kotlin.math.sin(dLng / 2.0)
    val c = 2.0 * kotlin.math.atan2(kotlin.math.sqrt(a), kotlin.math.sqrt((1.0 - a).coerceAtLeast(0.0)))
    return earthRadiusKm * c
}

fun isCaptainWithinDispatchRadius(
    captainLat: Double,
    captainLng: Double,
    pickupLat: Double,
    pickupLng: Double,
    radiusKm: Double
): Boolean {
    val effectiveRadius = radiusKm.coerceIn(MIN_AUTO_DISPATCH_RADIUS_KM, MAX_AUTO_DISPATCH_RADIUS_KM)
    return distanceKmBetween(captainLat, captainLng, pickupLat, pickupLng) <= effectiveRadius
}

/**
 * Filters open dispatch requests for a specific Captain by vehicle match, rejection status,
 * AND configurable auto-dispatch radius, returning eligible requests paired with their
 * distance-to-pickup (km) sorted nearest-first.
 */
fun filterAndRankDispatchesForCaptain(
    requests: List<DispatchRequest>,
    captain: SawariCaptain,
    configuredRadiusKm: Double = DEFAULT_AUTO_DISPATCH_RADIUS_KM
): List<Pair<DispatchRequest, Double>> {
    val globalRadius = configuredRadiusKm.coerceIn(MIN_AUTO_DISPATCH_RADIUS_KM, MAX_AUTO_DISPATCH_RADIUS_KM)
    return requests.mapNotNull { req ->
        if (!req.vehicleType.equals(captain.vehicleType, ignoreCase = true)) return@mapNotNull null
        if (req.claimedBy.isNotBlank()) return@mapNotNull null
        if (captain.userId in req.rejectedBy) return@mapNotNull null
        val distKm = distanceKmBetween(captain.lat, captain.lng, req.pickupLat, req.pickupLng)
        if (distKm <= globalRadius) {
            req to distKm
        } else {
            null
        }
    }.sortedBy { it.second }
}

const val CAPTAIN_STAY_IN_PICKUP_RADIUS_KM = 3.0
const val CAPTAIN_STAY_IN_DROP_RADIUS_KM = 5.0
const val CAPTAIN_GO_TO_ARRIVAL_RADIUS_KM = 3.5

/**
 * Applies Captain queue filters ("Stay In" local radius & "Go To" target direction) on top of
 * standard vehicle/radius eligibility, keeping higher-boosted & closer orders prioritized.
 */
fun filterCaptainDispatchesWithGoToStayIn(
    requests: List<DispatchRequest>,
    captain: SawariCaptain,
    configuredRadiusKm: Double = DEFAULT_AUTO_DISPATCH_RADIUS_KM,
    stayInLocalOnly: Boolean = false,
    goToTarget: BijnorLocation? = null
): List<Pair<DispatchRequest, Double>> {
    val base = filterAndRankDispatchesForCaptain(requests, captain, configuredRadiusKm)
    val stayFiltered = if (stayInLocalOnly) {
        base.filter { (req, pickupDistKm) ->
            val dropFromCaptainKm = distanceKmBetween(captain.lat, captain.lng, req.dropLat, req.dropLng)
            pickupDistKm <= CAPTAIN_STAY_IN_PICKUP_RADIUS_KM &&
                dropFromCaptainKm <= CAPTAIN_STAY_IN_DROP_RADIUS_KM
        }
    } else {
        base
    }
    if (goToTarget == null) {
        return stayFiltered.sortedWith(
            compareBy<Pair<DispatchRequest, Double>> { it.second }
                .thenByDescending { it.first.extraTipInr }
        )
    }
    val directed = stayFiltered.filter { (req, _) ->
        val pickupToTarget = distanceKmBetween(req.pickupLat, req.pickupLng, goToTarget.lat, goToTarget.lng)
        val dropToTarget = distanceKmBetween(req.dropLat, req.dropLng, goToTarget.lat, goToTarget.lng)
        dropToTarget <= CAPTAIN_GO_TO_ARRIVAL_RADIUS_KM || dropToTarget < pickupToTarget
    }
    return directed.sortedWith(
        compareBy<Pair<DispatchRequest, Double>> { (req, _) ->
            distanceKmBetween(req.dropLat, req.dropLng, goToTarget.lat, goToTarget.lng)
        }.thenBy { it.second }
            .thenByDescending { it.first.extraTipInr }
    )
}

data class DispatchExtraTipAmounts(
    val extraTipInr: Long,
    val originalFareInr: Long,
    val payableFareInr: Long,
    val captainEarningInr: Long,
    val walletPaidAmount: Long,
    val cashToPay: Long
)

fun computeDispatchAmountsWithExtraTip(
    baseRideFareInr: Long,
    platformFeeInr: Long,
    discountInr: Long,
    extraTipInr: Long,
    usableWalletBalanceInr: Long = 0L,
    useWallet: Boolean = false
): DispatchExtraTipAmounts {
    val safeBase = baseRideFareInr.coerceAtLeast(0L)
    val safePlatform = platformFeeInr.coerceAtLeast(0L)
    val safeDiscount = discountInr.coerceIn(0L, safeBase)
    val safeExtra = clampPassengerTipInr(extraTipInr)
    val originalTotal = safeBase + safePlatform + safeExtra
    val payable = (safeBase - safeDiscount).coerceAtLeast(0L) + safePlatform + safeExtra
    val captainEarning = safeBase + safeExtra
    val (walletPaid, cashDue) = calculateWalletPaymentSplit(
        payableFareInr = payable,
        usableWalletBalanceInr = usableWalletBalanceInr.coerceAtLeast(0L),
        useWallet = useWallet
    )
    return DispatchExtraTipAmounts(
        extraTipInr = safeExtra,
        originalFareInr = originalTotal,
        payableFareInr = payable,
        captainEarningInr = captainEarning,
        walletPaidAmount = walletPaid,
        cashToPay = cashDue
    )
}

fun splitLocationTitleAndAddress(sanitizedLabel: String): Pair<String, String> {
    val clean = sanitizedLabel.trim()
    if (clean.isBlank()) return "Bijnor Location" to "Bijnor District"
    val separatorIdx = clean.indexOfFirst { it == ',' || it == '•' }
    if (separatorIdx in 1 until clean.length - 1) {
        val title = clean.substring(0, separatorIdx).trim()
        val subtitle = clean.substring(separatorIdx + 1).trim().trimStart(',', '•', '-').trim()
        if (title.isNotBlank() && subtitle.isNotBlank()) {
            return title to subtitle
        }
    }
    return clean to "Bijnor District"
}

// ---------- Captain Analytics & 3-Day History ----------

enum class AnalyticsPeriod(
    val ridesTarget: Int,
    val earningsTargetInr: Long
) {
    DAILY(ridesTarget = 10, earningsTargetInr = 800L),
    WEEKLY(ridesTarget = 60, earningsTargetInr = 5000L),
    MONTHLY(ridesTarget = 240, earningsTargetInr = 20000L),
    ALL_TIME(ridesTarget = 500, earningsTargetInr = 50000L)
}

data class CaptainPerformanceSnapshot(
    val period: AnalyticsPeriod,
    val completedRides: Int,
    val ridesTarget: Int,
    val totalEarningsInr: Long,
    val earningsTargetInr: Long,
    val tipsInr: Long,
    val totalDistanceKm: Double
) {
    val ridesProgress: Float
        get() = (completedRides.toFloat() / ridesTarget.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)

    val earningsProgress: Float
        get() = (totalEarningsInr.toFloat() / earningsTargetInr.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    val avgEarningPerRideInr: Long
        get() = if (completedRides > 0) totalEarningsInr / completedRides else 0L
}

const val CAPTAIN_HISTORY_WINDOW_DAYS = 3L
const val MILLIS_PER_DAY = 86_400_000L

fun computeCaptainPerformanceMetrics(
    rides: List<SawariRide>,
    nowMillis: Long = System.currentTimeMillis()
): Map<AnalyticsPeriod, CaptainPerformanceSnapshot> {
    val completed = rides.filter {
        it.status.equals(RideStatus.COMPLETED.wireValue, ignoreCase = true)
    }

    fun rideTimestamp(r: SawariRide): Long =
        if (r.updatedAt > 0L) r.updatedAt else r.createdAt

    val dayStart = nowMillis - MILLIS_PER_DAY
    val weekStart = nowMillis - (7L * MILLIS_PER_DAY)
    val monthStart = nowMillis - (30L * MILLIS_PER_DAY)

    fun buildSnapshot(period: AnalyticsPeriod, subset: List<SawariRide>): CaptainPerformanceSnapshot {
        val tips = subset.sumOf { it.tipInr.coerceAtLeast(0L) }
        val earnings = subset.sumOf { it.effectiveCaptainTotalWithTipInr }
        val dist = subset.sumOf { it.distanceKm.coerceAtLeast(0.0) }
        return CaptainPerformanceSnapshot(
            period = period,
            completedRides = subset.size,
            ridesTarget = period.ridesTarget,
            totalEarningsInr = earnings,
            earningsTargetInr = period.earningsTargetInr,
            tipsInr = tips,
            totalDistanceKm = dist
        )
    }

    return mapOf(
        AnalyticsPeriod.DAILY to buildSnapshot(
            AnalyticsPeriod.DAILY,
            completed.filter { rideTimestamp(it) >= dayStart }
        ),
        AnalyticsPeriod.WEEKLY to buildSnapshot(
            AnalyticsPeriod.WEEKLY,
            completed.filter { rideTimestamp(it) >= weekStart }
        ),
        AnalyticsPeriod.MONTHLY to buildSnapshot(
            AnalyticsPeriod.MONTHLY,
            completed.filter { rideTimestamp(it) >= monthStart }
        ),
        AnalyticsPeriod.ALL_TIME to buildSnapshot(
            AnalyticsPeriod.ALL_TIME,
            completed
        )
    )
}

/**
 * Strictly returns Captain rides from the last 3 days (72 hours), sorted newest-first.
 */
fun filterCaptainRidesLastThreeDays(
    rides: List<SawariRide>,
    nowMillis: Long = System.currentTimeMillis()
): List<SawariRide> {
    val cutoff = nowMillis - (CAPTAIN_HISTORY_WINDOW_DAYS * MILLIS_PER_DAY)
    return rides
        .filter { ride ->
            val ts = if (ride.updatedAt > 0L) ride.updatedAt else ride.createdAt
            ts >= cutoff
        }
        .sortedByDescending { if (it.updatedAt > 0L) it.updatedAt else it.createdAt }
}

data class AccountDeletionReasonOption(
    val code: String,
    val labelEn: String,
    val labelHi: String
)

val ACCOUNT_DELETION_REASON_OPTIONS: List<AccountDeletionReasonOption> = listOf(
    AccountDeletionReasonOption("not_using", "Not using the app anymore", "ऐप का उपयोग नहीं कर रहा हूँ"),
    AccountDeletionReasonOption("switching_app", "Switching to another app", "किसी अन्य ऐप पर जा रहा हूँ"),
    AccountDeletionReasonOption("privacy_concerns", "Privacy or data concerns", "प्राइवेसी या डेटा की चिंता"),
    AccountDeletionReasonOption("too_many_notifications", "Too many notifications or calls", "बहुत ज़्यादा नोटिफिकेशन या कॉल"),
    AccountDeletionReasonOption("app_issues", "Technical issues or bad experience", "ऐप में समस्या या खराब अनुभव"),
    AccountDeletionReasonOption("other", "Other reason", "अन्य कारण")
)

fun accountDeletionRequestKey(role: String, uid: String): String {
    val normalizedRole = role.trim().lowercase().let { if (it == "captain") "captain" else "user" }
    val cleanUid = uid.trim().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(64)
    return "${normalizedRole}_$cleanUid"
}

@Keep
@IgnoreExtraProperties
data class AccountDeletionRequest(
    val id: String = "",
    val accountRole: String = "USER",
    val uid: String = "",
    val name: String = "",
    val phone: String = "",
    val vehicleType: String = "",
    val vehicleNumber: String = "",
    val walletBalance: Long = 0L,
    val bonusWalletBalance: Long = 0L,
    val reasonCode: String = "",
    val reasonText: String = "",
    val customDetails: String = "",
    val status: String = "pending",
    val requestedAt: Long = 0L,
    val processedAt: Long = 0L,
    val processedBy: String = "",
    val adminNote: String = ""
)
