package Sawari.com.data

import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.AccountDeletionRequest
import Sawari.com.model.ActiveCaptain
import Sawari.com.model.accountDeletionRequestKey
import Sawari.com.model.BookingCategory
import Sawari.com.model.CaptainDutyPassEntry
import Sawari.com.model.CaptainLookupResult
import Sawari.com.model.DirectLoginLookupResult
import Sawari.com.model.DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
import Sawari.com.model.DEFAULT_PLATFORM_FEE_INR
import Sawari.com.model.DispatchRequest
import Sawari.com.model.DutyPassEntryStatus
import Sawari.com.model.DutyPassPlan
import Sawari.com.model.DutyPassPurchaseResult
import Sawari.com.model.DutyPassRequest
import Sawari.com.model.DutySelfieLog
import Sawari.com.model.FareSettings
import Sawari.com.model.KycRequest
import Sawari.com.model.KycStatus
import Sawari.com.model.OperationsSettings
import Sawari.com.model.REFERRAL_EXPIRY_WINDOW_MS
import Sawari.com.model.REFERRAL_ROLE_CAPTAIN
import Sawari.com.model.REFERRAL_ROLE_USER
import Sawari.com.model.REFERRAL_STATUS_FAILED
import Sawari.com.model.REFERRAL_STATUS_PENDING
import Sawari.com.model.REFERRAL_STATUS_REWARDED
import Sawari.com.model.ReferralRecord
import Sawari.com.model.isReferralEligibleForFirstRideBonus
import Sawari.com.model.RideChallenge
import Sawari.com.model.RideCompletionOutcome
import Sawari.com.model.RideStatus
import Sawari.com.model.SPIN_FREE_DAILY_QUOTA
import Sawari.com.model.SPIN_PAID_COST_INR
import Sawari.com.model.SPIN_RESET_WINDOW_MS
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariRide
import Sawari.com.model.SawariUser
import Sawari.com.model.SpinDeductionOutcome
import Sawari.com.model.SpinWheelSegment
import Sawari.com.model.SuspensionHistoryEntry
import Sawari.com.model.UserNotificationItem
import Sawari.com.model.UserPromo
import Sawari.com.model.UserSpinState
import Sawari.com.model.UserWalletTransaction
import Sawari.com.model.VEHICLE_SUBTYPE_LOW_SPEED_EV
import Sawari.com.model.clampPassengerTipInr
import Sawari.com.model.VEHICLE_SUBTYPE_STANDARD
import Sawari.com.model.VehicleType
import Sawari.com.model.NOTIFICATION_CHANNEL_OTP
import Sawari.com.model.RIDE_OTP_NOTIFICATION_TITLE
import Sawari.com.model.calculateBonusAndMainWalletDeduction
import Sawari.com.model.calculateRideSettlement
import Sawari.com.model.calculateWalletPaymentSplit
import Sawari.com.model.formatRideOtpNotificationBody
import Sawari.com.model.formatSignedInr
import Sawari.com.model.generateFourDigitOtp
import Sawari.com.model.normalizeReferralCode
import Sawari.com.model.planDutyPassPurchase
import Sawari.com.model.resolveDirectLoginAccount
import Sawari.com.model.resolveOtpWalletDeduction
import Sawari.com.model.resolvePreOtpCancelWalletRefundInr
import Sawari.com.model.selectWeightedSpinSegment
import Sawari.com.model.shouldAutoOffDutyAfterSettlement
import Sawari.com.model.sortQueuedDutyPassesFifo
import Sawari.com.model.validateApplyReferralCode
import Sawari.com.model.validateCaptainKycSubmission
import Sawari.com.model.validateFourDigitPickupOtp
import Sawari.com.util.AuthOtpQueueHelper
import Sawari.com.util.AuthOtpValidationResult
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
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private const val SAWARI_RTDB_URL = "https://sawari-d41ac-default-rtdb.firebaseio.com"

class SawariRepository(
    private val rtdb: FirebaseDatabase = FirebaseDatabase.getInstance(SAWARI_RTDB_URL)
) {
    private val rootRef: DatabaseReference get() = rtdb.reference

    init {
        runCatching { rtdb.goOnline() }
    }

    /**
     * Atomically claims a unique key in Firebase RTDB (such as a Razorpay payment ID or UTR)
     * via `runTransaction`. Aborts if already present so replay attacks or double-taps cannot
     * credit wallets or redeem proofs twice.
     */
    private suspend fun claimUniqueKeyAtomically(
        ref: DatabaseReference,
        payload: Map<String, Any>,
        alreadyExistsMessage: String
    ) {
        withTimeout(12_000L) {
            suspendCancellableCoroutine<Unit> { cont ->
                ref.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        if (currentData.value != null) {
                            return Transaction.abort()
                        }
                        currentData.value = payload
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(
                        error: DatabaseError?,
                        committed: Boolean,
                        currentData: DataSnapshot?
                    ) {
                        if (!cont.isActive) return
                        when {
                            error != null -> cont.resumeWithException(error.toException())
                            !committed -> cont.resumeWithException(IllegalStateException(alreadyExistsMessage))
                            else -> cont.resume(Unit)
                        }
                    }
                })
            }
        }
    }

    private suspend fun fetchSnapshotOnce(ref: com.google.firebase.database.Query): DataSnapshot =
        withTimeout(10_000L) {
            suspendCancellableCoroutine { cont ->
                val listener = object : ValueEventListener {
                    override fun onDataChange(snapshot: DataSnapshot) {
                        if (cont.isActive) cont.resume(snapshot)
                    }

                    override fun onCancelled(error: DatabaseError) {
                        if (cont.isActive) cont.resumeWithException(error.toException())
                    }
                }
                ref.addListenerForSingleValueEvent(listener)
                cont.invokeOnCancellation { ref.removeEventListener(listener) }
            }
        }

    suspend fun saveUserFcmToken(userId: String, token: String): Result<Unit> {
        if (userId.isBlank() || token.isBlank()) return Result.success(Unit)
        return try {
            rtdb.getReference("users").child(userId).updateChildren(
                mapOf(
                    "fcmToken" to token,
                    "fcmUpdatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveCaptainFcmToken(captainId: String, token: String): Result<Unit> {
        if (captainId.isBlank() || token.isBlank()) return Result.success(Unit)
        return try {
            rtdb.getReference("captains").child(captainId).updateChildren(
                mapOf(
                    "fcmToken" to token,
                    "fcmUpdatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun buildPushEventMap(
        type: String,
        title: String,
        body: String,
        channelId: String,
        rideId: String = "",
        dispatchId: String = "",
        targetFcmToken: String = "",
        priority: String = "normal",
        otp: String = "",
        orderId: String = ""
    ): Map<String, Any> = buildMap {
        put("type", type)
        put("title", title)
        put("body", body)
        put("channelId", channelId)
        put("rideId", rideId)
        put("dispatchId", dispatchId)
        put("priority", priority)
        if (targetFcmToken.isNotBlank()) put("targetFcmToken", targetFcmToken)
        if (otp.isNotBlank()) put("otp", otp)
        if (orderId.isNotBlank()) put("orderId", orderId)
        put("createdAt", ServerValue.TIMESTAMP)
    }

    // ---- SAFE SNAPSHOT PARSERS ----

    private fun DataSnapshot.str(key: String, default: String = ""): String {
        val v = child(key).value ?: return default
        return v.toString()
    }

    private fun DataSnapshot.lng(key: String, default: Long = 0L): Long {
        return when (val v = child(key).value) {
            is Long -> v
            is Int -> v.toLong()
            is Double -> v.toLong()
            is String -> v.toLongOrNull() ?: default
            else -> default
        }
    }

    private fun DataSnapshot.dbl(key: String, default: Double = 0.0): Double {
        return when (val v = child(key).value) {
            is Double -> v
            is Long -> v.toDouble()
            is Int -> v.toDouble()
            is String -> v.toDoubleOrNull() ?: default
            else -> default
        }
    }

    private fun DataSnapshot.bool(key: String, default: Boolean = false): Boolean {
        return when (val v = child(key).value) {
            is Boolean -> v
            is String -> v.equals("true", ignoreCase = true)
            else -> default
        }
    }

    private fun DataSnapshot.toSuspensionHistory(): List<SuspensionHistoryEntry> {
        val node = child("suspensionHistory")
        if (!node.exists()) return emptyList()
        return node.children.mapNotNull { ch ->
            if (!ch.exists()) return@mapNotNull null
            SuspensionHistoryEntry(
                id = ch.key.orEmpty(),
                reason = ch.str("reason"),
                suspendedAt = ch.lng("suspendedAt", 0L),
                unsuspendedAt = ch.lng("unsuspendedAt", 0L),
                suspendedBy = ch.str("suspendedBy", "Owener"),
                actionByName = ch.str("actionByName"),
                actionById = ch.str("actionById")
            )
        }.sortedByDescending { it.suspendedAt }
    }

    private fun DataSnapshot.toSawariUser(): SawariUser? {
        if (!exists()) return null
        val uid = str("userId").ifBlank { key.orEmpty() }
        val rawStatus = str("status", "active")
        val suspendedFlag = bool("isSuspended", false) || rawStatus.equals("blocked", ignoreCase = true) || rawStatus.equals("suspended", ignoreCase = true)
        val exactWallet = (Math.round(dbl("walletBalance", 0.0).coerceAtLeast(0.0) * 100.0) / 100.0)
        val wholeWallet = kotlin.math.floor(exactWallet + 1e-6).toLong().coerceAtLeast(0L)
        val exactBonusWallet = (Math.round(dbl("bonusWalletBalance", 0.0).coerceAtLeast(0.0) * 100.0) / 100.0)
        val wholeBonusWallet = kotlin.math.floor(exactBonusWallet + 1e-6).toLong().coerceAtLeast(0L)
        return SawariUser(
            id = key.orEmpty(),
            userId = uid,
            name = str("name"),
            phone = str("phone").ifBlank { uid },
            totalRides = lng("totalRides", 0L),
            walletBalance = wholeWallet,
            walletBalanceExact = exactWallet,
            bonusWalletBalance = wholeBonusWallet,
            bonusWalletBalanceExact = exactBonusWallet,
            lockedBonusBalance = lng("lockedBonusBalance", 0L).coerceAtLeast(0L),
            lockedBonusExpiresAt = lng("lockedBonusExpiresAt", 0L).coerceAtLeast(0L),
            hasCompletedFirstRide = bool("hasCompletedFirstRide", false),
            referredByUid = str("referredByUid"),
            referralBonusRewarded = bool("referralBonusRewarded", false),
            status = rawStatus,
            isSuspended = suspendedFlag,
            suspendReason = str("suspendReason"),
            suspendedAt = lng("suspendedAt", 0L),
            suspendCount = lng("suspendCount", 0L).toInt().coerceAtLeast(0),
            suspensionHistory = toSuspensionHistory(),
            fcmToken = str("fcmToken"),
            trustedDeviceId = str("trustedDeviceId"),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    private fun DataSnapshot.toUserWalletTransaction(): UserWalletTransaction? {
        if (!exists()) return null
        val exactAmt = (Math.round(dbl("amount", 0.0).coerceAtLeast(0.0) * 100.0) / 100.0)
        return UserWalletTransaction(
            id = key.orEmpty(),
            type = str("type", "ADMIN_CREDIT"),
            title = str("title"),
            direction = str("direction", "CREDIT"),
            amount = Math.round(exactAmt).coerceAtLeast(0L),
            exactAmount = exactAmt,
            description = str("description"),
            referenceId = str("referenceId"),
            createdAt = lng("createdAt", 0L)
        )
    }

    private fun DataSnapshot.toUserSpinState(): UserSpinState {
        if (!exists()) return UserSpinState()
        return UserSpinState(
            freeSpinsUsedInWindow = lng("freeSpinsUsedInWindow", 0L).toInt().coerceIn(0, SPIN_FREE_DAILY_QUOTA),
            windowStartAt = lng("windowStartAt", 0L).coerceAtLeast(0L),
            totalSpins = lng("totalSpins", 0L).coerceAtLeast(0L),
            totalWonInr = (Math.round(dbl("totalWonInr", 0.0).coerceAtLeast(0.0) * 100.0) / 100.0),
            lastSpinAt = lng("lastSpinAt", 0L).coerceAtLeast(0L)
        )
    }

    private fun DataSnapshot.toUserNotificationItem(): UserNotificationItem? {
        if (!exists()) return null
        return UserNotificationItem(
            id = key.orEmpty(),
            type = str("type", "general"),
            title = str("title"),
            body = str("body"),
            rideId = str("rideId"),
            createdAt = lng("createdAt", 0L),
            isRead = bool("isRead", false),
            isDismissed = bool("isDismissed", false)
        )
    }

    private fun DataSnapshot.toSawariCaptain(): SawariCaptain? {
        if (!exists()) return null
        val uid = str("userId").ifBlank { key.orEmpty() }
        val rawStatus = str("status", "active")
        val suspendedFlag = bool("isSuspended", false) || rawStatus.equals("blocked", ignoreCase = true) || rawStatus.equals("suspended", ignoreCase = true)
        return SawariCaptain(
            id = key.orEmpty(),
            userId = uid,
            name = str("name")
                .ifBlank { str("fullName") }
                .ifBlank { str("captainName") }
                .ifBlank { str("driverName") }
                .ifBlank { str("displayName") },
            phone = str("phone").ifBlank { uid },
            vehicleType = str("vehicleType", VehicleType.BIKE.name),
            vehicleSubType = str("vehicleSubType", VEHICLE_SUBTYPE_STANDARD),
            vehicleNumber = str("vehicleNumber"),
            panNumber = str("panNumber"),
            chassisNumber = str("chassisNumber"),
            kycStatus = str("kycStatus", KycStatus.NOT_SUBMITTED.wireValue),
            rejectionReason = str("rejectionReason"),
            status = rawStatus,
            isSuspended = suspendedFlag,
            suspendReason = str("suspendReason"),
            suspendedAt = lng("suspendedAt", 0L),
            suspendCount = lng("suspendCount", 0L).toInt().coerceAtLeast(0),
            suspensionHistory = toSuspensionHistory(),
            pausedDutyPassRemainingMs = lng("pausedDutyPassRemainingMs", 0L).coerceAtLeast(0L),
            dutyPassPaused = bool("dutyPassPaused", false),
            dutyPassRemainingMs = lng("dutyPassRemainingMs", 0L).coerceAtLeast(0L),
            onlineActive = bool("onlineActive", false),
            dutyPassExpiresAt = lng("dutyPassExpiresAt", 0L),
            activeDutyPass = child("activeDutyPass").toDutyPassEntry("active"),
            queuedDutyPasses = sortQueuedDutyPassesFifo(
                child("queuedDutyPasses").children.mapNotNull { it.toDutyPassEntry() }
            ),
            freeTrialUsed = bool("freeTrialUsed", false),
            promoWalletBalance = run {
                val exact = dbl("promoWalletBalance", Double.NaN).let { parsed ->
                    if (parsed.isNaN()) lng("promoWalletBalance", 0L).toDouble() else parsed
                }
                kotlin.math.floor(exact + 1e-6).toLong()
            },
            promoWalletBalanceExact = dbl("promoWalletBalance", Double.NaN).let { parsed ->
                if (parsed.isNaN()) lng("promoWalletBalance", 0L).toDouble() else parsed
            },
            bonusWalletBalance = run {
                val exact = (Math.round(dbl("bonusWalletBalance", 0.0).coerceAtLeast(0.0) * 100.0) / 100.0)
                kotlin.math.floor(exact + 1e-6).toLong().coerceAtLeast(0L)
            },
            bonusWalletBalanceExact = (Math.round(dbl("bonusWalletBalance", 0.0).coerceAtLeast(0.0) * 100.0) / 100.0),
            topUpBlockedUntil = lng("topUpBlockedUntil", 0L).coerceAtLeast(0L),
            challengeId = str("challengeId"),
            challengeStartedAt = lng("challengeStartedAt", 0L),
            challengeCompletedRides = lng("challengeCompletedRides", 0L),
            challengeRewardedAt = lng("challengeRewardedAt", 0L),
            lat = dbl("lat", BijnorGeoFence.DISTRICT_CENTER.latitude),
            lng = dbl("lng", BijnorGeoFence.DISTRICT_CENTER.longitude),
            selfieBase64 = str("selfieBase64"),
            fcmToken = str("fcmToken"),
            trustedDeviceId = str("trustedDeviceId"),
            hasCompletedFirstRide = bool("hasCompletedFirstRide", false),
            referredByCaptainUid = str("referredByCaptainUid"),
            referralBonusRewarded = bool("referralBonusRewarded", false),
            reKycRequired = bool("reKycRequired", false) || bool("rekycRequired", false),
            reKycStatus = str("reKycStatus").ifBlank { str("rekycStatus") },
            reKycRequestedDocs = parseFlexibleDocIdList(
                "reKycRequestedDocs",
                "requestedKycDocs",
                "reKycDocumentIds",
                "requestedDocuments",
                "rejectedDocs",
                "rejectedDocuments",
                "rejectedKycDocs"
            ),
            reKycReason = str("reKycReason")
                .ifBlank { str("reKycNote") }
                .ifBlank { str("reKycMessage") },
            reKycRequestedAt = lng("reKycRequestedAt", 0L),
            reKycSubmittedAt = lng("reKycSubmittedAt", 0L),
            isDemoAccount = bool("isDemoAccount", false),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    private fun DataSnapshot.parseFlexibleDocIdList(vararg childKeys: String): List<String> {
        val collected = LinkedHashSet<String>()
        childKeys.forEach { keyName ->
            val node = child(keyName)
            if (!node.exists()) return@forEach
            if (node.hasChildren()) {
                node.children.forEach { ch ->
                    val rawVal = ch.value
                    val childKey = ch.key?.trim().orEmpty()
                    when (rawVal) {
                        is Boolean -> if (rawVal && childKey.isNotEmpty()) collected.add(childKey)
                        is String -> rawVal.split(",", ";", "\n")
                            .map { it.trim() }
                            .filter { it.isNotBlank() && !it.equals("false", ignoreCase = true) }
                            .forEach { collected.add(it) }
                        is Number -> if (rawVal.toInt() != 0 && childKey.isNotEmpty()) collected.add(childKey)
                        else -> if (childKey.isNotEmpty()) collected.add(childKey)
                    }
                }
            } else {
                val rawStr = node.value?.toString().orEmpty()
                rawStr.split(",", ";", "\n")
                    .map { it.trim() }
                    .filter { it.isNotBlank() && !it.equals("false", ignoreCase = true) }
                    .forEach { collected.add(it) }
            }
        }
        return collected.toList()
    }

    private fun DataSnapshot.parseStringMap(childKey: String): Map<String, String> {
        val node = child(childKey)
        if (!node.exists() || !node.hasChildren()) return emptyMap()
        val result = LinkedHashMap<String, String>()
        node.children.forEach { ch ->
            val k = ch.key?.trim().orEmpty()
            val v = ch.value?.toString()?.trim().orEmpty()
            if (k.isNotBlank() && v.isNotBlank()) {
                result[k] = v
            }
        }
        return result
    }

    private fun DataSnapshot.toDutyPassEntry(fallbackId: String = ""): CaptainDutyPassEntry? {
        if (!exists()) return null
        val id = str("id").ifBlank { key.orEmpty().ifBlank { fallbackId } }
        val durationHours = lng("durationHours", 0L).let {
            if (it > 0L) it else (lng("durationMs", 0L) / 3_600_000L).coerceAtLeast(1L)
        }
        val durationMs = lng("durationMs", 0L).let {
            if (it > 0L) it else durationHours * 3_600_000L
        }
        return CaptainDutyPassEntry(
            id = id,
            planId = str("planId"),
            planName = str("planName").ifBlank { "${durationHours}h Duty Pass" },
            durationHours = durationHours,
            durationMs = durationMs,
            priceInr = lng("priceInr", 0L).coerceAtLeast(0L),
            status = str("status", DutyPassEntryStatus.QUEUED.wireValue),
            purchasedAt = lng("purchasedAt", 0L),
            activatedAt = lng("activatedAt", 0L),
            expiresAt = lng("expiresAt", 0L),
            source = str("source", "WALLET")
        )
    }

    private fun CaptainDutyPassEntry.toFirebaseMap(): Map<String, Any> = mapOf(
        "id" to id,
        "planId" to planId,
        "planName" to planName.take(80),
        "durationHours" to durationHours,
        "durationMs" to effectiveDurationMs,
        "priceInr" to priceInr,
        "status" to status,
        "purchasedAt" to purchasedAt,
        "activatedAt" to activatedAt,
        "expiresAt" to expiresAt,
        "source" to source
    )

    private fun DataSnapshot.toActiveCaptain(): ActiveCaptain? {
        if (!exists()) return null
        val active = bool("onlineActive", false)
        if (!active) return null
        val lat = dbl("lat", Double.NaN)
        val lng = dbl("lng", Double.NaN)
        if (lat.isNaN() || lng.isNaN() || !BijnorGeoFence.isInsideBijnorBounds(lat, lng)) return null
        val capId = str("captainId").ifBlank { key.orEmpty() }
        return ActiveCaptain(
            id = key.orEmpty(),
            captainId = capId,
            name = str("name"),
            vehicleType = str("vehicleType", VehicleType.BIKE.name),
            vehicleNumber = str("vehicleNumber"),
            onlineActive = true,
            lat = lat,
            lng = lng,
            bearingDeg = if (hasChild("bearingDeg")) dbl("bearingDeg", Double.NaN).takeUnless { it.isNaN() } else null,
            updatedAt = lng("updatedAt", 0L)
        )
    }

    private fun DataSnapshot.toKycRequest(): KycRequest? {
        if (!exists()) return null
        val capId = str("captainId").ifBlank { key.orEmpty() }
        return KycRequest(
            id = key.orEmpty(),
            captainId = capId,
            userId = str("userId").ifBlank { capId },
            name = str("name")
                .ifBlank { str("fullName") }
                .ifBlank { str("captainName") }
                .ifBlank { str("driverName") }
                .ifBlank { str("displayName") },
            phone = str("phone").ifBlank { capId },
            vehicleType = str("vehicleType", VehicleType.BIKE.name),
            vehicleSubType = str("vehicleSubType", VEHICLE_SUBTYPE_STANDARD),
            vehicleNumber = str("vehicleNumber"),
            aadhaarNumber = str("aadhaarNumber"),
            panNumber = str("panNumber"),
            dlNumber = str("dlNumber"),
            chassisNumber = str("chassisNumber"),
            aadhaarFrontBase64 = str("aadhaarFrontBase64"),
            aadhaarBackBase64 = str("aadhaarBackBase64"),
            panPhotoBase64 = str("panPhotoBase64"),
            dlFrontBase64 = str("dlFrontBase64"),
            dlBackBase64 = str("dlBackBase64"),
            rcPhotoBase64 = str("rcPhotoBase64"),
            evPurchaseBillBase64 = str("evPurchaseBillBase64"),
            captainWithEvPhotoBase64 = str("captainWithEvPhotoBase64"),
            selfieBase64 = str("selfieBase64"),
            status = str("status", KycStatus.PENDING.wireValue),
            rejectionReason = str("rejectionReason"),
            referredByCaptainUid = str("referredByCaptainUid"),
            actionByName = str("actionByName"),
            actionById = str("actionById"),
            reKycRequired = bool("reKycRequired", false) || bool("rekycRequired", false),
            reKycStatus = str("reKycStatus").ifBlank { str("rekycStatus") },
            reKycRequestedDocs = parseFlexibleDocIdList(
                "reKycRequestedDocs",
                "requestedKycDocs",
                "reKycDocumentIds",
                "requestedDocuments",
                "rejectedDocs",
                "rejectedDocuments",
                "rejectedKycDocs"
            ),
            reKycReason = str("reKycReason")
                .ifBlank { str("reKycNote") }
                .ifBlank { str("reKycMessage") },
            reKycRequestedAt = lng("reKycRequestedAt", 0L),
            reKycSubmittedAt = lng("reKycSubmittedAt", 0L),
            reKycUploads = parseStringMap("reKycUploads"),
            trustedDeviceId = str("trustedDeviceId"),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    private fun DataSnapshot.toSawariRide(): SawariRide? {
        if (!exists()) return null
        val rejectedNode = child("rejectedBy")
        val rejectedList = mutableListOf<String>()
        rejectedNode.children.forEach { ch ->
            val keyStr = ch.key
            val valStr = ch.value?.toString()
            if (ch.value == true && !keyStr.isNullOrBlank()) {
                rejectedList.add(keyStr)
            } else if (!valStr.isNullOrBlank() && valStr != "false") {
                rejectedList.add(valStr)
            }
        }
        return SawariRide(
            id = key.orEmpty(),
            passengerUid = str("passengerUid"),
            passengerName = str("passengerName"),
            passengerPhone = str("passengerPhone"),
            captainUid = str("captainUid"),
            captainName = str("captainName"),
            captainPhone = str("captainPhone"),
            captainVehicleNumber = str("captainVehicleNumber"),
            captainSelfieBase64 = str("captainSelfieBase64"),
            captainLat = dbl("captainLat", 0.0),
            captainLng = dbl("captainLng", 0.0),
            captainBearingDeg = if (hasChild("captainBearingDeg")) dbl("captainBearingDeg", Double.NaN).takeUnless { it.isNaN() } else null,
            captainLocationUpdatedAt = lng("captainLocationUpdatedAt", 0L),
            vehicleType = str("vehicleType", VehicleType.BIKE.name),
            bookingCategory = str("bookingCategory"),
            seatsCount = lng("seatsCount", 1L).toInt().coerceAtLeast(1),
            pickupAddress = str("pickupAddress"),
            pickupLat = dbl("pickupLat", BijnorGeoFence.DISTRICT_CENTER.latitude),
            pickupLng = dbl("pickupLng", BijnorGeoFence.DISTRICT_CENTER.longitude),
            dropAddress = str("dropAddress"),
            dropLat = dbl("dropLat", BijnorGeoFence.DISTRICT_CENTER.latitude),
            dropLng = dbl("dropLng", BijnorGeoFence.DISTRICT_CENTER.longitude),
            distanceKm = dbl("distanceKm", 0.0),
            etaMinutes = lng("etaMinutes", 3L),
            originalFareInr = lng("originalFareInr", 0L),
            discountInr = lng("discountInr", 0L),
            promoCode = str("promoCode"),
            fareInr = lng("fareInr", 20L),
            baseFareInr = lng("baseFareInr", 0L).coerceAtLeast(0L),
            distanceChargeInr = lng("distanceChargeInr", 0L).coerceAtLeast(0L),
            platformFeeInr = lng("platformFeeInr", 0L).coerceAtLeast(0L),
            captainEarningInr = lng("captainEarningInr", 0L).coerceAtLeast(0L),
            extraTipInr = lng("extraTipInr", 0L).coerceAtLeast(0L),
            tipInr = lng("tipInr", 0L).coerceAtLeast(0L),
            useWallet = bool("useWallet", lng("walletPaidAmount", 0L) > 0L),
            walletPaidAmount = lng("walletPaidAmount", 0L).coerceAtLeast(0L),
            onlinePaidAmount = lng("onlinePaidAmount", 0L).coerceAtLeast(0L),
            onlinePaymentId = str("onlinePaymentId"),
            onlinePaymentGateway = str("onlinePaymentGateway"),
            onlinePaymentRequestedAt = lng("onlinePaymentRequestedAt", 0L),
            cashToPay = lng("cashToPay", 0L).coerceAtLeast(0L),
            captainWalletDeltaInr = lng("captainWalletDeltaInr", 0L),
            captainOnlineCreditInr = lng("captainOnlineCreditInr", 0L).coerceAtLeast(0L),
            captainCashDebitInr = lng("captainCashDebitInr", 0L).coerceAtLeast(0L),
            sawariCommissionInr = lng("sawariCommissionInr", 0L).coerceAtLeast(0L),
            walletDeducted = if (hasChild("walletDeducted")) {
                bool("walletDeducted", false)
            } else {
                lng("walletPaidAmount", 0L) > 0L
            },
            walletRefunded = bool("walletRefunded", false),
            emergencyEnded = bool("emergencyEnded", false),
            emergencyEndReason = str("emergencyEndReason"),
            flaggedForAdminReview = bool("flaggedForAdminReview", false),
            arrivedAtPickupAt = lng("arrivedAtPickupAt", 0L),
            rideStartedAt = lng("rideStartedAt", 0L),
            waitingChargeInr = lng("waitingChargeInr", 0L),
            waitingChargeRatePerMin = lng("waitingChargeRatePerMin", 2L),
            freeWaitingMinutes = lng("freeWaitingMinutes", 3L),
            rideOtp = str("rideOtp", ""),
            status = str("status", RideStatus.SEARCHING.wireValue),
            cancelledBy = str("cancelledBy"),
            cancellationReason = str("cancellationReason"),
            cancelledAt = lng("cancelledAt", 0L),
            paymentMethod = str("paymentMethod"),
            rating = lng("rating", 0L),
            ratingSkipped = bool("ratingSkipped", false),
            passengerRating = lng("passengerRating", 0L),
            passengerRatingSkipped = bool("passengerRatingSkipped", false),
            rejectedBy = rejectedList,
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    private fun DataSnapshot.toDispatchRequest(): DispatchRequest? {
        if (!exists()) return null
        val rejectedNode = child("rejectedBy")
        val rejectedList = mutableListOf<String>()
        rejectedNode.children.forEach { ch ->
            val keyStr = ch.key
            val valStr = ch.value?.toString()
            if (ch.value == true && !keyStr.isNullOrBlank()) {
                rejectedList.add(keyStr)
            } else if (!valStr.isNullOrBlank() && valStr != "false") {
                rejectedList.add(valStr)
            }
        }
        return DispatchRequest(
            id = key.orEmpty(),
            passengerUid = str("passengerUid"),
            passengerName = str("passengerName"),
            passengerPhone = str("passengerPhone"),
            vehicleType = str("vehicleType", VehicleType.BIKE.name),
            bookingCategory = str("bookingCategory"),
            seatsCount = lng("seatsCount", 1L).toInt().coerceAtLeast(1),
            pickupAddress = str("pickupAddress"),
            pickupLat = dbl("pickupLat", BijnorGeoFence.DISTRICT_CENTER.latitude),
            pickupLng = dbl("pickupLng", BijnorGeoFence.DISTRICT_CENTER.longitude),
            dropAddress = str("dropAddress"),
            dropLat = dbl("dropLat", BijnorGeoFence.DISTRICT_CENTER.latitude),
            dropLng = dbl("dropLng", BijnorGeoFence.DISTRICT_CENTER.longitude),
            distanceKm = dbl("distanceKm", 0.0),
            etaMinutes = lng("etaMinutes", 3L),
            originalFareInr = lng("originalFareInr", 0L),
            discountInr = lng("discountInr", 0L),
            promoCode = str("promoCode"),
            fareInr = lng("fareInr", 20L),
            baseFareInr = lng("baseFareInr", 0L).coerceAtLeast(0L),
            distanceChargeInr = lng("distanceChargeInr", 0L).coerceAtLeast(0L),
            platformFeeInr = lng("platformFeeInr", 0L).coerceAtLeast(0L),
            captainEarningInr = lng("captainEarningInr", 0L).coerceAtLeast(0L),
            extraTipInr = lng("extraTipInr", 0L).coerceAtLeast(0L),
            dispatchRadiusKm = dbl("dispatchRadiusKm", Sawari.com.model.DEFAULT_AUTO_DISPATCH_RADIUS_KM)
                .coerceIn(Sawari.com.model.MIN_AUTO_DISPATCH_RADIUS_KM, Sawari.com.model.MAX_AUTO_DISPATCH_RADIUS_KM),
            useWallet = bool("useWallet", lng("walletPaidAmount", 0L) > 0L),
            walletPaidAmount = lng("walletPaidAmount", 0L).coerceAtLeast(0L),
            cashToPay = lng("cashToPay", 0L).coerceAtLeast(0L),
            walletDeducted = if (hasChild("walletDeducted")) {
                bool("walletDeducted", false)
            } else {
                lng("walletPaidAmount", 0L) > 0L
            },
            walletRefunded = bool("walletRefunded", false),
            claimedBy = str("claimedBy"),
            rejectedBy = rejectedList,
            createdAt = lng("createdAt", 0L)
        )
    }

    private fun DataSnapshot.toDutySelfieLog(): DutySelfieLog? {
        if (!exists()) return null
        return DutySelfieLog(
            id = key.orEmpty(),
            captainUid = str("captainUid"),
            captainName = str("captainName"),
            captainPhone = str("captainPhone"),
            vehicleNumber = str("vehicleNumber"),
            dateKey = str("dateKey"),
            matched = bool("matched", false),
            livenessPassed = bool("livenessPassed", false),
            confidenceScore = dbl("confidenceScore", 0.0),
            failureReason = str("failureReason"),
            selfieBase64 = str("selfieBase64"),
            createdAt = lng("createdAt", 0L)
        )
    }

    private fun DataSnapshot.toDutyPassPlan(): DutyPassPlan? {
        if (!exists()) return null
        val planId = str("id").ifBlank { key.orEmpty() }
        val origPrice = lng("originalPrice", 0L).coerceAtLeast(0L)
        val offPrice = lng("offerPrice", origPrice).coerceAtLeast(0L)
        return DutyPassPlan(
            id = planId,
            name = str("name").ifBlank { "Duty Pass" },
            originalPrice = origPrice,
            offerPrice = offPrice,
            durationHours = lng("durationHours", 24L).coerceAtLeast(1L),
            offerBadgeText = str("offerBadgeText"),
            isActive = bool("isActive", true),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    private fun DataSnapshot.toDutyPassRequest(): DutyPassRequest? {
        if (!exists()) return null
        return DutyPassRequest(
            id = key.orEmpty(),
            captainUid = str("captainUid"),
            captainName = str("captainName"),
            captainPhone = str("captainPhone"),
            planId = str("planId"),
            planName = str("planName"),
            durationHours = lng("durationHours", 24L).coerceAtLeast(1L),
            amountPaid = lng("amountPaid", 0L).coerceAtLeast(0L),
            utrNumber = str("utrNumber"),
            screenshotBase64 = str("screenshotBase64"),
            status = str("status", "pending"),
            rejectionReason = str("rejectionReason"),
            actionByName = str("actionByName"),
            actionById = str("actionById"),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    private fun <T> observeNode(
        ref: DatabaseReference,
        mapper: (DataSnapshot) -> T
    ): Flow<T> = callbackFlow {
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

    // ---- USER OPERATIONS ----

    fun observeUser(userId: String): Flow<SawariUser?> =
        observeNode(rtdb.getReference("users").child(userId)) { it.toSawariUser() }

    fun observeUserWalletTransactions(userId: String): Flow<List<UserWalletTransaction>> =
        observeNode(rtdb.getReference("users").child(userId).child("walletTransactions")) { snap ->
            snap.children.mapNotNull { it.toUserWalletTransaction() }
                .sortedByDescending { it.createdAt }
        }

    fun observeUserNotifications(userId: String): Flow<List<UserNotificationItem>> =
        observeNode(rtdb.getReference("pushNotifications").child("users").child(userId)) { snap ->
            snap.children.mapNotNull { it.toUserNotificationItem() }
                .filter { !it.isDismissed && (it.title.isNotBlank() || it.body.isNotBlank()) }
                .sortedByDescending { it.createdAt }
        }

    suspend fun markUserNotificationRead(userId: String, notificationId: String): Result<Unit> {
        return try {
            val cleanUid = userId.filter { it.isDigit() }.takeLast(10)
            if (cleanUid.isBlank() || notificationId.isBlank()) return Result.success(Unit)
            withTimeout(10_000L) {
                rtdb.getReference("pushNotifications")
                    .child("users")
                    .child(cleanUid)
                    .child(notificationId)
                    .child("isRead")
                    .setValue(true)
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun dismissUserNotification(userId: String, notificationId: String): Result<Unit> {
        return try {
            val cleanUid = userId.filter { it.isDigit() }.takeLast(10)
            if (cleanUid.isBlank() || notificationId.isBlank()) return Result.success(Unit)
            withTimeout(10_000L) {
                rtdb.getReference("pushNotifications")
                    .child("users")
                    .child(cleanUid)
                    .child(notificationId)
                    .updateChildren(mapOf("isDismissed" to true, "isRead" to true))
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeUserSpinState(userId: String): Flow<UserSpinState> =
        observeNode(rtdb.getReference("users").child(userId).child("spinAndWin")) { snap ->
            snap.toUserSpinState()
        }

    /**
     * Immediately deducts 1 free spin (from the user's 3-spins-per-24h rolling quota) OR
     * deducts ₹2 from the user's usable walletBalance when free spins are exhausted,
     * right as the user taps the Spin button — before the wheel begins spinning.
     */
    suspend fun deductForSpinAndSelectReward(userId: String): Result<SpinDeductionOutcome> {
        return try {
            val cleanUid = userId.filter { it.isDigit() }.takeLast(10)
            require(cleanUid.length == 10) { "Please log in to play Spin & Win." }

            val nowMs = System.currentTimeMillis()
            val selectedSegment = selectWeightedSpinSegment()
            var usedFreeSpin = false
            var paidAmount = 0.0
            var remainingFree = 0
            var txError: String? = null
            val userRef = rtdb.getReference("users").child(cleanUid)

            // Atomic RTDB transaction prevents double-tap free-spin overflow or negative wallet balance
            withTimeout(12_000L) {
                suspendCancellableCoroutine<Unit> { cont ->
                    userRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.success(currentData)
                            val spinNode = currentData.child("spinAndWin")
                            val prevUsed = (spinNode.child("freeSpinsUsedInWindow").value as? Number)?.toInt() ?: 0
                            val prevStart = (spinNode.child("windowStartAt").value as? Number)?.toLong() ?: 0L
                            val prevTotal = (spinNode.child("totalSpins").value as? Number)?.toLong() ?: 0L
                            val spinState = UserSpinState(
                                freeSpinsUsedInWindow = prevUsed,
                                windowStartAt = prevStart,
                                totalSpins = prevTotal
                            )
                            val freeRemaining = spinState.effectiveFreeSpinsRemaining(nowMs)
                            if (freeRemaining > 0) {
                                val resetWindow = spinState.isWindowExpired(nowMs)
                                val newWindowStart = if (resetWindow) nowMs else spinState.windowStartAt
                                val newUsed = if (resetWindow) 1 else (prevUsed + 1).coerceAtMost(SPIN_FREE_DAILY_QUOTA)
                                spinNode.child("freeSpinsUsedInWindow").value = newUsed
                                spinNode.child("windowStartAt").value = newWindowStart
                                spinNode.child("totalSpins").value = prevTotal + 1L
                                spinNode.child("lastSpinAt").value = nowMs
                                spinNode.child("pendingRewardInr").value = selectedSegment.amountInr
                                spinNode.child("pendingSegmentLabel").value = selectedSegment.label
                                currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                                usedFreeSpin = true
                                paidAmount = 0.0
                                remainingFree = (SPIN_FREE_DAILY_QUOTA - newUsed).coerceAtLeast(0)
                                return Transaction.success(currentData)
                            } else {
                                val liveBal = (currentData.child("walletBalance").value as? Number)?.toDouble() ?: 0.0
                                if (liveBal + 1e-6 < SPIN_PAID_COST_INR) {
                                    txError = "Insufficient wallet balance. Need ₹2 for a paid spin or wait for your 3 free spins reset."
                                    return Transaction.abort()
                                }
                                currentData.child("walletBalance").value = (liveBal - SPIN_PAID_COST_INR).coerceAtLeast(0.0)
                                spinNode.child("totalSpins").value = prevTotal + 1L
                                spinNode.child("lastSpinAt").value = nowMs
                                spinNode.child("pendingRewardInr").value = selectedSegment.amountInr
                                spinNode.child("pendingSegmentLabel").value = selectedSegment.label
                                currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                                usedFreeSpin = false
                                paidAmount = SPIN_PAID_COST_INR
                                remainingFree = 0
                                return Transaction.success(currentData)
                            }
                        }

                        override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                !committed -> cont.resumeWithException(
                                    IllegalStateException(txError ?: "Unable to start spin right now.")
                                )
                                else -> cont.resume(Unit)
                            }
                        }
                    })
                }
            }

            if (!usedFreeSpin && paidAmount > 0.0) {
                val txId = rtdb.getReference("users").child(cleanUid).child("walletTransactions").push().key
                    ?: "spinfee_$nowMs"
                runCatching {
                    rootRef.child("users/$cleanUid/walletTransactions/spin_fee_$txId").setValue(
                        mapOf(
                            "type" to "SPIN_AND_WIN_FEE",
                            "title" to "Spin & Win Entry",
                            "direction" to "DEBIT",
                            "amount" to SPIN_PAID_COST_INR,
                            "description" to "Paid spin entry fee (₹2) on Sawari Spin & Win.",
                            "referenceId" to txId,
                            "createdAt" to ServerValue.TIMESTAMP
                        )
                    ).await()
                }
            }

            Result.success(
                SpinDeductionOutcome(
                    usedFreeSpin = usedFreeSpin,
                    paidAmountInr = paidAmount,
                    remainingFreeSpins = remainingFree,
                    segment = selectedSegment
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Atomically verifies and consumes the server-recorded pending Spin & Win reward
     * via RTDB `runTransaction` so a single spin can NEVER be claimed more than once
     * and fabricated reward amounts are strictly rejected.
     */
    suspend fun creditSpinRewardToWallet(userId: String, segment: SpinWheelSegment): Result<Unit> {
        return try {
            val cleanUid = userId.filter { it.isDigit() }.takeLast(10)
            require(cleanUid.length == 10) { "Invalid user session." }
            require(segment.amountInr > 0.0) { "Invalid reward amount." }

            val userRef = rtdb.getReference("users").child(cleanUid)
            var creditedAmount = 0.0
            withTimeout(12_000L) {
                suspendCancellableCoroutine<Unit> { cont ->
                    userRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.success(currentData)
                            val spinNode = currentData.child("spinAndWin")
                            val pendingAmt = (spinNode.child("pendingRewardInr").value as? Number)?.toDouble() ?: 0.0
                            if (!SawariAntiFraudGuard.isValidSpinRewardClaim(pendingAmt, segment.amountInr)) {
                                return Transaction.abort()
                            }
                            val liveBonusBal = (currentData.child("bonusWalletBalance").value as? Number)?.toDouble() ?: 0.0
                            val prevWon = (spinNode.child("totalWonInr").value as? Number)?.toDouble() ?: 0.0
                            creditedAmount = pendingAmt
                            spinNode.child("pendingRewardInr").value = 0.0
                            spinNode.child("pendingSegmentLabel").value = ""
                            spinNode.child("totalWonInr").value = prevWon + pendingAmt
                            currentData.child("bonusWalletBalance").value =
                                (Math.round((liveBonusBal + pendingAmt).coerceAtLeast(0.0) * 100.0) / 100.0)
                            currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                            return Transaction.success(currentData)
                        }

                        override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                !committed -> cont.resumeWithException(
                                    IllegalStateException("Reward already claimed or no valid spin reward pending.")
                                )
                                else -> cont.resume(Unit)
                            }
                        }
                    })
                }
            }

            val txId = rtdb.getReference("users").child(cleanUid).child("walletTransactions").push().key
                ?: "spinwin_${System.currentTimeMillis()}"
            val updates = mapOf<String, Any?>(
                "users/$cleanUid/walletTransactions/spin_win_$txId" to mapOf(
                    "type" to "SPIN_AND_WIN_REWARD",
                    "walletType" to "BONUS_WALLET",
                    "title" to "Spin & Win Reward (${segment.label})",
                    "direction" to "CREDIT",
                    "amount" to creditedAmount,
                    "description" to "Bonus Wallet (Ride booking only • Non-withdrawable): Won ${segment.label} on Sawari Spin & Win after watching Rewarded Ad.",
                    "referenceId" to txId,
                    "createdAt" to ServerValue.TIMESTAMP
                ),
                "pushNotifications/users/$cleanUid/spin_win_$txId" to buildPushEventMap(
                    type = "spin_reward",
                    title = "You Won ${segment.label} in Spin & Win!",
                    body = "${segment.label} has been credited directly to your Bonus Wallet.",
                    channelId = Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL
                )
            )
            withTimeout(12_000L) {
                rootRef.updateChildren(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- CAPTAIN SPIN & WIN (captains/{uid}/spinAndWin + bonusWalletBalance for rewards) ----

    fun observeCaptainSpinState(captainId: String): Flow<UserSpinState> =
        observeNode(rtdb.getReference("captains").child(captainId).child("spinAndWin")) { snap ->
            snap.toUserSpinState()
        }

    /**
     * Atomically deducts 1 free spin (3/24h quota) OR ₹2 from Captain's promoWalletBalance
     * via RTDB transaction and records a one-time `pendingRewardInr` token.
     */
    suspend fun deductForCaptainSpinAndSelectReward(captainId: String): Result<SpinDeductionOutcome> {
        return try {
            val cleanUid = captainId.filter { it.isDigit() }.takeLast(10)
            require(cleanUid.length == 10) { "Please log in as Captain to play Spin & Win." }

            val nowMs = System.currentTimeMillis()
            val selectedSegment = selectWeightedSpinSegment()
            var usedFreeSpin = false
            var paidAmount = 0.0
            var remainingFree = 0
            var txError: String? = null
            val capRef = rtdb.getReference("captains").child(cleanUid)

            withTimeout(12_000L) {
                suspendCancellableCoroutine<Unit> { cont ->
                    capRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.success(currentData)
                            val spinNode = currentData.child("spinAndWin")
                            val prevUsed = (spinNode.child("freeSpinsUsedInWindow").value as? Number)?.toInt() ?: 0
                            val prevStart = (spinNode.child("windowStartAt").value as? Number)?.toLong() ?: 0L
                            val prevTotal = (spinNode.child("totalSpins").value as? Number)?.toLong() ?: 0L
                            val spinState = UserSpinState(
                                freeSpinsUsedInWindow = prevUsed,
                                windowStartAt = prevStart,
                                totalSpins = prevTotal
                            )
                            val freeRemaining = spinState.effectiveFreeSpinsRemaining(nowMs)
                            if (freeRemaining > 0) {
                                val resetWindow = spinState.isWindowExpired(nowMs)
                                val newWindowStart = if (resetWindow) nowMs else spinState.windowStartAt
                                val newUsed = if (resetWindow) 1 else (prevUsed + 1).coerceAtMost(SPIN_FREE_DAILY_QUOTA)
                                spinNode.child("freeSpinsUsedInWindow").value = newUsed
                                spinNode.child("windowStartAt").value = newWindowStart
                                spinNode.child("totalSpins").value = prevTotal + 1L
                                spinNode.child("lastSpinAt").value = nowMs
                                spinNode.child("pendingRewardInr").value = selectedSegment.amountInr
                                spinNode.child("pendingSegmentLabel").value = selectedSegment.label
                                currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                                usedFreeSpin = true
                                paidAmount = 0.0
                                remainingFree = (SPIN_FREE_DAILY_QUOTA - newUsed).coerceAtLeast(0)
                                return Transaction.success(currentData)
                            } else {
                                val liveBal = (currentData.child("promoWalletBalance").value as? Number)?.toDouble() ?: 0.0
                                if (liveBal + 1e-6 < SPIN_PAID_COST_INR) {
                                    txError = "Insufficient Captain Wallet balance. Need ₹2 for a paid spin or wait for your 3 free spins reset."
                                    return Transaction.abort()
                                }
                                currentData.child("promoWalletBalance").value = liveBal - SPIN_PAID_COST_INR
                                spinNode.child("totalSpins").value = prevTotal + 1L
                                spinNode.child("lastSpinAt").value = nowMs
                                spinNode.child("pendingRewardInr").value = selectedSegment.amountInr
                                spinNode.child("pendingSegmentLabel").value = selectedSegment.label
                                currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                                usedFreeSpin = false
                                paidAmount = SPIN_PAID_COST_INR
                                remainingFree = 0
                                return Transaction.success(currentData)
                            }
                        }

                        override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                !committed -> cont.resumeWithException(
                                    IllegalStateException(txError ?: "Unable to start Captain spin right now.")
                                )
                                else -> cont.resume(Unit)
                            }
                        }
                    })
                }
            }

            if (!usedFreeSpin && paidAmount > 0.0) {
                val txId = rtdb.getReference("captains").child(cleanUid).child("promoTransactions").push().key
                    ?: "spinfee_$nowMs"
                runCatching {
                    rootRef.child("captains/$cleanUid/promoTransactions/spin_fee_$txId").setValue(
                        mapOf(
                            "type" to "SPIN_AND_WIN_FEE",
                            "direction" to "DEBIT",
                            "amount" to SPIN_PAID_COST_INR,
                            "description" to "Paid spin entry fee (₹2) on Captain Spin & Win.",
                            "referenceId" to txId,
                            "status" to "completed",
                            "createdAt" to ServerValue.TIMESTAMP
                        )
                    ).await()
                }
            }

            Result.success(
                SpinDeductionOutcome(
                    usedFreeSpin = usedFreeSpin,
                    paidAmountInr = paidAmount,
                    remainingFreeSpins = remainingFree,
                    segment = selectedSegment
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Atomically verifies and consumes the Captain's pending Spin & Win reward via RTDB transaction
     * so duplicate callbacks or spoofed reward claims can NEVER credit the wallet twice.
     */
    suspend fun creditCaptainSpinRewardToWallet(captainId: String, segment: SpinWheelSegment): Result<Unit> {
        return try {
            val cleanUid = captainId.filter { it.isDigit() }.takeLast(10)
            require(cleanUid.length == 10) { "Invalid captain session." }
            require(segment.amountInr > 0.0) { "Invalid reward amount." }

            val capRef = rtdb.getReference("captains").child(cleanUid)
            var creditedAmount = 0.0
            withTimeout(12_000L) {
                suspendCancellableCoroutine<Unit> { cont ->
                    capRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.success(currentData)
                            val spinNode = currentData.child("spinAndWin")
                            val pendingAmt = (spinNode.child("pendingRewardInr").value as? Number)?.toDouble() ?: 0.0
                            if (!SawariAntiFraudGuard.isValidSpinRewardClaim(pendingAmt, segment.amountInr)) {
                                return Transaction.abort()
                            }
                            val liveBonusBal = (currentData.child("bonusWalletBalance").value as? Number)?.toDouble() ?: 0.0
                            val prevWon = (spinNode.child("totalWonInr").value as? Number)?.toDouble() ?: 0.0
                            creditedAmount = pendingAmt
                            spinNode.child("pendingRewardInr").value = 0.0
                            spinNode.child("pendingSegmentLabel").value = ""
                            spinNode.child("totalWonInr").value = prevWon + pendingAmt
                            currentData.child("bonusWalletBalance").value =
                                (Math.round((liveBonusBal + pendingAmt).coerceAtLeast(0.0) * 100.0) / 100.0)
                            currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                            return Transaction.success(currentData)
                        }

                        override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                !committed -> cont.resumeWithException(
                                    IllegalStateException("Reward already claimed or no valid spin reward pending.")
                                )
                                else -> cont.resume(Unit)
                            }
                        }
                    })
                }
            }

            val txId = rtdb.getReference("captains").child(cleanUid).child("promoTransactions").push().key
                ?: "spinwin_${System.currentTimeMillis()}"
            val updates = mapOf<String, Any?>(
                "captains/$cleanUid/promoTransactions/spin_win_$txId" to mapOf(
                    "type" to "SPIN_AND_WIN_REWARD",
                    "walletType" to "BONUS_WALLET",
                    "title" to "Spin & Win Reward (${segment.label})",
                    "direction" to "CREDIT",
                    "amount" to creditedAmount,
                    "description" to "Bonus Wallet (Duty Pass Only • Non-Withdrawable): Won ${segment.label} on Captain Spin & Win after watching Rewarded Ad.",
                    "referenceId" to txId,
                    "status" to "completed",
                    "createdAt" to ServerValue.TIMESTAMP
                ),
                "pushNotifications/captains/$cleanUid/spin_win_$txId" to buildPushEventMap(
                    type = "spin_reward",
                    title = "You Won ${segment.label} in Spin & Win!",
                    body = "${segment.label} has been credited directly to your Bonus Wallet.",
                    channelId = Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL
                )
            )
            withTimeout(12_000L) {
                rootRef.updateChildren(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeCaptainNotifications(captainId: String): Flow<List<UserNotificationItem>> =
        observeNode(rtdb.getReference("pushNotifications").child("captains").child(captainId)) { snap ->
            snap.children.mapNotNull { it.toUserNotificationItem() }
                .filter { !it.isDismissed && (it.title.isNotBlank() || it.body.isNotBlank()) }
                .sortedByDescending { it.createdAt }
        }

    suspend fun markCaptainNotificationRead(captainId: String, notificationId: String): Result<Unit> {
        return try {
            val cleanUid = captainId.filter { it.isDigit() }.takeLast(10)
            if (cleanUid.isBlank() || notificationId.isBlank()) return Result.success(Unit)
            withTimeout(10_000L) {
                rtdb.getReference("pushNotifications")
                    .child("captains")
                    .child(cleanUid)
                    .child(notificationId)
                    .child("isRead")
                    .setValue(true)
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun dismissCaptainNotification(captainId: String, notificationId: String): Result<Unit> {
        return try {
            val cleanUid = captainId.filter { it.isDigit() }.takeLast(10)
            if (cleanUid.isBlank() || notificationId.isBlank()) return Result.success(Unit)
            withTimeout(10_000L) {
                rtdb.getReference("pushNotifications")
                    .child("captains")
                    .child(cleanUid)
                    .child(notificationId)
                    .updateChildren(mapOf("isDismissed" to true, "isRead" to true))
                    .await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun DataSnapshot.toReferralRecord(): ReferralRecord? {
        if (!exists()) return null
        val rid = key.orEmpty()
        val created = lng("createdAt", 0L)
        val rawExpires = lng("expiresAt", 0L)
        return ReferralRecord(
            id = rid,
            referrerUid = str("referrerUid"),
            referredUid = str("referredUid").ifBlank { rid },
            referredName = str("referredName"),
            referredPhone = str("referredPhone").ifBlank { rid },
            role = str("role", REFERRAL_ROLE_USER),
            status = str("status", REFERRAL_STATUS_PENDING),
            rewardAmountInr = lng("rewardAmountInr", 0L),
            rewardHours = lng("rewardHours", 0L),
            createdAt = created,
            expiresAt = if (rawExpires > 0L) rawExpires else if (created > 0L) created + REFERRAL_EXPIRY_WINDOW_MS else 0L,
            rewardedAt = lng("rewardedAt", 0L),
            failedAt = lng("failedAt", 0L),
            failedReason = str("failedReason")
        )
    }

    fun observeUserReferrals(userId: String): Flow<List<ReferralRecord>> =
        observeNode(rtdb.getReference("referrals").child("users").child(userId)) { snap ->
            snap.children.mapNotNull { it.toReferralRecord() }
                .sortedByDescending { maxOf(it.rewardedAt, it.failedAt, it.createdAt) }
        }

    fun observeCaptainReferrals(captainId: String): Flow<List<ReferralRecord>> =
        observeNode(rtdb.getReference("referrals").child("captains").child(captainId)) { snap ->
            snap.children.mapNotNull { it.toReferralRecord() }
                .sortedByDescending { maxOf(it.rewardedAt, it.failedAt, it.createdAt) }
        }

    /**
     * Persists 15-day expired PENDING referral records as FAILED in Firebase RTDB
     * so both the App and Admin Panel consistently display them under Failed with zero payout.
     */
    suspend fun expireStalePendingReferrals(
        roleNode: String,
        referrerUid: String,
        records: List<ReferralRecord>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val cleanReferrer = referrerUid.trim()
        if (cleanReferrer.isBlank()) return
        val stale = records.filter { it.isExpiredPending(nowMillis) }
        if (stale.isEmpty()) return
        val updates = mutableMapOf<String, Any?>()
        stale.forEach { rec ->
            val basePath = "referrals/$roleNode/$cleanReferrer/${rec.id}"
            updates["$basePath/status"] = REFERRAL_STATUS_FAILED
            updates["$basePath/rewardAmountInr"] = 0L
            updates["$basePath/failedAt"] = ServerValue.TIMESTAMP
            updates["$basePath/failedReason"] = "15-day window expired before 1st completed ride"
            if (rec.effectiveExpiresAt > 0L) {
                updates["$basePath/expiresAt"] = rec.effectiveExpiresAt
            }
        }
        runCatching {
            withTimeout(10_000L) {
                rootRef.updateChildren(updates).await()
            }
        }
    }

    /**
     * Allows a Passenger who skipped entering a referral code during signup
     * (and has not yet completed their 1st ride) to link a friend's referral code.
     */
    suspend fun applyUserReferralCode(userId: String, rawReferralCode: String): Result<String> {
        return try {
            val cleanUid = normalizeReferralCode(userId)
            require(cleanUid.length == 10) { "Invalid user session." }
            val userSnap = fetchSnapshotOnce(rtdb.getReference("users").child(cleanUid))
            val user = userSnap.toSawariUser() ?: return Result.failure(IllegalStateException("User profile not found."))

            val refSettingsSnap = runCatching {
                fetchSnapshotOnce(rtdb.getReference("appConfig").child("referralSettings"))
            }.getOrNull()
            val passengerRefEnabled = isPassengerReferralEnabled(refSettingsSnap)
            if (!passengerRefEnabled) {
                return Result.failure(IllegalStateException("Passenger Refer & Earn is currently paused by Admin."))
            }

            val validationError = validateApplyReferralCode(
                currentUid = user.userId,
                currentReferredBy = user.referredByUid,
                hasCompletedFirstRide = user.hasCompletedFirstRide,
                inputCode = rawReferralCode
            )
            if (validationError != null) {
                return Result.failure(IllegalArgumentException(validationError))
            }

            val cleanReferrer = normalizeReferralCode(rawReferralCode)
            val referrerSnap = fetchSnapshotOnce(rtdb.getReference("users").child(cleanReferrer))
            if (!referrerSnap.exists()) {
                return Result.failure(IllegalArgumentException("No Sawari Passenger account found for referral code $cleanReferrer."))
            }
            // Anti-Fraud: Block same-device referral farming & circular A<->B referral loops
            val referrerDeviceId = referrerSnap.str("trustedDeviceId")
            val referrerReferredBy = referrerSnap.str("referredByUid")
            if (SawariAntiFraudGuard.isSameDeviceReferralAbuse(
                    referrerUid = cleanReferrer,
                    referredUid = cleanUid,
                    referrerDeviceId = referrerDeviceId,
                    referredDeviceId = user.trustedDeviceId
                )
            ) {
                return Result.failure(IllegalArgumentException("Referral code from the same device is not allowed."))
            }
            if (referrerReferredBy == cleanUid) {
                return Result.failure(IllegalArgumentException("Mutual circular referral is not allowed."))
            }

            val nowMs = System.currentTimeMillis()
            val updates = mapOf<String, Any?>(
                "users/$cleanUid/referredByUid" to cleanReferrer,
                "users/$cleanUid/updatedAt" to ServerValue.TIMESTAMP,
                "referrals/users/$cleanReferrer/$cleanUid" to mapOf(
                    "referrerUid" to cleanReferrer,
                    "referredUid" to cleanUid,
                    "referredName" to user.name.take(80),
                    "referredPhone" to user.phone.ifBlank { cleanUid },
                    "role" to REFERRAL_ROLE_USER,
                    "status" to REFERRAL_STATUS_PENDING,
                    "rewardAmountInr" to 0L,
                    "rewardHours" to 0L,
                    "createdAt" to ServerValue.TIMESTAMP,
                    "expiresAt" to (nowMs + REFERRAL_EXPIRY_WINDOW_MS),
                    "rewardedAt" to 0L,
                    "failedAt" to 0L,
                    "failedReason" to ""
                )
            )
            withTimeout(12_000L) {
                rootRef.updateChildren(updates).await()
            }
            Result.success(cleanReferrer)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Auto-Expiry Enforcement:
     * If a User's Locked Welcome Bonus deadline has passed before their 1st completed ride,
     * atomically resets lockedBonusBalance = 0 and logs "Welcome Bonus Expired" once.
     */
    suspend fun expireUserWelcomeBonusIfNeeded(userId: String): Result<Boolean> {
        return try {
            val cleanUid = userId.trim()
            if (cleanUid.isBlank()) return Result.success(false)
            val userRef = rtdb.getReference("users").child(cleanUid)
            val snap = fetchSnapshotOnce(userRef)
            val user = snap.toSawariUser() ?: return Result.success(false)
            val now = System.currentTimeMillis()
            if (!user.isLockedBonusExpired(now)) {
                return Result.success(false)
            }
            val expiredAmount = user.lockedBonusBalance
            val updates = mapOf<String, Any?>(
                "users/$cleanUid/lockedBonusBalance" to 0L,
                "users/$cleanUid/updatedAt" to ServerValue.TIMESTAMP,
                "users/$cleanUid/walletTransactions/welcome_expired" to mapOf(
                    "type" to "WELCOME_EXPIRED",
                    "title" to "Welcome Bonus Expired",
                    "direction" to "INFO",
                    "amount" to expiredAmount,
                    "description" to "₹$expiredAmount Welcome Bonus expired because 1st ride was not completed in time.",
                    "referenceId" to "welcome_bonus",
                    "createdAt" to ServerValue.TIMESTAMP
                )
            )
            rootRef.updateChildren(updates).await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun loginUserByPhone(phone: String): Result<SawariUser> {
        return try {
            val cleanPhone = phone.filter { it.isDigit() }.take(15)
            require(cleanPhone.length in 10..15) { "Valid 10-digit mobile number required" }
            val docRef = rtdb.getReference("users").child(cleanPhone)
            val existing = fetchSnapshotOnce(docRef)
            if (!existing.exists()) {
                return Result.failure(IllegalStateException("No User account found for $cleanPhone. Please Sign Up first."))
            }
            val parsed = existing.toSawariUser()
                ?: return Result.failure(IllegalStateException("Unable to read User account data for $cleanPhone."))
            Result.success(parsed)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun upsertUserProfile(
        name: String,
        phone: String,
        referralCode: String = "",
        trustedDeviceId: String = "",
        trustedDeviceModel: String = ""
    ): Result<SawariUser> {
        return try {
            val cleanName = name.trim().take(80)
            val cleanPhone = phone.filter { it.isDigit() }.take(15)
            val cleanDeviceId = trustedDeviceId.trim().take(80)
            val cleanDeviceModel = trustedDeviceModel.trim().take(60)
            require(cleanName.isNotBlank()) { "Name is required" }
            require(cleanPhone.length in 10..15) { "Valid 10-digit mobile number required" }

            val docRef = rtdb.getReference("users").child(cleanPhone)
            val existing = fetchSnapshotOnce(docRef)
            if (existing.exists()) {
                val parsed = existing.toSawariUser()
                    ?: return Result.failure(IllegalStateException("Unable to read existing User profile for $cleanPhone."))
                val updates = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
                if (cleanDeviceId.isNotBlank()) {
                    updates["trustedDeviceId"] = cleanDeviceId
                    updates["trustedDeviceUpdatedAt"] = ServerValue.TIMESTAMP
                    if (cleanDeviceModel.isNotBlank()) {
                        updates["trustedDeviceModel"] = cleanDeviceModel
                    }
                }
                withTimeout(12_000L) {
                    docRef.updateChildren(updates).await()
                }
                Result.success(
                    parsed.copy(
                        name = cleanName,
                        phone = cleanPhone,
                        trustedDeviceId = cleanDeviceId.ifBlank { parsed.trustedDeviceId }
                    )
                )
            } else {
                val now = System.currentTimeMillis()
                // Read appConfig/referralSettings for Welcome Bonus Lock configuration
                val refSnap = runCatching {
                    fetchSnapshotOnce(rtdb.getReference("appConfig").child("referralSettings"))
                }.getOrNull()
                val passengerRefEnabled = isPassengerReferralEnabled(refSnap)
                val rawWelcomeAmount = if (passengerRefEnabled) {
                    (refSnap?.lng("welcomeBonusAmount", 50L) ?: 50L).coerceAtLeast(0L)
                } else {
                    0L
                }
                // Anti-Fraud: Limit Welcome Bonus to 1 claim per physical device so multi-SIM farming cannot mint free bonuses
                val deviceKey = cleanDeviceId.replace(Regex("[^A-Za-z0-9_-]"), "_").take(80)
                val deviceAlreadyClaimedWelcome = if (rawWelcomeAmount > 0L && deviceKey.isNotBlank()) {
                    runCatching {
                        fetchSnapshotOnce(rtdb.getReference("deviceWelcomeClaims").child(deviceKey)).exists()
                    }.getOrDefault(false)
                } else {
                    false
                }
                val welcomeAmount = if (deviceAlreadyClaimedWelcome) 0L else rawWelcomeAmount
                val validityHours = (refSnap?.lng("welcomeBonusValidityHours", 48L) ?: 48L).coerceAtLeast(1L)
                val lockedExpiresAt = if (welcomeAmount > 0L) now + (validityHours * 3_600_000L) else 0L

                // Optional referral phone check: must be another existing User on a DIFFERENT physical device
                val cleanRefPhone = referralCode.filter { it.isDigit() }.takeLast(10)
                val validReferrerUid = if (passengerRefEnabled && cleanRefPhone.length == 10 && cleanRefPhone != cleanPhone) {
                    val referrerSnap = runCatching {
                        fetchSnapshotOnce(rtdb.getReference("users").child(cleanRefPhone))
                    }.getOrNull()
                    if (referrerSnap?.exists() == true &&
                        !SawariAntiFraudGuard.isSameDeviceReferralAbuse(
                            referrerUid = cleanRefPhone,
                            referredUid = cleanPhone,
                            referrerDeviceId = referrerSnap.str("trustedDeviceId"),
                            referredDeviceId = cleanDeviceId
                        ) &&
                        referrerSnap.str("referredByUid") != cleanPhone
                    ) {
                        cleanRefPhone
                    } else {
                        ""
                    }
                } else {
                    ""
                }

                val initialTxMap = if (welcomeAmount > 0L) {
                    mapOf(
                        "welcome_locked" to mapOf(
                            "type" to "WELCOME_LOCKED",
                            "title" to "Welcome Bonus (Locked)",
                            "direction" to "INFO",
                            "amount" to welcomeAmount,
                            "description" to "Complete your 1st ride within ${validityHours}h to unlock ₹$welcomeAmount into your Bonus Wallet (Ride booking only).",
                            "referenceId" to "welcome_bonus",
                            "createdAt" to ServerValue.TIMESTAMP
                        )
                    )
                } else {
                    emptyMap<String, Any>()
                }

                val payload = mutableMapOf<String, Any>(
                    "userId" to cleanPhone,
                    "name" to cleanName,
                    "phone" to cleanPhone,
                    "totalRides" to 0L,
                    "walletBalance" to 0L,
                    "bonusWalletBalance" to 0L,
                    "lockedBonusBalance" to welcomeAmount,
                    "lockedBonusExpiresAt" to lockedExpiresAt,
                    "hasCompletedFirstRide" to false,
                    "referredByUid" to validReferrerUid,
                    "referralBonusRewarded" to false,
                    "status" to "active",
                    "isSuspended" to false,
                    "suspendReason" to "",
                    "suspendCount" to 0,
                    "createdAt" to ServerValue.TIMESTAMP,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
                if (cleanDeviceId.isNotBlank()) {
                    payload["trustedDeviceId"] = cleanDeviceId
                    payload["trustedDeviceUpdatedAt"] = ServerValue.TIMESTAMP
                    if (cleanDeviceModel.isNotBlank()) {
                        payload["trustedDeviceModel"] = cleanDeviceModel
                    }
                }
                if (initialTxMap.isNotEmpty()) {
                    payload["walletTransactions"] = initialTxMap
                }

                withTimeout(12_000L) {
                    val createUpdates = mutableMapOf<String, Any?>(
                        "users/$cleanPhone" to payload
                    )
                    if (welcomeAmount > 0L && deviceKey.isNotBlank()) {
                        createUpdates["deviceWelcomeClaims/$deviceKey"] = mapOf(
                            "userId" to cleanPhone,
                            "amount" to welcomeAmount,
                            "createdAt" to ServerValue.TIMESTAMP
                        )
                    }
                    if (validReferrerUid.isNotBlank()) {
                        createUpdates["referrals/users/$validReferrerUid/$cleanPhone"] = mapOf(
                            "referrerUid" to validReferrerUid,
                            "referredUid" to cleanPhone,
                            "referredName" to cleanName,
                            "referredPhone" to cleanPhone,
                            "role" to REFERRAL_ROLE_USER,
                            "status" to REFERRAL_STATUS_PENDING,
                            "rewardAmountInr" to 0L,
                            "rewardHours" to 0L,
                            "createdAt" to ServerValue.TIMESTAMP,
                            "expiresAt" to (now + REFERRAL_EXPIRY_WINDOW_MS),
                            "rewardedAt" to 0L,
                            "failedAt" to 0L,
                            "failedReason" to ""
                        )
                    }
                    rootRef.updateChildren(createUpdates).await()
                }
                Result.success(
                    SawariUser(
                        id = cleanPhone,
                        userId = cleanPhone,
                        name = cleanName,
                        phone = cleanPhone,
                        totalRides = 0L,
                        walletBalance = 0L,
                        lockedBonusBalance = welcomeAmount,
                        lockedBonusExpiresAt = lockedExpiresAt,
                        hasCompletedFirstRide = false,
                        referredByUid = validReferrerUid,
                        referralBonusRewarded = false,
                        status = "active",
                        isSuspended = false,
                        trustedDeviceId = cleanDeviceId,
                        createdAt = now,
                        updatedAt = now
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- CAPTAIN & BASE64 KYC OPERATIONS ----

    fun observeCaptain(captainId: String): Flow<SawariCaptain?> =
        observeNode(rtdb.getReference("captains").child(captainId)) { it.toSawariCaptain() }

    fun observeKycRequest(captainId: String): Flow<KycRequest?> =
        observeNode(rtdb.getReference("kyc_requests").child(captainId)) { it.toKycRequest() }

    /**
     * Checks existing Captain approval status or KYC application without creating
     * any node under /captains. A /captains/{id} node is ONLY created when Admin
     * explicitly approves KYC in [adminReviewKyc].
     */
    suspend fun lookupCaptainByPhone(phone: String): Result<CaptainLookupResult> {
        return try {
            val cleanPhone = phone.filter { it.isDigit() }.take(15)
            require(cleanPhone.length in 10..15) { "Valid 10-digit mobile number required" }

            val captainSnap = fetchSnapshotOnce(rtdb.getReference("captains").child(cleanPhone))
            if (captainSnap.exists()) {
                val parsed = captainSnap.toSawariCaptain()
                    ?: return Result.failure(IllegalStateException("Unable to read Captain profile for $cleanPhone."))
                val resolvedCaptain = if (parsed.trustedDeviceId.isBlank() || parsed.name.isBlank()) {
                    val kycSnap = runCatching {
                        fetchSnapshotOnce(rtdb.getReference("kyc_requests").child(cleanPhone))
                    }.getOrNull()
                    val kycDevice = kycSnap?.str("trustedDeviceId").orEmpty()
                    val kycName = kycSnap?.let {
                        it.str("name")
                            .ifBlank { it.str("fullName") }
                            .ifBlank { it.str("captainName") }
                            .ifBlank { it.str("driverName") }
                            .ifBlank { it.str("displayName") }
                    }.orEmpty()
                    if (parsed.name.isBlank() && kycName.isNotBlank()) {
                        runCatching {
                            syncCaptainNameIfMissing(
                                captainId = cleanPhone,
                                name = kycName,
                                syncCaptainNode = true,
                                syncKycNode = true
                            )
                        }
                    }
                    parsed.copy(
                        trustedDeviceId = parsed.trustedDeviceId.ifBlank { kycDevice },
                        name = parsed.name.ifBlank { kycName }
                    )
                } else {
                    parsed
                }
                return Result.success(CaptainLookupResult.Approved(resolvedCaptain))
            }

            val kycSnap = fetchSnapshotOnce(rtdb.getReference("kyc_requests").child(cleanPhone))
            if (kycSnap.exists()) {
                val kyc = kycSnap.toKycRequest()
                    ?: return Result.failure(IllegalStateException("Unable to read KYC application for $cleanPhone."))
                return Result.success(CaptainLookupResult.KycApplication(kyc))
            }

            Result.success(CaptainLookupResult.NotFound)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun ensureDemoCaptainProfile(
        phone: String,
        trustedDeviceId: String,
        trustedDeviceModel: String,
        fallbackName: String = "Sawari Test Captain"
    ): Result<SawariCaptain> {
        return try {
            val cleanPhone = AuthOtpQueueHelper.normalizeIndianPhone(phone)
            require(cleanPhone.length == 10) { "Valid 10-digit mobile number required" }

            val existingSnap = fetchSnapshotOnce(rtdb.getReference("captains").child(cleanPhone))
            if (existingSnap.exists()) {
                val existing = existingSnap.toSawariCaptain()
                if (existing != null) {
                    return Result.success(existing)
                }
            }

            val kycSnap = runCatching {
                fetchSnapshotOnce(rtdb.getReference("kyc_requests").child(cleanPhone))
            }.getOrNull()
            val resolvedName = kycSnap?.str("name")
                ?.ifBlank { kycSnap.str("fullName") }
                ?.ifBlank { fallbackName }
                ?: fallbackName
            val resolvedVehicleType = kycSnap?.str("vehicleType")
                ?.takeIf { it.isNotBlank() }
                ?: VehicleType.BIKE.name
            val resolvedVehicleSubType = kycSnap?.str("vehicleSubType")
                ?.takeIf { it.isNotBlank() }
                ?: VEHICLE_SUBTYPE_STANDARD
            val resolvedVehicleNumber = kycSnap?.str("vehicleNumber")
                ?.takeIf { it.isNotBlank() }
                ?: "UP20DEMO91"

            val now = System.currentTimeMillis()
            val thirtyDaysMs = 30L * 24L * 60L * 60L * 1_000L
            val captainPayload = mapOf<String, Any?>(
                "id" to cleanPhone,
                "userId" to cleanPhone,
                "name" to resolvedName,
                "phone" to cleanPhone,
                "vehicleType" to resolvedVehicleType,
                "vehicleSubType" to resolvedVehicleSubType,
                "vehicleNumber" to resolvedVehicleNumber,
                "kycStatus" to KycStatus.APPROVED.wireValue,
                "status" to "active",
                "isSuspended" to false,
                "isDemoAccount" to true,
                "onlineActive" to false,
                "dutyPassExpiresAt" to (now + thirtyDaysMs),
                "promoWalletBalance" to 0.0,
                "bonusWalletBalance" to 0.0,
                "lat" to BijnorGeoFence.DISTRICT_CENTER.latitude,
                "lng" to BijnorGeoFence.DISTRICT_CENTER.longitude,
                "trustedDeviceId" to trustedDeviceId,
                "trustedDeviceModel" to trustedDeviceModel,
                "createdAt" to ServerValue.TIMESTAMP,
                "updatedAt" to ServerValue.TIMESTAMP
            )
            withTimeout(12_000L) {
                rtdb.getReference("captains").child(cleanPhone).setValue(captainPayload).await()
            }
            Result.success(
                SawariCaptain(
                    id = cleanPhone,
                    userId = cleanPhone,
                    name = resolvedName,
                    phone = cleanPhone,
                    vehicleType = resolvedVehicleType,
                    vehicleSubType = resolvedVehicleSubType,
                    vehicleNumber = resolvedVehicleNumber,
                    kycStatus = KycStatus.APPROVED.wireValue,
                    status = "active",
                    isSuspended = false,
                    onlineActive = false,
                    dutyPassExpiresAt = now + thirtyDaysMs,
                    promoWalletBalance = 0L,
                    promoWalletBalanceExact = 0.0,
                    bonusWalletBalance = 0L,
                    bonusWalletBalanceExact = 0.0,
                    lat = BijnorGeoFence.DISTRICT_CENTER.latitude,
                    lng = BijnorGeoFence.DISTRICT_CENTER.longitude,
                    trustedDeviceId = trustedDeviceId,
                    isDemoAccount = true,
                    createdAt = now,
                    updatedAt = now
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun enqueueAuthOtpRequest(
        normalizedPhone: String,
        role: String,
        otp: String
    ): Result<Unit> {
        return try {
            val cleanPhone = AuthOtpQueueHelper.normalizeIndianPhone(normalizedPhone)
            val cleanOtp = otp.filter { it.isDigit() }
            require(cleanPhone.length == 10) { "Please enter a valid 10-digit mobile number." }
            require(cleanOtp.length == 6) { "Invalid OTP generated." }

            val pushId = rtdb.getReference("sms_gateway_queue").push().key
                ?: "sms_${System.currentTimeMillis()}_${cleanPhone}"
            val updates = mapOf<String, Any?>(
                "auth_otp_requests/$cleanPhone" to AuthOtpQueueHelper.buildAuthOtpRequestPayload(
                    otp = cleanOtp,
                    role = role,
                    nowMillis = System.currentTimeMillis()
                ),
                "sms_gateway_queue/$pushId" to AuthOtpQueueHelper.buildSmsGatewayQueuePayload(
                    normalizedPhone = cleanPhone,
                    otp = cleanOtp,
                    createdAtValue = ServerValue.TIMESTAMP
                )
            )
            withTimeout(12_000L) {
                rootRef.updateChildren(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun verifyAndConsumeAuthOtp(
        normalizedPhone: String,
        enteredOtp: String,
        expectedRole: String
    ): Result<Unit> {
        return try {
            val cleanPhone = AuthOtpQueueHelper.normalizeIndianPhone(normalizedPhone)
            val cleanOtp = enteredOtp.filter { it.isDigit() }
            require(cleanPhone.length == 10) { "Please enter a valid 10-digit mobile number." }
            require(cleanOtp.length == 6) { "Please enter a valid 6-digit OTP." }

            val ref = rtdb.getReference("auth_otp_requests").child(cleanPhone)
            val preCheckSnap = fetchSnapshotOnce(ref)
            if (!preCheckSnap.exists()) {
                return Result.failure(IllegalStateException("OTP not found. Please request a new OTP."))
            }
            val preValidation = AuthOtpQueueHelper.validateOtpRecord(
                enteredOtp = cleanOtp,
                expectedRole = expectedRole,
                storedOtp = preCheckSnap.str("otp"),
                storedRole = preCheckSnap.str("role"),
                verified = preCheckSnap.bool("verified", false),
                expiresAt = preCheckSnap.lng("expiresAt", 0L),
                nowMillis = System.currentTimeMillis()
            )
            if (preValidation is AuthOtpValidationResult.Invalid) {
                return Result.failure(IllegalStateException(preValidation.errorMessage))
            }

            var txError: String? = null
            var nullPassCount = 0
            withTimeout(12_000L) {
                suspendCancellableCoroutine<Unit> { cont ->
                    ref.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) {
                                if (nullPassCount == 0) {
                                    nullPassCount += 1
                                    return Transaction.success(currentData)
                                }
                                txError = "OTP not found. Please request a new OTP."
                                return Transaction.abort()
                            }
                            val storedOtp = currentData.child("otp").value?.toString()
                            val storedRole = currentData.child("role").value?.toString()
                            val verified = currentData.child("verified").getValue(Boolean::class.java)
                            val expiresAt = (currentData.child("expiresAt").value as? Number)?.toLong()
                            val validation = AuthOtpQueueHelper.validateOtpRecord(
                                enteredOtp = cleanOtp,
                                expectedRole = expectedRole,
                                storedOtp = storedOtp,
                                storedRole = storedRole,
                                verified = verified,
                                expiresAt = expiresAt,
                                nowMillis = System.currentTimeMillis()
                            )
                            if (validation is AuthOtpValidationResult.Invalid) {
                                txError = validation.errorMessage
                                return Transaction.abort()
                            }
                            currentData.child("verified").value = true
                            return Transaction.success(currentData)
                        }

                        override fun onComplete(
                            error: DatabaseError?,
                            committed: Boolean,
                            snapshot: DataSnapshot?
                        ) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                !committed -> cont.resumeWithException(
                                    IllegalStateException(txError ?: "Invalid or expired OTP. Please try again.")
                                )
                                else -> cont.resume(Unit)
                            }
                        }
                    })
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUserTrustedDevice(
        userId: String,
        deviceId: String,
        deviceModel: String = ""
    ): Result<Unit> {
        return try {
            val cleanUid = userId.filter { it.isDigit() }.takeLast(10)
            val cleanDeviceId = deviceId.trim().take(80)
            if (cleanUid.length != 10 || cleanDeviceId.isBlank()) {
                return Result.success(Unit)
            }
            val updates = mutableMapOf<String, Any>(
                "trustedDeviceId" to cleanDeviceId,
                "trustedDeviceUpdatedAt" to ServerValue.TIMESTAMP,
                "updatedAt" to ServerValue.TIMESTAMP
            )
            val cleanModel = deviceModel.trim().take(60)
            if (cleanModel.isNotBlank()) {
                updates["trustedDeviceModel"] = cleanModel
            }
            withTimeout(10_000L) {
                rtdb.getReference("users").child(cleanUid).updateChildren(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateCaptainTrustedDevice(
        captainId: String,
        deviceId: String,
        deviceModel: String = "",
        updateCaptainNode: Boolean,
        updateKycNode: Boolean
    ): Result<Unit> {
        return try {
            val cleanUid = captainId.filter { it.isDigit() }.takeLast(10)
            val cleanDeviceId = deviceId.trim().take(80)
            if (cleanUid.length != 10 || cleanDeviceId.isBlank()) {
                return Result.success(Unit)
            }
            val cleanModel = deviceModel.trim().take(60)
            val updates = mutableMapOf<String, Any?>()
            if (updateCaptainNode) {
                updates["captains/$cleanUid/trustedDeviceId"] = cleanDeviceId
                updates["captains/$cleanUid/trustedDeviceUpdatedAt"] = ServerValue.TIMESTAMP
                updates["captains/$cleanUid/updatedAt"] = ServerValue.TIMESTAMP
                if (cleanModel.isNotBlank()) {
                    updates["captains/$cleanUid/trustedDeviceModel"] = cleanModel
                }
            }
            if (updateKycNode) {
                updates["kyc_requests/$cleanUid/trustedDeviceId"] = cleanDeviceId
                updates["kyc_requests/$cleanUid/trustedDeviceUpdatedAt"] = ServerValue.TIMESTAMP
                updates["kyc_requests/$cleanUid/updatedAt"] = ServerValue.TIMESTAMP
                if (cleanModel.isNotBlank()) {
                    updates["kyc_requests/$cleanUid/trustedDeviceModel"] = cleanModel
                }
            }
            if (updates.isNotEmpty()) {
                withTimeout(10_000L) {
                    rootRef.updateChildren(updates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Checks Firebase Realtime Database directly for a registered User or Captain account
     * matching [phone] without requiring OTP. Prioritizes the screen's role via [preferCaptain],
     * and checks the other role if no account exists under the preferred role.
     */
    suspend fun lookupAccountForDirectLogin(
        phone: String,
        preferCaptain: Boolean
    ): Result<DirectLoginLookupResult> {
        return try {
            val cleanPhone = phone.filter { it.isDigit() }.takeLast(10)
            require(cleanPhone.length == 10) { "Please enter a valid 10-digit mobile number." }

            suspend fun fetchUser(): SawariUser? {
                val snap = fetchSnapshotOnce(rtdb.getReference("users").child(cleanPhone))
                return if (snap.exists()) snap.toSawariUser() else null
            }

            suspend fun fetchCaptainPair(): Pair<SawariCaptain?, KycRequest?> {
                val capSnap = fetchSnapshotOnce(rtdb.getReference("captains").child(cleanPhone))
                if (capSnap.exists()) {
                    val captain = capSnap.toSawariCaptain()
                    if (captain != null) {
                        val resolvedCaptain = if (captain.trustedDeviceId.isBlank() || captain.name.isBlank()) {
                            val kycSnap = runCatching {
                                fetchSnapshotOnce(rtdb.getReference("kyc_requests").child(cleanPhone))
                            }.getOrNull()
                            val kycDevice = kycSnap?.str("trustedDeviceId").orEmpty()
                            val kycName = kycSnap?.let {
                                it.str("name")
                                    .ifBlank { it.str("fullName") }
                                    .ifBlank { it.str("captainName") }
                                    .ifBlank { it.str("driverName") }
                                    .ifBlank { it.str("displayName") }
                            }.orEmpty()
                            if (captain.name.isBlank() && kycName.isNotBlank()) {
                                runCatching {
                                    syncCaptainNameIfMissing(
                                        captainId = cleanPhone,
                                        name = kycName,
                                        syncCaptainNode = true,
                                        syncKycNode = true
                                    )
                                }
                            }
                            captain.copy(
                                trustedDeviceId = captain.trustedDeviceId.ifBlank { kycDevice },
                                name = captain.name.ifBlank { kycName }
                            )
                        } else {
                            captain
                        }
                        return resolvedCaptain to null
                    }
                }
                val kycSnap = fetchSnapshotOnce(rtdb.getReference("kyc_requests").child(cleanPhone))
                if (kycSnap.exists()) {
                    val kyc = kycSnap.toKycRequest()
                    if (kyc != null) return null to kyc
                }
                return null to null
            }

            val resolved = if (preferCaptain) {
                val (captain, kyc) = fetchCaptainPair()
                if (captain != null || kyc != null) {
                    resolveDirectLoginAccount(
                        user = null,
                        captain = captain,
                        kyc = kyc,
                        preferCaptain = true
                    )
                } else {
                    resolveDirectLoginAccount(
                        user = fetchUser(),
                        captain = null,
                        kyc = null,
                        preferCaptain = true
                    )
                }
            } else {
                val user = fetchUser()
                if (user != null) {
                    resolveDirectLoginAccount(
                        user = user,
                        captain = null,
                        kyc = null,
                        preferCaptain = false
                    )
                } else {
                    val (captain, kyc) = fetchCaptainPair()
                    resolveDirectLoginAccount(
                        user = null,
                        captain = captain,
                        kyc = kyc,
                        preferCaptain = false
                    )
                }
            }
            Result.success(resolved)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitKycRequest(
        captainId: String,
        name: String,
        phone: String,
        vehicleType: VehicleType,
        vehicleSubType: String = VEHICLE_SUBTYPE_STANDARD,
        vehicleNumber: String,
        aadhaarNumber: String,
        panNumber: String = "",
        dlNumber: String,
        chassisNumber: String = "",
        aadhaarFrontBase64: String,
        aadhaarBackBase64: String,
        panPhotoBase64: String = "",
        dlFrontBase64: String,
        dlBackBase64: String,
        rcPhotoBase64: String,
        evPurchaseBillBase64: String = "",
        captainWithEvPhotoBase64: String = "",
        selfieBase64: String,
        referredByCaptainPhone: String = "",
        trustedDeviceId: String = "",
        trustedDeviceModel: String = ""
    ): Result<Unit> {
        return try {
            require(captainId.isNotBlank()) { "Captain session missing." }
            val normalizedSubType = if (vehicleType == VehicleType.BIKE &&
                vehicleSubType.equals(VEHICLE_SUBTYPE_LOW_SPEED_EV, ignoreCase = true)
            ) VEHICLE_SUBTYPE_LOW_SPEED_EV else VEHICLE_SUBTYPE_STANDARD

            val cleanName = name.trim().take(80)
            val validationError = validateCaptainKycSubmission(
                vehicleType = vehicleType.name,
                vehicleSubType = normalizedSubType,
                vehicleNumber = vehicleNumber,
                aadhaarNumber = aadhaarNumber,
                panNumber = panNumber,
                dlNumber = dlNumber,
                chassisNumber = chassisNumber,
                aadhaarFront = aadhaarFrontBase64,
                aadhaarBack = aadhaarBackBase64,
                panPhoto = panPhotoBase64,
                dlFront = dlFrontBase64,
                dlBack = dlBackBase64,
                rcPhoto = rcPhotoBase64,
                evPurchaseBill = evPurchaseBillBase64,
                captainWithEvPhoto = captainWithEvPhotoBase64,
                selfie = selfieBase64,
                captainName = cleanName
            )
            require(validationError == null) { validationError ?: "Invalid KYC details." }

            val cleanPhone = phone.trim().take(15)
            val cleanVehNo = if (normalizedSubType == VEHICLE_SUBTYPE_LOW_SPEED_EV && vehicleNumber.isBlank()) {
                "EV-NO-PLATE"
            } else {
                vehicleNumber.trim().uppercase().take(24)
            }
            val cleanAadhaar = aadhaarNumber.trim().take(16)
            val cleanPan = panNumber.trim().uppercase().take(16)
            val cleanDl = dlNumber.trim().uppercase().take(24)
            val cleanChassis = chassisNumber.trim().uppercase().take(32)
            val refSettingsSnap = runCatching {
                fetchSnapshotOnce(rtdb.getReference("appConfig").child("referralSettings"))
            }.getOrNull()
            val captainRefEnabled = isCaptainReferralEnabled(refSettingsSnap)
            val cleanDeviceId = trustedDeviceId.trim().take(80)
            val cleanDeviceModel = trustedDeviceModel.trim().take(60)
            val candidateRefCap = normalizeReferralCode(referredByCaptainPhone)
                .takeIf { captainRefEnabled && it.length == 10 && it != captainId }
                .orEmpty()
            val cleanRefCap = if (candidateRefCap.isNotBlank()) {
                val refSnap = runCatching {
                    fetchSnapshotOnce(rtdb.getReference("captains").child(candidateRefCap))
                }.getOrNull()
                if (refSnap?.exists() == true &&
                    !SawariAntiFraudGuard.isSameDeviceReferralAbuse(
                        referrerUid = candidateRefCap,
                        referredUid = captainId,
                        referrerDeviceId = refSnap.str("trustedDeviceId"),
                        referredDeviceId = cleanDeviceId
                    ) &&
                    refSnap.str("referredByCaptainUid") != captainId
                ) {
                    candidateRefCap
                } else {
                    ""
                }
            } else {
                ""
            }

            // Deferred Captain Profile Creation: write ONLY to /kyc_requests/{id}.
            // Do NOT create /captains/{id} until Admin explicitly approves the KYC request.
            val kycMap = mutableMapOf<String, Any>(
                "captainId" to captainId,
                "userId" to captainId,
                "name" to cleanName,
                "fullName" to cleanName,
                "captainName" to cleanName,
                "phone" to cleanPhone,
                "vehicleType" to vehicleType.name,
                "vehicleSubType" to normalizedSubType,
                "vehicleNumber" to cleanVehNo,
                "aadhaarNumber" to cleanAadhaar,
                "panNumber" to cleanPan,
                "dlNumber" to cleanDl,
                "chassisNumber" to cleanChassis,
                "aadhaarFrontBase64" to aadhaarFrontBase64,
                "aadhaarBackBase64" to aadhaarBackBase64,
                "panPhotoBase64" to panPhotoBase64,
                "dlFrontBase64" to dlFrontBase64,
                "dlBackBase64" to dlBackBase64,
                "rcPhotoBase64" to rcPhotoBase64,
                "evPurchaseBillBase64" to evPurchaseBillBase64,
                "captainWithEvPhotoBase64" to captainWithEvPhotoBase64,
                "selfieBase64" to selfieBase64,
                "referredByCaptainUid" to cleanRefCap,
                "status" to KycStatus.PENDING.wireValue,
                "rejectionReason" to "",
                "createdAt" to ServerValue.TIMESTAMP,
                "updatedAt" to ServerValue.TIMESTAMP
            )
            if (cleanDeviceId.isNotBlank()) {
                kycMap["trustedDeviceId"] = cleanDeviceId
                kycMap["trustedDeviceUpdatedAt"] = ServerValue.TIMESTAMP
                if (cleanDeviceModel.isNotBlank()) {
                    kycMap["trustedDeviceModel"] = cleanDeviceModel
                }
            }

            withTimeout(15_000L) {
                val kycUpdates = mutableMapOf<String, Any?>(
                    "kyc_requests/$captainId" to kycMap
                )
                if (cleanRefCap.isNotBlank()) {
                    val nowMs = System.currentTimeMillis()
                    kycUpdates["referrals/captains/$cleanRefCap/$captainId"] = mapOf(
                        "referrerUid" to cleanRefCap,
                        "referredUid" to captainId,
                        "referredName" to cleanName,
                        "referredPhone" to cleanPhone,
                        "role" to REFERRAL_ROLE_CAPTAIN,
                        "status" to REFERRAL_STATUS_PENDING,
                        "rewardAmountInr" to 0L,
                        "rewardHours" to 0L,
                        "createdAt" to ServerValue.TIMESTAMP,
                        "expiresAt" to (nowMs + REFERRAL_EXPIRY_WINDOW_MS),
                        "rewardedAt" to 0L,
                        "failedAt" to 0L,
                        "failedReason" to ""
                    )
                }
                rootRef.updateChildren(kycUpdates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Submits Captain's re-uploaded KYC document(s) requested by Admin.
     * Updates standard Base64 fields on `kyc_requests/{captainId}`, mirrors custom/diff uploads under
     * `reKycUploads/{docId}`, updates optional ID numbers, and marks `reKycStatus = "submitted"`
     * on both `kyc_requests/{captainId}` and `captains/{captainId}` for immediate Admin visibility.
     */
    suspend fun submitCaptainReKycDocuments(
        captain: SawariCaptain,
        uploadedDocs: Map<String, String>,
        updatedIdNumbers: Map<String, String> = emptyMap(),
        hasExistingCaptainNode: Boolean = true,
        resetStatusToPendingOnResubmit: Boolean = false
    ): Result<Unit> {
        return try {
            val captainId = captain.userId.ifBlank { captain.id }.trim()
            require(captainId.isNotBlank()) { "Captain session missing." }
            val validDocs = uploadedDocs.entries
                .mapNotNull { (rawKey, b64) ->
                    val cleanB64 = b64.trim()
                    if (cleanB64.isBlank()) null else Sawari.com.model.sanitizeFirebaseKycDocKey(rawKey) to cleanB64
                }
                .toMap()
            require(validDocs.isNotEmpty()) { "Please upload at least one requested KYC document." }

            val cleanCaptainName = captain.name.trim().take(80)
            val updates = mutableMapOf<String, Any?>(
                "kyc_requests/$captainId/captainId" to captainId,
                "kyc_requests/$captainId/userId" to captainId,
                "kyc_requests/$captainId/phone" to captain.phone.trim().take(15),
                "kyc_requests/$captainId/vehicleType" to captain.vehicleType,
                "kyc_requests/$captainId/vehicleSubType" to captain.vehicleSubType,
                "kyc_requests/$captainId/reKycRequired" to false,
                "kyc_requests/$captainId/reKycStatus" to "submitted",
                "kyc_requests/$captainId/reKycSubmittedDocs" to validDocs.keys.toList(),
                "kyc_requests/$captainId/reKycSubmittedAt" to ServerValue.TIMESTAMP,
                "kyc_requests/$captainId/updatedAt" to ServerValue.TIMESTAMP
            )
            if (cleanCaptainName.isNotBlank()) {
                updates["kyc_requests/$captainId/name"] = cleanCaptainName
                updates["kyc_requests/$captainId/fullName"] = cleanCaptainName
                updates["kyc_requests/$captainId/captainName"] = cleanCaptainName
                if (hasExistingCaptainNode) {
                    updates["captains/$captainId/name"] = cleanCaptainName
                    updates["captains/$captainId/fullName"] = cleanCaptainName
                    updates["captains/$captainId/captainName"] = cleanCaptainName
                }
            }
            if (resetStatusToPendingOnResubmit) {
                updates["kyc_requests/$captainId/status"] = KycStatus.PENDING.wireValue
            }
            if (hasExistingCaptainNode) {
                updates["captains/$captainId/reKycRequired"] = false
                updates["captains/$captainId/reKycStatus"] = "submitted"
                updates["captains/$captainId/reKycSubmittedDocs"] = validDocs.keys.toList()
                updates["captains/$captainId/reKycSubmittedAt"] = ServerValue.TIMESTAMP
                updates["captains/$captainId/updatedAt"] = ServerValue.TIMESTAMP
                if (resetStatusToPendingOnResubmit) {
                    updates["captains/$captainId/kycStatus"] = KycStatus.PENDING.wireValue
                }
            }

            validDocs.forEach { (safeKey, base64Data) ->
                val knownType = Sawari.com.model.KycDocumentType.fromRawOrNull(safeKey)
                if (knownType != null) {
                    updates["kyc_requests/$captainId/${knownType.firebaseBase64Field}"] = base64Data
                    if (knownType == Sawari.com.model.KycDocumentType.SELFIE && hasExistingCaptainNode) {
                        updates["captains/$captainId/selfieBase64"] = base64Data
                    }
                }
                updates["kyc_requests/$captainId/reKycUploads/$safeKey"] = base64Data
            }

            updatedIdNumbers.forEach { (fieldKey, rawVal) ->
                val cleaned = rawVal.trim()
                if (cleaned.isBlank()) return@forEach
                when (fieldKey) {
                    "aadhaarNumber" -> {
                        val digits = cleaned.filter { it.isDigit() }.take(16)
                        if (digits.isNotBlank()) {
                            updates["kyc_requests/$captainId/aadhaarNumber"] = digits
                        }
                    }
                    "panNumber" -> {
                        val pan = cleaned.uppercase().take(16)
                        updates["kyc_requests/$captainId/panNumber"] = pan
                        if (hasExistingCaptainNode) {
                            updates["captains/$captainId/panNumber"] = pan
                        }
                    }
                    "dlNumber" -> {
                        updates["kyc_requests/$captainId/dlNumber"] = cleaned.uppercase().take(24)
                    }
                    "vehicleNumber" -> {
                        val veh = cleaned.uppercase().take(24)
                        updates["kyc_requests/$captainId/vehicleNumber"] = veh
                        updates["captains/$captainId/vehicleNumber"] = veh
                    }
                    "chassisNumber" -> {
                        val ch = cleaned.uppercase().take(32)
                        updates["kyc_requests/$captainId/chassisNumber"] = ch
                        updates["captains/$captainId/chassisNumber"] = ch
                    }
                }
            }

            if (KycStatus.fromRaw(captain.kycStatus) == KycStatus.REJECTED) {
                updates["kyc_requests/$captainId/status"] = KycStatus.PENDING.wireValue
                updates["kyc_requests/$captainId/rejectionReason"] = ""
                updates["captains/$captainId/kycStatus"] = KycStatus.PENDING.wireValue
                updates["captains/$captainId/rejectionReason"] = ""
            }

            withTimeout(15_000L) {
                rootRef.updateChildren(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Backfills a Captain's canonical name fields (`name`, `fullName`, `captainName`)
     * on existing `/captains/{id}` and/or `/kyc_requests/{id}` nodes without creating
     * a `/captains/{id}` node prematurely before Admin approves KYC.
     */
    suspend fun syncCaptainNameIfMissing(
        captainId: String,
        name: String,
        syncCaptainNode: Boolean,
        syncKycNode: Boolean
    ): Result<Unit> {
        return try {
            val cleanId = captainId.trim()
            val cleanName = name.trim().take(80)
            if (cleanId.isBlank() || cleanName.isBlank() || (!syncCaptainNode && !syncKycNode)) {
                return Result.success(Unit)
            }
            val updates = mutableMapOf<String, Any?>()
            if (syncCaptainNode) {
                updates["captains/$cleanId/name"] = cleanName
                updates["captains/$cleanId/fullName"] = cleanName
                updates["captains/$cleanId/captainName"] = cleanName
                updates["captains/$cleanId/updatedAt"] = ServerValue.TIMESTAMP
            }
            if (syncKycNode) {
                updates["kyc_requests/$cleanId/name"] = cleanName
                updates["kyc_requests/$cleanId/fullName"] = cleanName
                updates["kyc_requests/$cleanId/captainName"] = cleanName
                updates["kyc_requests/$cleanId/updatedAt"] = ServerValue.TIMESTAMP
            }
            withTimeout(10_000L) {
                rootRef.updateChildren(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setCaptainOnlineState(
        captain: SawariCaptain,
        goOnline: Boolean,
        lat: Double,
        lng: Double,
        globalFreePassActive: Boolean = false,
        maxNegativeLimitInr: Long = DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
    ): Result<Unit> {
        return try {
            if (goOnline) {
                require(!captain.isEffectivelySuspended) {
                    "Your account is temporarily suspended. Contact Admin Support."
                }
                val normalizedLimit = if (maxNegativeLimitInr > 0L) -maxNegativeLimitInr else maxNegativeLimitInr
                require(!captain.isBelowNegativeWalletLimit(normalizedLimit)) {
                    "Wallet balance (${captain.formattedPromoWalletBalance}) is below the allowed limit (${formatSignedInr(normalizedLimit)}). Please top up before going On-Duty."
                }
                require(!captain.dutyPassPaused) {
                    "Your Duty Pass has been paused by Admin. Please contact Support."
                }
                require(captain.kycStatus == KycStatus.APPROVED.wireValue) {
                    "Complete KYC approval before going online."
                }
                val reKycState = captain.reKycStatus.trim().lowercase()
                require(!captain.reKycRequired && reKycState != "requested" && reKycState != "submitted") {
                    "Complete pending KYC verification before going On-Duty."
                }
            }
            val uid = captain.userId
            val safeCoord = BijnorGeoFence.clampToDistrict(lat, lng)
            val updates = mutableMapOf<String, Any?>(
                "captains/$uid/onlineActive" to goOnline,
                "captains/$uid/lat" to safeCoord.latitude,
                "captains/$uid/lng" to safeCoord.longitude,
                "captains/$uid/updatedAt" to ServerValue.TIMESTAMP
            )
            if (goOnline) {
                updates["active_captains/$uid"] = mapOf(
                    "captainId" to uid,
                    "name" to captain.name,
                    "vehicleType" to captain.vehicleType,
                    "vehicleNumber" to captain.vehicleNumber,
                    "onlineActive" to true,
                    "lat" to safeCoord.latitude,
                    "lng" to safeCoord.longitude,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
            } else {
                updates["active_captains/$uid"] = null
            }
            rootRef.updateChildren(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Checks live Firebase `rides` once to see if [captainUid] currently has any active ride
     * in progress. Used to guarantee idle Captains ALWAYS start OFFLINE on login / app open
     * without ever interrupting a Captain who is mid-ride.
     */
    suspend fun hasCaptainActiveRideOnce(captainUid: String): Boolean {
        return try {
            val snap = withTimeout(10_000L) {
                rtdb.getReference("rides")
                    .orderByChild("captainUid")
                    .equalTo(captainUid)
                    .get()
                    .await()
            }
            snap.children.any { ch -> ch.toSawariRide()?.isRideInProgress() == true }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    suspend fun updateCaptainLocation(
        captain: SawariCaptain,
        lat: Double,
        lng: Double,
        bearingDeg: Double? = null,
        activeRideId: String? = null
    ): Result<Unit> {
        return try {
            val uid = captain.userId
            val safeCoord = BijnorGeoFence.clampToDistrict(lat, lng)
            val safeBearing = bearingDeg?.takeIf { !it.isNaN() && !it.isInfinite() }
            val updates = mutableMapOf<String, Any?>(
                "captains/$uid/lat" to safeCoord.latitude,
                "captains/$uid/lng" to safeCoord.longitude,
                "captains/$uid/updatedAt" to ServerValue.TIMESTAMP
            )
            if (safeBearing != null) {
                updates["captains/$uid/bearingDeg"] = safeBearing
            }
            if (captain.onlineActive) {
                val activeEntry = mutableMapOf<String, Any?>(
                    "captainId" to uid,
                    "name" to captain.name,
                    "vehicleType" to captain.vehicleType,
                    "vehicleNumber" to captain.vehicleNumber,
                    "onlineActive" to true,
                    "lat" to safeCoord.latitude,
                    "lng" to safeCoord.longitude,
                    "updatedAt" to ServerValue.TIMESTAMP
                )
                if (safeBearing != null) {
                    activeEntry["bearingDeg"] = safeBearing
                }
                updates["active_captains/$uid"] = activeEntry
            }
            if (!activeRideId.isNullOrBlank()) {
                updates["rides/$activeRideId/captainLat"] = safeCoord.latitude
                updates["rides/$activeRideId/captainLng"] = safeCoord.longitude
                updates["rides/$activeRideId/captainLocationUpdatedAt"] = ServerValue.TIMESTAMP
                if (safeBearing != null) {
                    updates["rides/$activeRideId/captainBearingDeg"] = safeBearing
                }
            }
            rootRef.updateChildren(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- LIVE MAP & RIDE OPERATIONS ----

    fun observeOnlineCaptains(): Flow<List<ActiveCaptain>> =
        observeNode(rtdb.getReference("active_captains")) { snap ->
            snap.children.mapNotNull { it.toActiveCaptain() }
        }

    fun observeUserRides(userId: String): Flow<List<SawariRide>> =
        observeNode(rtdb.getReference("rides")) { snap ->
            snap.children.mapNotNull { it.toSawariRide() }
                .filter { it.passengerUid == userId }
                .sortedByDescending { it.createdAt }
        }

    fun observeUserDispatchRequests(userId: String): Flow<List<DispatchRequest>> =
        observeNode(rtdb.getReference("dispatch_requests")) { snap ->
            snap.children.mapNotNull { it.toDispatchRequest() }
                .filter { it.passengerUid == userId && it.claimedBy.isBlank() }
                .sortedByDescending { it.createdAt }
        }

    fun observeOpenDispatchRequests(): Flow<List<DispatchRequest>> =
        observeNode(rtdb.getReference("dispatch_requests")) { snap ->
            snap.children.mapNotNull { it.toDispatchRequest() }
                .filter { it.claimedBy.isBlank() }
                .sortedByDescending { it.createdAt }
        }

    fun observeCaptainRides(captainId: String): Flow<List<SawariRide>> =
        observeNode(rtdb.getReference("rides")) { snap ->
            snap.children.mapNotNull { it.toSawariRide() }
                .filter { it.captainUid == captainId }
                .sortedByDescending { it.createdAt }
        }

    /**
     * Conditional Ride Logging + Deferred Usable Wallet Payment (OTP-Verified):
     * - Enforces appConfig/operationsSettings/acceptingNewRideBookings.
     * - Uses live Admin FareSettings (Bike/Auto base & per-km rates + Surge %).
     * - If useWallet=true, calculates the planned wallet split from usable walletBalance
     *   (never touches lockedBonusBalance) WITHOUT deducting balance yet.
     *   Actual wallet deduction & ledger entry happen ONLY when Captain verifies the OTP
     *   and starts the ride (preventing junk debit/refund entries on cancelled searches).
     */
    suspend fun createDispatchRequest(
        passenger: SawariUser,
        vehicleType: VehicleType,
        pickupAddress: String,
        pickupLat: Double,
        pickupLng: Double,
        dropAddress: String,
        dropLat: Double,
        dropLng: Double,
        routeDistanceKm: Double? = null,
        appliedPromo: UserPromo? = null,
        fareSettings: FareSettings = FareSettings(),
        operationsSettings: OperationsSettings = OperationsSettings(),
        useWallet: Boolean = false,
        bookingCategory: BookingCategory = BookingCategory.fromRaw(null, vehicleType.name),
        seatsCount: Int = 1,
        extraTipInr: Long = 0L
    ): Result<String> {
        return try {
            require(!passenger.isEffectivelySuspended) { "Your account is temporarily suspended." }
            val nowMs = System.currentTimeMillis()
            // Anti-Fraud: Prevent duplicate active bookings & rapid book-and-cancel farming loops
            runCatching {
                val userRidesSnap = fetchSnapshotOnce(
                    rtdb.getReference("rides").orderByChild("passengerUid").equalTo(passenger.userId)
                )
                val recentCancelTimestamps = mutableListOf<Long>()
                userRidesSnap.children.forEach { child ->
                    val r = child.toSawariRide() ?: return@forEach
                    if (r.isRideInProgress()) {
                        throw IllegalStateException("You already have an active ride in progress.")
                    }
                    if (r.status == RideStatus.CANCELLED.wireValue &&
                        r.cancelledBy.equals("USER", ignoreCase = true)
                    ) {
                        val cancelTs = maxOf(r.cancelledAt, r.updatedAt, r.createdAt)
                        if (cancelTs > 0L) recentCancelTimestamps += cancelTs
                    }
                }
                SawariAntiFraudGuard.evaluateCancelFarmingCooldown(
                    recentCancelledTimestampsMs = recentCancelTimestamps,
                    nowMillis = nowMs
                )?.let { cooldownErr ->
                    throw IllegalStateException(cooldownErr)
                }
            }.onFailure { err ->
                if (err is IllegalStateException) throw err
            }

            val liveOpsSnap = runCatching {
                fetchSnapshotOnce(rtdb.getReference("appConfig").child("operationsSettings"))
            }.getOrNull()
            val liveAccepting = liveOpsSnap?.bool("acceptingNewRideBookings", operationsSettings.acceptingNewRideBookings)
                ?: operationsSettings.acceptingNewRideBookings
            require(liveAccepting) {
                "New ride bookings are temporarily paused by Sawari Admin. Please try again shortly."
            }
            require(BijnorGeoFence.isInsideBijnorBounds(pickupLat, pickupLng)) {
                "Pickup must be inside Bijnor District boundary."
            }
            require(BijnorGeoFence.isInsideBijnorBounds(dropLat, dropLng)) {
                "Drop-off must be inside Bijnor District boundary."
            }
            val livePlatformFeeInr = (liveOpsSnap?.lng("platformFeeInr", operationsSettings.effectivePlatformFeeInr)
                ?: operationsSettings.effectivePlatformFeeInr).coerceAtLeast(0L)
            val liveDispatchRadiusKm = (liveOpsSnap?.dbl("autoDispatchRadiusKm", operationsSettings.effectiveDispatchRadiusKm)
                ?: operationsSettings.effectiveDispatchRadiusKm)
                .coerceIn(Sawari.com.model.MIN_AUTO_DISPATCH_RADIUS_KM, Sawari.com.model.MAX_AUTO_DISPATCH_RADIUS_KM)
            val distanceKm = routeDistanceKm ?: BijnorGeoFence.calculateRoadDistanceKm(
                pickupLat, pickupLng, dropLat, dropLng
            )
            val effectiveSeats = if (bookingCategory.isSharing) seatsCount.coerceIn(1, bookingCategory.maxSeats) else 1
            val detailedFare = BijnorGeoFence.calculateDetailedSlabFare(
                category = bookingCategory,
                distanceKm = distanceKm,
                seatsCount = effectiveSeats,
                fareSettings = fareSettings,
                platformFeeInr = livePlatformFeeInr
            )
            val baseRideFareInr = detailedFare.rideSubtotalInr
            // Re-verify applied promo live in Firebase RTDB so disabled/expired promos cannot be used from stale UI
            val verifiedPromo = if (appliedPromo != null && appliedPromo.id.isNotBlank()) {
                runCatching {
                    val livePromoSnap = fetchSnapshotOnce(rtdb.getReference("userPromos").child(appliedPromo.id))
                    if (livePromoSnap.exists() && livePromoSnap.bool("isActive", false)) {
                        UserPromo(
                            id = appliedPromo.id,
                            code = livePromoSnap.str("code", appliedPromo.code),
                            discountType = livePromoSnap.str("discountType", appliedPromo.discountType),
                            discountValue = livePromoSnap.lng("discountValue", appliedPromo.discountValue).coerceAtLeast(0L),
                            maxDiscountInr = livePromoSnap.lng("maxDiscountInr", appliedPromo.maxDiscountInr).coerceAtLeast(0L),
                            minRideFare = livePromoSnap.lng("minRideFare", appliedPromo.minRideFare).coerceAtLeast(0L),
                            description = livePromoSnap.str("description", appliedPromo.description),
                            isActive = true
                        )
                    } else null
                }.getOrNull()
            } else null
            val discountInr = verifiedPromo?.calculateDiscount(baseRideFareInr) ?: 0L
            val safeExtraTip = clampPassengerTipInr(extraTipInr)
            val originalTotalFareInr = baseRideFareInr + livePlatformFeeInr + safeExtraTip
            val finalPayableFare = (baseRideFareInr - discountInr).coerceAtLeast(0L) + livePlatformFeeInr + safeExtraTip
            val captainEarningWithExtra = baseRideFareInr + safeExtraTip
            val appliedCode = if (discountInr > 0L) verifiedPromo?.code.orEmpty() else ""
            val etaMinutes = BijnorGeoFence.calculateEtaMinutes(bookingCategory.captainVehicleType, distanceKm)

            // Verify live usable balance (Bonus Wallet + Main Wallet) from Firebase to calculate planned split (deducted only on OTP verification)
            val (plannedWalletAmount, cashToPay) = if (useWallet && finalPayableFare > 0L) {
                val userSnap = fetchSnapshotOnce(rtdb.getReference("users").child(passenger.userId))
                val liveMainBalance = userSnap.lng("walletBalance", 0L).coerceAtLeast(0L)
                val liveBonusBalance = userSnap.lng("bonusWalletBalance", 0L).coerceAtLeast(0L)
                val liveUsableBalance = liveMainBalance + liveBonusBalance
                calculateWalletPaymentSplit(
                    payableFareInr = finalPayableFare,
                    usableWalletBalanceInr = liveUsableBalance,
                    useWallet = true
                )
            } else {
                0L to finalPayableFare
            }
            val wantsWalletPayment = useWallet && plannedWalletAmount > 0L

            val cleanPickup = BijnorGeoFence.sanitizeLocationLabel(
                rawLabel = pickupAddress.take(200),
                lat = pickupLat,
                lng = pickupLng,
                isPickup = true
            )
            val cleanDrop = BijnorGeoFence.sanitizeLocationLabel(
                rawLabel = dropAddress.take(200),
                lat = dropLat,
                lng = dropLng,
                isPickup = false
            )

            val reqRef = rtdb.getReference("dispatch_requests").push()
            val reqId = reqRef.key ?: throw IllegalStateException("Failed to generate dispatch ID")
            reqRef.onDisconnect().removeValue()

            val updates = mutableMapOf<String, Any?>(
                "dispatch_requests/$reqId" to mapOf(
                    "passengerUid" to passenger.userId,
                    "passengerName" to passenger.name.take(80),
                    "passengerPhone" to passenger.phone.ifBlank { passenger.userId }.take(15),
                    "vehicleType" to bookingCategory.captainVehicleType.name,
                    "bookingCategory" to bookingCategory.name,
                    "seatsCount" to effectiveSeats,
                    "pickupAddress" to cleanPickup,
                    "pickupLat" to pickupLat,
                    "pickupLng" to pickupLng,
                    "dropAddress" to cleanDrop,
                    "dropLat" to dropLat,
                    "dropLng" to dropLng,
                    "distanceKm" to distanceKm,
                    "etaMinutes" to etaMinutes,
                    "originalFareInr" to originalTotalFareInr,
                    "discountInr" to discountInr,
                    "promoCode" to appliedCode,
                    "fareInr" to finalPayableFare,
                    "baseFareInr" to detailedFare.baseFareInr,
                    "distanceChargeInr" to detailedFare.distanceChargeInr,
                    "platformFeeInr" to livePlatformFeeInr,
                    "captainEarningInr" to captainEarningWithExtra,
                    "extraTipInr" to safeExtraTip,
                    "dispatchRadiusKm" to liveDispatchRadiusKm,
                    "useWallet" to wantsWalletPayment,
                    "walletPaidAmount" to plannedWalletAmount,
                    "cashToPay" to cashToPay,
                    "walletDeducted" to false,
                    "walletRefunded" to false,
                    "claimedBy" to "",
                    "createdAt" to ServerValue.TIMESTAMP
                )
            )

            val extraTitleSuffix = if (safeExtraTip > 0L) " (+₹$safeExtraTip Extra)" else ""
            updates["pushNotifications/captain_dispatch/$reqId"] = buildPushEventMap(
                type = "incoming_ride",
                title = "New Sawari Ride • Your Earning ₹$captainEarningWithExtra$extraTitleSuffix",
                body = "Pickup: $cleanPickup -> Drop: $cleanDrop (Total ₹$finalPayableFare incl. ₹$livePlatformFeeInr Platform Fee)",
                channelId = Sawari.com.model.NOTIFICATION_CHANNEL_RIDE_ALERTS,
                dispatchId = reqId
            )

            withTimeout(12_000L) {
                rootRef.updateChildren(updates).await()
            }
            Result.success(reqId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateDispatchExtraTip(
        requestId: String,
        passengerUid: String,
        extraTipInr: Long
    ): Result<Long> {
        return try {
            require(requestId.isNotBlank()) { "Invalid ride request." }
            val safeExtraTip = clampPassengerTipInr(extraTipInr)
            val liveUsableBalance = if (passengerUid.isNotBlank()) {
                runCatching {
                    val userSnap = fetchSnapshotOnce(rtdb.getReference("users").child(passengerUid))
                    val mainBal = userSnap.lng("walletBalance", 0L).coerceAtLeast(0L)
                    val bonusBal = userSnap.lng("bonusWalletBalance", 0L).coerceAtLeast(0L)
                    mainBal + bonusBal
                }.getOrDefault(0L)
            } else 0L

            val reqRef = rtdb.getReference("dispatch_requests").child(requestId)
            val updatedTip: Long = withTimeout(12_000L) {
                suspendCancellableCoroutine { cont ->
                    reqRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.success(currentData)
                            val claimedBy = currentData.child("claimedBy").getValue(String::class.java).orEmpty()
                            if (claimedBy.isNotBlank()) return Transaction.abort()
                            val ownerUid = currentData.child("passengerUid").getValue(String::class.java).orEmpty()
                            if (passengerUid.isNotBlank() && ownerUid.isNotBlank() && ownerUid != passengerUid) {
                                return Transaction.abort()
                            }
                            val oldExtra = (currentData.child("extraTipInr").value as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
                            val currentCaptainEarning = (currentData.child("captainEarningInr").value as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
                            val platformFee = (currentData.child("platformFeeInr").value as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
                            val discount = (currentData.child("discountInr").value as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
                            val currentOriginal = (currentData.child("originalFareInr").value as? Number)?.toLong()?.coerceAtLeast(0L) ?: 0L
                            val baseRideFare = if (currentCaptainEarning > 0L) {
                                (currentCaptainEarning - oldExtra).coerceAtLeast(0L)
                            } else {
                                (currentOriginal - platformFee - oldExtra).coerceAtLeast(0L)
                            }
                            val useWallet = (currentData.child("useWallet").value as? Boolean) == true
                            val amounts = Sawari.com.model.computeDispatchAmountsWithExtraTip(
                                baseRideFareInr = baseRideFare,
                                platformFeeInr = platformFee,
                                discountInr = discount,
                                extraTipInr = safeExtraTip,
                                usableWalletBalanceInr = liveUsableBalance,
                                useWallet = useWallet
                            )
                            currentData.child("extraTipInr").value = amounts.extraTipInr
                            currentData.child("originalFareInr").value = amounts.originalFareInr
                            currentData.child("fareInr").value = amounts.payableFareInr
                            currentData.child("captainEarningInr").value = amounts.captainEarningInr
                            currentData.child("walletPaidAmount").value = amounts.walletPaidAmount
                            currentData.child("cashToPay").value = amounts.cashToPay
                            return Transaction.success(currentData)
                        }

                        override fun onComplete(
                            error: DatabaseError?,
                            committed: Boolean,
                            currentData: DataSnapshot?
                        ) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                !committed -> cont.resumeWithException(
                                    IllegalStateException("Ride was already accepted by a Captain.")
                                )
                                else -> {
                                    val savedTip = currentData?.lng("extraTipInr", safeExtraTip) ?: safeExtraTip
                                    cont.resume(savedTip)
                                }
                            }
                        }
                    })
                }
            }
            Result.success(updatedTip)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Cancels a searching dispatch request by deleting the ephemeral node completely.
     * For deferred-wallet bookings (walletDeducted=false), no money was deducted yet so zero
     * wallet adjustments or refund ledger entries are created.
     * Safely refunds only legacy pre-deducted dispatch requests (walletDeducted=true).
     */
    suspend fun cancelDispatchRequest(requestId: String): Result<Long> {
        return try {
            val reqRef = rtdb.getReference("dispatch_requests").child(requestId)
            reqRef.onDisconnect().cancel()

            // Atomically claim cancellation via RTDB transaction so a simultaneous Captain accept
            // can NEVER both create a ride AND trigger a duplicate wallet refund.
            val claimedSnap: DataSnapshot? = withTimeout(12_000L) {
                suspendCancellableCoroutine { cont ->
                    reqRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.success(currentData)
                            val claimedBy = currentData.child("claimedBy").getValue(String::class.java).orEmpty()
                            if (claimedBy.isNotBlank()) {
                                return Transaction.abort()
                            }
                            currentData.child("claimedBy").value = "CANCELLED_BY_USER"
                            return Transaction.success(currentData)
                        }

                        override fun onComplete(error: DatabaseError?, committed: Boolean, currentData: DataSnapshot?) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                !committed -> cont.resume(null)
                                else -> cont.resume(currentData)
                            }
                        }
                    })
                }
            }
            if (claimedSnap == null || !claimedSnap.exists()) {
                return Result.success(0L)
            }
            val dispatch = claimedSnap.toDispatchRequest()

            val refundAmount = if (dispatch != null && dispatch.passengerUid.isNotBlank()) {
                resolvePreOtpCancelWalletRefundInr(
                    walletPaidAmountInr = dispatch.walletPaidAmount,
                    walletDeducted = dispatch.walletDeducted,
                    walletRefunded = dispatch.walletRefunded
                )
            } else {
                0L
            }

            val updates = mutableMapOf<String, Any?>(
                "dispatch_requests/$requestId" to null
            )
            if (refundAmount > 0L && dispatch != null) {
                updates["users/${dispatch.passengerUid}/walletBalance"] = ServerValue.increment(refundAmount)
                updates["users/${dispatch.passengerUid}/updatedAt"] = ServerValue.TIMESTAMP
                updates["users/${dispatch.passengerUid}/walletTransactions/refund_disp_$requestId"] = mapOf(
                    "type" to "RIDE_CANCELLED_REFUND",
                    "title" to "Ride Cancelled Refund",
                    "direction" to "CREDIT",
                    "amount" to refundAmount,
                    "description" to "Instant wallet refund for cancelled ride search (#${requestId.takeLast(6)})",
                    "referenceId" to requestId,
                    "createdAt" to ServerValue.TIMESTAMP
                )
            }

            withTimeout(12_000L) {
                rootRef.updateChildren(updates).await()
            }
            Result.success(refundAmount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Atomically claims an open dispatch request and ONLY THEN initializes the ride
     * record under /rides/{rideId} in ACCEPTED state while carrying walletPaidAmount & cashToPay.
     * Blocks self-booking by the same user phone OR same physical device.
     */
    suspend fun acceptDispatchRequest(
        request: DispatchRequest,
        captain: SawariCaptain,
        globalFreePassActive: Boolean = false,
        maxNegativeLimitInr: Long = DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
    ): Result<String> {
        return try {
            require(!captain.isEffectivelySuspended) {
                "Your account is temporarily suspended. You cannot accept new rides."
            }
            val normalizedLimit = if (maxNegativeLimitInr > 0L) -maxNegativeLimitInr else maxNegativeLimitInr
            require(!captain.isBelowNegativeWalletLimit(normalizedLimit)) {
                "Wallet balance (${captain.formattedPromoWalletBalance}) is below the allowed limit (${formatSignedInr(normalizedLimit)}). Please top up before accepting rides."
            }
            require(captain.kycStatus == KycStatus.APPROVED.wireValue) {
                "Verified KYC required to accept rides."
            }
            // Anti-Fraud: Block Captain from accepting their own ride (same phone OR same physical device)
            val passengerDeviceId = if (request.passengerUid.isNotBlank()) {
                runCatching {
                    fetchSnapshotOnce(
                        rtdb.getReference("users").child(request.passengerUid).child("trustedDeviceId")
                    ).value?.toString().orEmpty().trim()
                }.getOrDefault("")
            } else {
                ""
            }
            require(
                !SawariAntiFraudGuard.isSelfBookingAttempt(
                    passengerUid = request.passengerUid,
                    passengerPhone = request.passengerPhone,
                    passengerDeviceId = passengerDeviceId,
                    captainUid = captain.userId,
                    captainPhone = captain.phone,
                    captainDeviceId = captain.trustedDeviceId
                )
            ) {
                "Self-booking from your own account or device is not allowed."
            }
            val reqRef = rtdb.getReference("dispatch_requests").child(request.id)
            suspendCancellableCoroutine { cont ->
                reqRef.runTransaction(object : Transaction.Handler {
                    override fun doTransaction(currentData: MutableData): Transaction.Result {
                        if (currentData.value == null) {
                            return Transaction.success(currentData)
                        }
                        val claimedBy = currentData.child("claimedBy").getValue(String::class.java).orEmpty()
                        if (claimedBy.isNotBlank()) {
                            return Transaction.abort()
                        }
                        currentData.child("claimedBy").value = captain.userId
                        return Transaction.success(currentData)
                    }

                    override fun onComplete(
                        error: DatabaseError?,
                        committed: Boolean,
                        currentData: DataSnapshot?
                    ) {
                        if (!cont.isActive) return
                        if (error != null) {
                            cont.resumeWithException(error.toException())
                        } else if (!committed || currentData?.child("claimedBy")?.getValue(String::class.java) != captain.userId) {
                            cont.resumeWithException(IllegalStateException("Request was already accepted or cancelled."))
                        } else {
                            cont.resume(Unit)
                        }
                    }
                })
            }

            val rideId = rtdb.getReference("rides").push().key
                ?: throw IllegalStateException("Failed to generate ride ID")
            val rideOtp = generateFourDigitOtp()
            val passengerFcmToken = if (request.passengerUid.isNotBlank()) {
                runCatching {
                    fetchSnapshotOnce(
                        rtdb.getReference("users").child(request.passengerUid).child("fcmToken")
                    ).value?.toString().orEmpty().trim()
                }.getOrDefault("")
            } else {
                ""
            }
            val hasCaptainCoords = captain.lat != 0.0 &&
                captain.lng != 0.0 &&
                BijnorGeoFence.isInsideBijnorBounds(captain.lat, captain.lng)
            val initialCapCoord = if (hasCaptainCoords) {
                BijnorGeoFence.clampToDistrict(captain.lat, captain.lng)
            } else {
                null
            }
            val acceptedRideMap = mapOf(
                "passengerUid" to request.passengerUid,
                "passengerName" to request.passengerName.take(80),
                "passengerPhone" to request.passengerPhone.ifBlank { request.passengerUid }.take(15),
                "captainUid" to captain.userId,
                "captainName" to captain.name.take(80),
                "captainPhone" to captain.phone.ifBlank { captain.userId }.take(15),
                "bookingCategory" to request.bookingCategory,
                "seatsCount" to request.seatsCount.coerceAtLeast(1),
                "captainVehicleNumber" to captain.vehicleNumber.take(24),
                "captainSelfieBase64" to captain.selfieBase64,
                "captainLat" to (initialCapCoord?.latitude ?: 0.0),
                "captainLng" to (initialCapCoord?.longitude ?: 0.0),
                "captainLocationUpdatedAt" to if (initialCapCoord != null) ServerValue.TIMESTAMP else 0L,
                "vehicleType" to request.vehicleType,
                "pickupAddress" to request.pickupAddress,
                "pickupLat" to request.pickupLat,
                "pickupLng" to request.pickupLng,
                "dropAddress" to request.dropAddress,
                "dropLat" to request.dropLat,
                "dropLng" to request.dropLng,
                "distanceKm" to request.distanceKm,
                "etaMinutes" to request.etaMinutes,
                "originalFareInr" to request.totalRideFareInr,
                "discountInr" to request.discountInr,
                "promoCode" to request.promoCode,
                "fareInr" to request.fareInr,
                "baseFareInr" to request.baseFareInr,
                "distanceChargeInr" to request.distanceChargeInr,
                "platformFeeInr" to request.platformFeeInr,
                "captainEarningInr" to request.effectiveCaptainEarningInr,
                "extraTipInr" to request.extraTipInr,
                "tipInr" to 0L,
                "useWallet" to (request.useWallet || request.walletPaidAmount > 0L),
                "walletPaidAmount" to request.walletPaidAmount,
                "cashToPay" to request.effectiveCashToPayInr,
                "walletDeducted" to request.walletDeducted,
                "walletRefunded" to false,
                "emergencyEnded" to false,
                "emergencyEndReason" to "",
                "flaggedForAdminReview" to false,
                "rideOtp" to rideOtp,
                "status" to RideStatus.ACCEPTED.wireValue,
                "paymentMethod" to "",
                "rating" to 0L,
                "createdAt" to ServerValue.TIMESTAMP,
                "updatedAt" to ServerValue.TIMESTAMP
            )

            val acceptUpdates = mutableMapOf<String, Any?>(
                "rides/$rideId" to acceptedRideMap,
                "dispatch_requests/${request.id}" to null
            )
            if (request.passengerUid.isNotBlank()) {
                acceptUpdates["pushNotifications/users/${request.passengerUid}/accepted_$rideId"] = buildPushEventMap(
                    type = "ride_otp",
                    title = RIDE_OTP_NOTIFICATION_TITLE,
                    body = formatRideOtpNotificationBody(rideOtp),
                    channelId = NOTIFICATION_CHANNEL_OTP,
                    rideId = rideId,
                    targetFcmToken = passengerFcmToken,
                    priority = "high",
                    otp = rideOtp
                )
            }

            withTimeout(12_000L) {
                rootRef.updateChildren(acceptUpdates).await()
            }
            Result.success(rideId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun rejectDispatchRequest(requestId: String, captainId: String): Result<Unit> {
        return try {
            rtdb.getReference("dispatch_requests").child(requestId).updateChildren(
                mapOf("rejectedBy/$captainId" to true)
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Marks that the Captain has arrived at the pickup point and begins the live free waiting countdown.
     */
    suspend fun markCaptainArrivedAtPickup(
        rideId: String,
        freeWaitingMinutes: Long = 3L,
        waitingChargePerMin: Long = 2L
    ): Result<Unit> {
        return try {
            val rideSnap = fetchSnapshotOnce(rtdb.getReference("rides").child(rideId))
            val existingArrived = rideSnap.lng("arrivedAtPickupAt", 0L)
            if (existingArrived > 0L) {
                return Result.success(Unit)
            }
            val nowMillis = System.currentTimeMillis()
            val passengerUid = rideSnap.str("passengerUid")
            val rideOtp = rideSnap.str("rideOtp").trim()
            val captainName = rideSnap.str("captainName").ifBlank { "Your Captain" }
            val arrivedUpdates = mutableMapOf<String, Any?>(
                "rides/$rideId/arrivedAtPickupAt" to nowMillis,
                "rides/$rideId/freeWaitingMinutes" to freeWaitingMinutes.coerceAtLeast(1L),
                "rides/$rideId/waitingChargeRatePerMin" to waitingChargePerMin.coerceAtLeast(0L),
                "rides/$rideId/updatedAt" to ServerValue.TIMESTAMP
            )
            if (passengerUid.isNotBlank()) {
                val passengerFcmToken = runCatching {
                    fetchSnapshotOnce(
                        rtdb.getReference("users").child(passengerUid).child("fcmToken")
                    ).value?.toString().orEmpty().trim()
                }.getOrDefault("")
                arrivedUpdates["pushNotifications/users/$passengerUid/arrived_$rideId"] = buildPushEventMap(
                    type = if (rideOtp.length == 4) "ride_otp" else "captain_arrived",
                    title = RIDE_OTP_NOTIFICATION_TITLE,
                    body = if (rideOtp.length == 4) {
                        "$captainName pickup par pahunch gaye hain. ${formatRideOtpNotificationBody(rideOtp)}"
                    } else {
                        "$captainName has reached your pickup point. Share your 4-digit Ride OTP to start."
                    },
                    channelId = NOTIFICATION_CHANNEL_OTP,
                    rideId = rideId,
                    targetFcmToken = passengerFcmToken,
                    priority = "high",
                    otp = rideOtp
                )
            }
            rootRef.updateChildren(arrivedUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    data class OtpRideStartOutcome(
        val waitingChargeInr: Long,
        val walletDeductedInr: Long,
        val cashToPayInr: Long
    )

    /**
     * Verifies the 4-digit ride start OTP, locks in any overtime waiting fee,
     * and atomically deducts the passenger's selected Sawari Wallet fare RIGHT HERE
     * when the ride is confirmed ready to start (never at booking time).
     */
    suspend fun startRideWithOtp(
        ride: SawariRide,
        enteredOtp: String,
        freeWaitingMinutes: Long = ride.freeWaitingMinutes,
        waitingChargePerMin: Long = ride.waitingChargeRatePerMin
    ): Result<OtpRideStartOutcome> {
        return try {
            val rideRef = rtdb.getReference("rides").child(ride.id)
            val liveRideSnap = fetchSnapshotOnce(rideRef)
            val liveRide = liveRideSnap.toSawariRide() ?: ride

            val expectedOtp = liveRide.rideOtp.trim().ifBlank { ride.rideOtp.trim() }
            require(validateFourDigitPickupOtp(expectedOtp, enteredOtp)) {
                "Invalid OTP"
            }

            if (liveRide.status == RideStatus.CANCELLED.wireValue) {
                return Result.failure(IllegalStateException("This ride was cancelled and cannot be started."))
            }

            // Idempotency guard: never double-deduct wallet if ride was already started
            if (liveRide.status == RideStatus.ONGOING.wireValue ||
                liveRide.status == RideStatus.REACHED_DROP.wireValue ||
                liveRide.status == RideStatus.AWAITING_PAYMENT.wireValue ||
                liveRide.status == RideStatus.COMPLETED.wireValue
            ) {
                return Result.success(
                    OtpRideStartOutcome(
                        waitingChargeInr = liveRide.waitingChargeInr,
                        walletDeductedInr = 0L,
                        cashToPayInr = liveRide.effectiveCashToPayInr
                    )
                )
            }

            // Atomically lock transition ACCEPTED -> ONGOING via RTDB transaction so concurrent calls
            // can NEVER deduct the passenger's wallet twice.
            val nowMillis = System.currentTimeMillis()
            val lockCommitted: Boolean = withTimeout(12_000L) {
                suspendCancellableCoroutine { cont ->
                    rideRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.success(currentData)
                            val st = currentData.child("status").getValue(String::class.java).orEmpty()
                            if (st != RideStatus.ACCEPTED.wireValue) {
                                return Transaction.abort()
                            }
                            currentData.child("status").value = RideStatus.ONGOING.wireValue
                            currentData.child("rideStartedAt").value = nowMillis
                            return Transaction.success(currentData)
                        }

                        override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                else -> cont.resume(committed)
                            }
                        }
                    })
                }
            }
            if (!lockCommitted) {
                val refreshed = fetchSnapshotOnce(rideRef).toSawariRide() ?: liveRide
                if (refreshed.status == RideStatus.CANCELLED.wireValue) {
                    return Result.failure(IllegalStateException("This ride was cancelled and cannot be started."))
                }
                return Result.success(
                    OtpRideStartOutcome(
                        waitingChargeInr = refreshed.waitingChargeInr,
                        walletDeductedInr = 0L,
                        cashToPayInr = refreshed.effectiveCashToPayInr
                    )
                )
            }
            val lockedWaitingCharge = if (liveRide.arrivedAtPickupAt > 0L && liveRide.waitingChargeInr == 0L) {
                liveRide.calculateLiveWaitingCharge(
                    nowMillis = nowMillis,
                    freeMinutesOverride = freeWaitingMinutes,
                    ratePerMinOverride = waitingChargePerMin
                )
            } else {
                liveRide.waitingChargeInr.coerceAtLeast(0L)
            }

            val updatedOriginalFare = liveRide.totalRideFareInr + lockedWaitingCharge
            val updatedFinalFare = liveRide.fareInr + lockedWaitingCharge

            val wantsDeferredWallet = (liveRide.useWallet || liveRide.walletPaidAmount > 0L) &&
                !liveRide.walletDeducted &&
                liveRide.passengerUid.isNotBlank()
            var liveMainBalance = 0L
            var liveBonusBalance = 0L
            val liveUsableBalance = if (wantsDeferredWallet) {
                val userSnap = fetchSnapshotOnce(rtdb.getReference("users").child(liveRide.passengerUid))
                liveMainBalance = userSnap.lng("walletBalance", 0L).coerceAtLeast(0L)
                liveBonusBalance = userSnap.lng("bonusWalletBalance", 0L).coerceAtLeast(0L)
                liveMainBalance + liveBonusBalance
            } else {
                0L
            }
            val walletPlan = resolveOtpWalletDeduction(
                updatedFinalFareInr = updatedFinalFare,
                plannedWalletPaidAmountInr = liveRide.walletPaidAmount,
                useWallet = liveRide.useWallet,
                alreadyDeducted = liveRide.walletDeducted,
                liveUsableWalletBalanceInr = liveUsableBalance
            )

            val startUpdates = mutableMapOf<String, Any?>(
                "rides/${ride.id}/status" to RideStatus.ONGOING.wireValue,
                "rides/${ride.id}/rideStartedAt" to nowMillis,
                "rides/${ride.id}/waitingChargeInr" to lockedWaitingCharge,
                "rides/${ride.id}/waitingChargeRatePerMin" to waitingChargePerMin.coerceAtLeast(0L),
                "rides/${ride.id}/freeWaitingMinutes" to freeWaitingMinutes.coerceAtLeast(1L),
                "rides/${ride.id}/originalFareInr" to updatedOriginalFare,
                "rides/${ride.id}/fareInr" to updatedFinalFare,
                "rides/${ride.id}/walletPaidAmount" to walletPlan.walletPaidAmountInr,
                "rides/${ride.id}/cashToPay" to walletPlan.cashToPayInr,
                "rides/${ride.id}/walletDeducted" to walletPlan.walletDeductedAfterOtp,
                "rides/${ride.id}/updatedAt" to ServerValue.TIMESTAMP
            )

            if (walletPlan.shouldDeductNow && liveRide.passengerUid.isNotBlank()) {
                val feeNote = if (liveRide.platformFeeInr > 0L) {
                    " (includes ₹${liveRide.platformFeeInr} Platform Fee)"
                } else {
                    ""
                }
                val walletSplit = calculateBonusAndMainWalletDeduction(
                    amountToDeductInr = walletPlan.walletPaidAmountInr,
                    bonusWalletBalanceInr = liveBonusBalance,
                    mainWalletBalanceInr = liveMainBalance
                )
                if (walletSplit.bonusDeductedInr > 0L) {
                    startUpdates["users/${liveRide.passengerUid}/bonusWalletBalance"] =
                        ServerValue.increment(-walletSplit.bonusDeductedInr)
                }
                if (walletSplit.mainDeductedInr > 0L) {
                    startUpdates["users/${liveRide.passengerUid}/walletBalance"] =
                        ServerValue.increment(-walletSplit.mainDeductedInr)
                }
                val sourceSummary = when {
                    walletSplit.bonusDeductedInr > 0L && walletSplit.mainDeductedInr > 0L ->
                        "Bonus Wallet ₹${walletSplit.bonusDeductedInr} + Main Wallet ₹${walletSplit.mainDeductedInr}"
                    walletSplit.bonusDeductedInr > 0L ->
                        "Bonus Wallet ₹${walletSplit.bonusDeductedInr}"
                    else ->
                        "Main Wallet ₹${walletSplit.mainDeductedInr}"
                }
                startUpdates["users/${liveRide.passengerUid}/updatedAt"] = ServerValue.TIMESTAMP
                startUpdates["users/${liveRide.passengerUid}/walletTransactions/ride_${ride.id}"] = mapOf(
                    "type" to "RIDE_BOOKING_PAYMENT",
                    "title" to "Ride Payment",
                    "direction" to "DEBIT",
                    "amount" to walletPlan.walletPaidAmountInr,
                    "bonusAmountUsed" to walletSplit.bonusDeductedInr,
                    "mainAmountUsed" to walletSplit.mainDeductedInr,
                    "description" to "$sourceSummary deducted on OTP start$feeNote • ${liveRide.pickupAddress} -> ${liveRide.dropAddress}",
                    "referenceId" to ride.id,
                    "createdAt" to ServerValue.TIMESTAMP
                )
            }

            if (liveRide.passengerUid.isNotBlank()) {
                val walletSummary = if (walletPlan.shouldDeductNow) {
                    " ₹${walletPlan.walletPaidAmountInr} paid via Wallet."
                } else {
                    ""
                }
                startUpdates["pushNotifications/users/${liveRide.passengerUid}/started_${ride.id}"] = buildPushEventMap(
                    type = "ride_started",
                    title = "Your Sawari Ride Has Started",
                    body = "Enjoy your trip toward ${liveRide.dropAddress}. Total fare: ₹$updatedFinalFare.$walletSummary",
                    channelId = Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL,
                    rideId = ride.id
                )
            }
            rootRef.updateChildren(startUpdates).await()
            Result.success(
                OtpRideStartOutcome(
                    waitingChargeInr = lockedWaitingCharge,
                    walletDeductedInr = if (walletPlan.shouldDeductNow) walletPlan.walletPaidAmountInr else 0L,
                    cashToPayInr = walletPlan.cashToPayInr
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markReachedDropLocation(rideId: String): Result<Unit> {
        return try {
            rootRef.updateChildren(
                mapOf(
                    "rides/$rideId/status" to RideStatus.REACHED_DROP.wireValue,
                    "rides/$rideId/updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun markAwaitingPayment(rideId: String): Result<Unit> {
        return try {
            rootRef.updateChildren(
                mapOf(
                    "rides/$rideId/status" to RideStatus.AWAITING_PAYMENT.wireValue,
                    "rides/$rideId/updatedAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Records a successful Razorpay online ride payment directly into Sawari's account,
     * prevents duplicate payment replay, clears cashToPay, and immediately settles the ride
     * so the Captain's Wallet is automatically credited per Admin Panel's Online Credit rule.
     */
    suspend fun recordRideOnlineRazorpayPaymentAndComplete(
        rideId: String,
        user: SawariUser,
        amountInr: Long,
        razorpayPaymentId: String,
        razorpayOrderId: String = "",
        verificationMode: String = "CLIENT_CHECKOUT"
    ): Result<RideCompletionOutcome> {
        return try {
            require(rideId.isNotBlank()) { "Ride ID missing." }
            val cleanPaymentId = razorpayPaymentId.trim()
            require(cleanPaymentId.isNotBlank()) { "Missing Razorpay Payment ID." }
            val paymentKey = Sawari.com.payment.SawariRazorpayHelper.sanitizePaymentKey(cleanPaymentId)
            require(paymentKey.isNotBlank()) { "Invalid Razorpay Payment ID." }

            val rideSnap = fetchSnapshotOnce(rtdb.getReference("rides").child(rideId))
            val ride = rideSnap.toSawariRide()
                ?: return Result.failure(IllegalStateException("Ride not found."))
            require(SawariAntiFraudGuard.canTransitionRideToCompleted(ride.status)) {
                "Online payment can only be applied to an active started ride."
            }
            if (ride.passengerUid.isNotBlank() && user.userId.isNotBlank()) {
                require(ride.passengerUid == user.userId) {
                    "Only the passenger who booked this ride can pay online."
                }
            }
            SawariAntiFraudGuard.validateOnlineRidePaymentAmount(
                amountInr = amountInr,
                remainingDueInr = ride.effectiveCashToPayInr
            )?.let { err ->
                throw IllegalArgumentException(err)
            }

            // Atomic replay-protection lock via RTDB transaction
            claimUniqueKeyAtomically(
                ref = rtdb.getReference("razorpayPayments").child(paymentKey),
                payload = mapOf(
                    "paymentId" to cleanPaymentId,
                    "orderId" to razorpayOrderId.trim(),
                    "role" to "USER",
                    "uid" to user.userId,
                    "name" to user.name.take(80),
                    "phone" to user.phone.take(20),
                    "purpose" to "RIDE_ONLINE_PAYMENT",
                    "rideId" to rideId,
                    "captainUid" to ride.captainUid,
                    "amountInr" to amountInr,
                    "gateway" to "RAZORPAY",
                    "verificationMode" to verificationMode,
                    "status" to "captured",
                    "createdAt" to ServerValue.TIMESTAMP
                ),
                alreadyExistsMessage = "Payment $cleanPaymentId has already been applied."
            )

            val newOnlinePaid = ride.onlinePaidAmount + amountInr
            val remainingCashDue = (ride.effectiveCashToPayInr - amountInr).coerceAtLeast(0L)

            withTimeout(15_000L) {
                rootRef.updateChildren(
                    mapOf(
                        "rides/$rideId/onlinePaidAmount" to newOnlinePaid,
                        "rides/$rideId/onlinePaymentId" to cleanPaymentId,
                        "rides/$rideId/onlinePaymentGateway" to "RAZORPAY",
                        "rides/$rideId/cashToPay" to remainingCashDue,
                        "rides/$rideId/updatedAt" to ServerValue.TIMESTAMP
                    )
                ).await()
            }

            completeRide(rideId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Marks on the active ride in RTDB that the Captain has opened the Razorpay Payment QR / online
     * collection screen so the Passenger app highlights "Pay Online (Razorpay)" in real time.
     */
    suspend fun requestRideOnlineRazorpayPayment(rideId: String): Result<Unit> {
        return try {
            require(rideId.isNotBlank()) { "Ride ID missing." }
            withTimeout(10_000L) {
                rootRef.updateChildren(
                    mapOf(
                        "rides/$rideId/onlinePaymentRequestedAt" to ServerValue.TIMESTAMP,
                        "rides/$rideId/updatedAt" to ServerValue.TIMESTAMP
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun completeRide(
        rideId: String,
        emergencyEnd: Boolean = false,
        emergencyReason: String = ""
    ): Result<RideCompletionOutcome> {
        return try {
            val rideRef = rtdb.getReference("rides").child(rideId)
            val preSnap = fetchSnapshotOnce(rideRef)
            val preRide = preSnap.toSawariRide()
                ?: return Result.failure(IllegalStateException("Ride not found."))

            // Fast-path idempotency return if already completed
            if (preRide.status == RideStatus.COMPLETED.wireValue) {
                return Result.success(
                    RideCompletionOutcome(
                        ride = preRide,
                        promoCreditedInr = preRide.discountInr,
                        walletCreditedInr = preRide.captainOnlineCreditInr.takeIf { it > 0L } ?: preRide.walletPaidAmount,
                        cashToCollectInr = preRide.effectiveCashToPayInr,
                        platformFeeAdjustedInr = preRide.captainCashDebitInr,
                        sawariRetainedInr = preRide.sawariCommissionInr.takeIf { it > 0L } ?: preRide.platformFeeInr,
                        captainEarningInr = preRide.effectiveCaptainEarningInr,
                        captainNetRideEarningInr = preRide.netSettledCaptainEarningInr,
                        isOnlineSettled = preRide.isOnlinePaidRide,
                        paymentMethodLabel = preRide.paymentMethodDisplayLabel,
                        emergencyEnded = preRide.emergencyEnded
                    )
                )
            }

            require(SawariAntiFraudGuard.canTransitionRideToCompleted(preRide.status)) {
                "Ride cannot be completed before OTP verification or after cancellation."
            }

            // Atomic settlement lock via RTDB transaction: guarantees ONLY ONE caller can ever transition
            // ONGOING/REACHED_DROP/AWAITING_PAYMENT -> COMPLETED and trigger wallet/bonus/referral payouts!
            var alreadyCompletedByConcurrentCall = false
            val committedRideSnap: DataSnapshot? = withTimeout(12_000L) {
                suspendCancellableCoroutine { cont ->
                    rideRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.success(currentData)
                            val st = currentData.child("status").getValue(String::class.java).orEmpty()
                            val settledAt = (currentData.child("walletSettledAt").value as? Number)?.toLong() ?: 0L
                            if (st == RideStatus.COMPLETED.wireValue || settledAt > 0L) {
                                alreadyCompletedByConcurrentCall = true
                                return Transaction.abort()
                            }
                            if (!SawariAntiFraudGuard.canTransitionRideToCompleted(st)) {
                                return Transaction.abort()
                            }
                            currentData.child("status").value = RideStatus.COMPLETED.wireValue
                            currentData.child("walletSettledAt").value = ServerValue.TIMESTAMP
                            currentData.child("completedAt").value = ServerValue.TIMESTAMP
                            currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                            return Transaction.success(currentData)
                        }

                        override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                !committed -> cont.resume(null)
                                else -> cont.resume(snapshot)
                            }
                        }
                    })
                }
            }
            if (committedRideSnap == null) {
                val refreshed = fetchSnapshotOnce(rideRef).toSawariRide() ?: preRide
                if (alreadyCompletedByConcurrentCall || refreshed.status == RideStatus.COMPLETED.wireValue) {
                    return Result.success(
                        RideCompletionOutcome(
                            ride = refreshed,
                            promoCreditedInr = refreshed.discountInr,
                            walletCreditedInr = refreshed.captainOnlineCreditInr.takeIf { it > 0L } ?: refreshed.walletPaidAmount,
                            cashToCollectInr = refreshed.effectiveCashToPayInr,
                            platformFeeAdjustedInr = refreshed.captainCashDebitInr,
                            sawariRetainedInr = refreshed.sawariCommissionInr.takeIf { it > 0L } ?: refreshed.platformFeeInr,
                            captainEarningInr = refreshed.effectiveCaptainEarningInr,
                            captainNetRideEarningInr = refreshed.netSettledCaptainEarningInr,
                            isOnlineSettled = refreshed.isOnlinePaidRide,
                            paymentMethodLabel = refreshed.paymentMethodDisplayLabel,
                            emergencyEnded = refreshed.emergencyEnded
                        )
                    )
                }
                return Result.failure(IllegalStateException("Ride state changed before completion could be settled."))
            }

            val ride = committedRideSnap.toSawariRide() ?: preRide
            val nowMillis = System.currentTimeMillis()
            val cleanEmergencyReason = emergencyReason.trim().ifBlank { "Captain initiated emergency early trip end" }.take(240)
            val resolvedPaymentMethod = when {
                ride.effectiveCashToPayInr == 0L && ride.onlinePaidAmount > 0L && ride.walletPaidAmount == 0L -> "ONLINE_GATEWAY"
                ride.effectiveCashToPayInr == 0L && ride.onlinePaidAmount > 0L && ride.walletPaidAmount > 0L -> "ONLINE_AND_WALLET"
                ride.effectiveCashToPayInr == 0L && ride.walletPaidAmount > 0L -> "WALLET"
                ride.effectiveCashToPayInr > 0L && ride.totalOnlineOrWalletPaidInr > 0L -> "HYBRID"
                else -> "CASH"
            }
            val updates = mutableMapOf<String, Any?>(
                "rides/$rideId/status" to RideStatus.COMPLETED.wireValue,
                "rides/$rideId/paymentMethod" to resolvedPaymentMethod,
                "rides/$rideId/captainSelfieBase64" to "",
                "rides/$rideId/updatedAt" to ServerValue.TIMESTAMP
            )
            if (ride.passengerUid.isNotBlank()) {
                updates["users/${ride.passengerUid}/totalRides"] = ServerValue.increment(1L)
                updates["users/${ride.passengerUid}/updatedAt"] = ServerValue.TIMESTAMP
            }

            if (emergencyEnd) {
                val logKey = rtdb.getReference("admin_logs").push().key ?: "log_$nowMillis"
                updates["rides/$rideId/emergencyEnded"] = true
                updates["rides/$rideId/emergencyEndReason"] = cleanEmergencyReason
                updates["rides/$rideId/flaggedForAdminReview"] = true
                updates["admin_logs/$logKey"] = adminLogMap(
                    action = "EMERGENCY_END_TRIP",
                    targetId = rideId,
                    details = "Captain ${ride.captainName} ended trip early (${ride.passengerName}): $cleanEmergencyReason • Online/Wallet Settled ₹${ride.totalOnlineOrWalletPaidInr}"
                )
            }

            val liveOpsSnap = runCatching {
                fetchSnapshotOnce(rtdb.getReference("appConfig").child("operationsSettings"))
            }.getOrNull()
            val rawMaxNeg = liveOpsSnap?.lng("captainWalletMaxNegativeLimitInr", DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR)
                ?: DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
            val maxNegativeLimitInr = if (rawMaxNeg > 0L) -rawMaxNeg else rawMaxNeg
            val livePlatformFeeInr = (liveOpsSnap?.lng("platformFeeInr", ride.platformFeeInr) ?: ride.platformFeeInr).coerceAtLeast(0L)
            val fallbackCommPct = when {
                liveOpsSnap?.hasChild("commissionPercent") == true ->
                    liveOpsSnap.dbl("commissionPercent", 0.0).coerceIn(0.0, 100.0)
                liveOpsSnap?.hasChild("captainCommissionPercent") == true ->
                    liveOpsSnap.dbl("captainCommissionPercent", 0.0).coerceIn(0.0, 100.0)
                else -> 0.0
            }
            val liveOpsSettings = OperationsSettings(
                platformFeeInr = livePlatformFeeInr,
                captainWalletMaxNegativeLimitInr = maxNegativeLimitInr,
                cashWalletDebitMode = liveOpsSnap?.str("cashWalletDebitMode", Sawari.com.model.SETTLEMENT_MODE_FLAT)?.uppercase()
                    ?: Sawari.com.model.SETTLEMENT_MODE_FLAT,
                cashWalletDebitFlatInr = if (liveOpsSnap?.hasChild("cashWalletDebitFlatInr") == true) {
                    liveOpsSnap.lng("cashWalletDebitFlatInr", livePlatformFeeInr).coerceAtLeast(0L)
                } else -1L,
                cashWalletDebitPercent = when {
                    liveOpsSnap?.hasChild("cashWalletDebitPercent") == true ->
                        liveOpsSnap.dbl("cashWalletDebitPercent", 0.0).coerceIn(0.0, 100.0)
                    else -> fallbackCommPct
                },
                onlineWalletCreditMode = liveOpsSnap?.str("onlineWalletCreditMode", Sawari.com.model.SETTLEMENT_MODE_FLAT)?.uppercase()
                    ?: Sawari.com.model.SETTLEMENT_MODE_FLAT,
                onlinePlatformDeductionFlatInr = if (liveOpsSnap?.hasChild("onlinePlatformDeductionFlatInr") == true) {
                    liveOpsSnap.lng("onlinePlatformDeductionFlatInr", livePlatformFeeInr).coerceAtLeast(0L)
                } else -1L,
                onlineCaptainCreditPercent = when {
                    liveOpsSnap?.hasChild("onlineCaptainCreditPercent") == true ->
                        liveOpsSnap.dbl("onlineCaptainCreditPercent", 100.0).coerceAtLeast(0.0).coerceAtMost(100.0)
                    liveOpsSnap?.hasChild("onlineCommissionPercent") == true ->
                        (100.0 - liveOpsSnap.dbl("onlineCommissionPercent", 0.0).coerceIn(0.0, 100.0)).coerceIn(0.0, 100.0)
                    fallbackCommPct > 0.0 -> (100.0 - fallbackCommPct).coerceIn(0.0, 100.0)
                    else -> 100.0
                }
            )

            val captainUid = ride.captainUid
            val capSnap = if (captainUid.isNotBlank()) {
                fetchSnapshotOnce(rtdb.getReference("captains").child(captainUid))
            } else null
            val cap = capSnap?.toSawariCaptain()
            val campaignSnap = runCatching {
                fetchSnapshotOnce(rtdb.getReference("appConfig").child("globalFreePassCampaign"))
            }.getOrNull()
            val globalFreePassActive = campaignSnap?.let {
                Sawari.com.model.GlobalFreePassCampaign(
                    enabled = it.bool("enabled", false),
                    startTimeMillis = it.lng("startTimeMillis", 0L),
                    endTimeMillis = it.lng("endTimeMillis", 0L)
                ).isCurrentlyActive(nowMillis)
            } ?: false
            val hasDutyPassWaiver = cap?.hasDutyPassCommissionWaiver(nowMillis, globalFreePassActive) == true
            val effectiveOpsSettings = liveOpsSettings.forCaptainDutyPassStatus(hasDutyPassWaiver)
            val commissionModelTag = if (hasDutyPassWaiver) {
                "DUTY_PASS_PLATFORM_FEE_ONLY"
            } else {
                "NO_PASS_COMMISSION_PLUS_PLATFORM_FEE"
            }

            val baseRideEarning = if (ride.captainEarningInr > 0L) {
                ride.captainEarningInr
            } else {
                (ride.totalRideFareInr - ride.platformFeeInr.coerceAtLeast(0L)).coerceAtLeast(0L)
            }
            val settlement = calculateRideSettlement(
                baseFareInr = baseRideEarning,
                platformFeeInr = ride.platformFeeInr,
                discountInr = ride.discountInr,
                walletPaidInr = ride.walletPaidAmount,
                cashToCollectInr = ride.effectiveCashToPayInr,
                onlinePaidInr = ride.onlinePaidAmount,
                operationsSettings = effectiveOpsSettings
            )

            var promoCredited = 0L
            var walletCredited = 0L
            var platformFeeAdjusted = settlement.platformFeeDebitInr
            var autoOffDutyTriggered = false
            var projectedCaptainWalletBalance = 0L
            var challengeRewardGranted = false
            var challengeProgressText = ""

            // Persist exact settlement breakdown on the ride for transparent Admin & Captain audit
            updates["rides/$rideId/captainWalletDeltaInr"] = settlement.captainNetWalletDeltaInr
            updates["rides/$rideId/captainOnlineCreditInr"] = settlement.walletEarningCreditInr
            updates["rides/$rideId/captainCashDebitInr"] = settlement.platformFeeDebitInr
            updates["rides/$rideId/sawariCommissionInr"] = settlement.sawariRetainedInr
            updates["rides/$rideId/dutyPassWaiverApplied"] = hasDutyPassWaiver
            updates["rides/$rideId/commissionModel"] = commissionModelTag

            // Record Sawari Platform Fee / Commission Revenue atomically
            if (settlement.sawariRetainedInr > 0L) {
                updates["appStats/platformFeeStats/totalCollectedInr"] = ServerValue.increment(settlement.sawariRetainedInr)
                updates["appStats/platformFeeStats/totalRidesCount"] = ServerValue.increment(1L)
                updates["appStats/platformFeeStats/updatedAt"] = ServerValue.TIMESTAMP
                updates["platformFeeLogs/$rideId"] = mapOf(
                    "rideId" to rideId,
                    "captainUid" to ride.captainUid,
                    "captainName" to ride.captainName,
                    "passengerUid" to ride.passengerUid,
                    "passengerName" to ride.passengerName,
                    "platformFeeInr" to settlement.sawariRetainedInr,
                    "sawariCommissionInr" to settlement.sawariRetainedInr,
                    "captainOnlineCreditInr" to settlement.walletEarningCreditInr,
                    "captainCashDebitInr" to settlement.platformFeeDebitInr,
                    "captainBaseEarningInr" to baseRideEarning,
                    "paymentMethod" to resolvedPaymentMethod,
                    "dutyPassWaiverApplied" to hasDutyPassWaiver,
                    "commissionModel" to commissionModelTag,
                    "cashDebitRule" to effectiveOpsSettings.cashDebitSummaryLabel(ride.platformFeeInr),
                    "onlineCreditRule" to effectiveOpsSettings.onlineCreditSummaryLabel(ride.platformFeeInr),
                    "createdAt" to ServerValue.TIMESTAMP
                )
            }

            if (captainUid.isNotBlank()) {
                // 1. Admin-Configured Cash Debit & Online Credit Wallet Settlement
                if (settlement.promoCreditInr > 0L) {
                    promoCredited = settlement.promoCreditInr
                    val txKey = "ride_credit_$rideId"
                    val promoLabel = ride.promoCode.ifBlank { "PROMO" }
                    updates["captains/$captainUid/promoTransactions/$txKey"] = mapOf(
                        "type" to "RIDE_CREDIT",
                        "direction" to "CREDIT",
                        "amount" to settlement.promoCreditInr,
                        "description" to "Promo $promoLabel credit (Ride #${rideId.takeLast(6)})",
                        "referenceId" to rideId,
                        "status" to "completed",
                        "createdAt" to ServerValue.TIMESTAMP
                    )
                }

                if (settlement.walletEarningCreditInr > 0L) {
                    walletCredited = settlement.walletEarningCreditInr
                    val walletTxKey = "ride_wallet_$rideId"
                    val passNote = if (hasDutyPassWaiver) "Duty Pass • Platform Fee Only" else "No Duty Pass • Commission + Platform Fee"
                    val walletDesc = if (settlement.isPureWalletRide && settlement.sawariRetainedInr > 0L) {
                        "Online Ride Credit (Ride #${rideId.takeLast(6)} • $passNote • ₹${settlement.sawariRetainedInr} deducted)"
                    } else if (settlement.isPureWalletRide) {
                        "Online Ride Credit (Ride #${rideId.takeLast(6)})"
                    } else {
                        "Ride Online/Wallet Share Credited (#${rideId.takeLast(6)} • $passNote)"
                    }
                    updates["captains/$captainUid/promoTransactions/$walletTxKey"] = mapOf(
                        "type" to "RIDE_WALLET_CREDIT",
                        "direction" to "CREDIT",
                        "amount" to settlement.walletEarningCreditInr,
                        "description" to walletDesc,
                        "referenceId" to rideId,
                        "status" to "completed",
                        "createdAt" to ServerValue.TIMESTAMP
                    )
                }

                if (settlement.platformFeeDebitInr > 0L) {
                    val feeTxKey = "platform_fee_$rideId"
                    val passNote = if (hasDutyPassWaiver) "Duty Pass • Platform Fee Only" else "No Duty Pass • Commission + Platform Fee"
                    val debitDesc = if (effectiveOpsSettings.effectiveCashWalletDebitMode != Sawari.com.model.SETTLEMENT_MODE_FLAT) {
                        "Cash Ride Deduction ($passNote: ${effectiveOpsSettings.cashDebitSummaryLabel(ride.platformFeeInr)}) • Ride #${rideId.takeLast(6)}"
                    } else {
                        "Cash Ride Platform Fee ($passNote: ${effectiveOpsSettings.cashDebitSummaryLabel(ride.platformFeeInr)}) • Ride #${rideId.takeLast(6)}"
                    }
                    updates["captains/$captainUid/promoTransactions/$feeTxKey"] = mapOf(
                        "type" to "PLATFORM_FEE_ADJUSTMENT",
                        "direction" to "DEBIT",
                        "amount" to settlement.platformFeeDebitInr,
                        "description" to debitDesc,
                        "referenceId" to rideId,
                        "status" to "completed",
                        "createdAt" to ServerValue.TIMESTAMP
                    )
                }

                if (settlement.captainNetWalletDeltaInr != 0L) {
                    updates["captains/$captainUid/promoWalletBalance"] = ServerValue.increment(settlement.captainNetWalletDeltaInr)
                    updates["captains/$captainUid/updatedAt"] = ServerValue.TIMESTAMP
                }

                // 2. Auto Off-Duty Check + Automated Ride Challenge Progress
                val passengerSnapForFraud = if (ride.passengerUid.isNotBlank()) {
                    runCatching { fetchSnapshotOnce(rtdb.getReference("users").child(ride.passengerUid)) }.getOrNull()
                } else null
                val passengerDeviceForFraud = passengerSnapForFraud?.str("trustedDeviceId").orEmpty()
                val rideEligibleForIncentives = SawariAntiFraudGuard.isRideEligibleForIncentives(
                    passengerUid = ride.passengerUid,
                    passengerPhone = ride.passengerPhone,
                    passengerDeviceId = passengerDeviceForFraud,
                    captainUid = captainUid,
                    captainPhone = cap?.phone ?: ride.captainPhone,
                    captainDeviceId = cap?.trustedDeviceId.orEmpty(),
                    totalRideFareInr = ride.totalRideFareInr
                )
                if (cap != null) {
                    projectedCaptainWalletBalance = cap.promoWalletBalance + settlement.captainNetWalletDeltaInr
                    if (cap.onlineActive && shouldAutoOffDutyAfterSettlement(projectedCaptainWalletBalance, maxNegativeLimitInr)) {
                        autoOffDutyTriggered = true
                        updates["captains/$captainUid/onlineActive"] = false
                        updates["captains/$captainUid/updatedAt"] = ServerValue.TIMESTAMP
                        updates["active_captains/$captainUid"] = null
                        updates["pushNotifications/captains/$captainUid/auto_offduty_$rideId"] = buildPushEventMap(
                            type = "auto_off_duty",
                            title = "Auto Off-Duty: Wallet Limit Reached",
                            body = "Wallet balance (${formatSignedInr(projectedCaptainWalletBalance)}) dropped below ${formatSignedInr(maxNegativeLimitInr)}. Top up above ${formatSignedInr(maxNegativeLimitInr)} to go On-Duty again.",
                            channelId = Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL,
                            rideId = rideId
                        )
                    }

                    val joinedNode = capSnap.child("joinedChallenges")
                    var runningPassExpiry = maxOf(nowMillis, cap.dutyPassExpiresAt)
                    val progressNotes = mutableListOf<String>()

                    if (rideEligibleForIncentives && joinedNode.exists() && joinedNode.childrenCount > 0L) {
                        joinedNode.children.forEach { child ->
                            val cid = child.str("challengeId", child.key.orEmpty()).ifBlank { child.key.orEmpty() }
                            if (cid.isBlank()) return@forEach
                            val targetRides = child.lng("targetRides", 15L).coerceAtLeast(1L)
                            val rewardHours = child.lng("rewardHours", 24L).coerceAtLeast(1L)
                            val expiresAt = child.lng("expiresAt", 0L)
                            val prevCompleted = child.lng("completedRides", 0L).coerceAtLeast(0L)
                            val prevRewarded = child.lng("rewardedAt", 0L)
                            val title = child.str("title", "Ride Challenge").ifBlank { "Ride Challenge" }

                            if (prevRewarded > 0L) return@forEach
                            if (expiresAt > 0L && nowMillis > expiresAt) {
                                updates["captains/$captainUid/joinedChallenges/$cid/status"] = "expired"
                                return@forEach
                            }

                            val nextCount = prevCompleted + 1L
                            updates["captains/$captainUid/joinedChallenges/$cid/completedRides"] = nextCount
                            if (nextCount >= targetRides) {
                                challengeRewardGranted = true
                                val rewardDurationMs = rewardHours * 3_600_000L
                                runningPassExpiry += rewardDurationMs
                                val passKey = rtdb.getReference("duty_passes").push().key ?: "challenge_pass_${cid}_$nowMillis"
                                updates["captains/$captainUid/dutyPassExpiresAt"] = runningPassExpiry
                                updates["captains/$captainUid/joinedChallenges/$cid/rewardedAt"] = nowMillis
                                updates["captains/$captainUid/joinedChallenges/$cid/status"] = "completed"
                                updates["duty_passes/$passKey"] = mapOf(
                                    "captainId" to captainUid,
                                    "captainName" to cap.name.take(80),
                                    "durationLabel" to "Ride Challenge Reward (${rewardHours}h)",
                                    "durationHours" to rewardHours,
                                    "durationDays" to (rewardHours / 24L).coerceAtLeast(1L),
                                    "activatedAt" to ServerValue.TIMESTAMP,
                                    "expiresAt" to runningPassExpiry,
                                    "activatedBy" to "AUTO_RIDE_CHALLENGE"
                                )
                                progressNotes += "$title completed! ${rewardHours}h Free Duty Pass credited."
                            } else {
                                updates["captains/$captainUid/joinedChallenges/$cid/status"] = "active"
                                progressNotes += "$title: $nextCount/$targetRides rides"
                            }
                        }
                        if (progressNotes.isNotEmpty()) {
                            challengeProgressText = progressNotes.joinToString(" • ")
                            updates["captains/$captainUid/updatedAt"] = ServerValue.TIMESTAMP
                        }
                    } else {
                        // Backward-compatible legacy single-challenge tracking
                        val challengeSnap = fetchSnapshotOnce(rtdb.getReference("appConfig").child("rideChallenges"))
                        if (challengeSnap.exists() && challengeSnap.bool("isActive", false)) {
                            val challenge = RideChallenge(
                                id = challengeSnap.str("id", "default_challenge").ifBlank { "default_challenge" },
                                title = challengeSnap.str("title", "Captain Ride Challenge"),
                                targetRides = challengeSnap.lng("targetRides", 15L).coerceAtLeast(1L),
                                durationHours = challengeSnap.lng("durationHours", 72L).coerceAtLeast(1L),
                                rewardHours = challengeSnap.lng("rewardHours", 24L).coerceAtLeast(1L),
                                isActive = true
                            )
                            val windowMillis = challenge.durationHours * 3_600_000L
                            val existingDeadline = cap.challengeStartedAt + windowMillis
                            val isNewOrExpiredWindow = cap.challengeId != challenge.id ||
                                cap.challengeStartedAt <= 0L ||
                                nowMillis > existingDeadline

                            val startedAt = if (isNewOrExpiredWindow) nowMillis else cap.challengeStartedAt
                            val prevRewarded = if (isNewOrExpiredWindow) 0L else cap.challengeRewardedAt
                            val nextCount = if (isNewOrExpiredWindow) 1L else (cap.challengeCompletedRides + 1L)
                            val deadline = startedAt + windowMillis

                            updates["captains/$captainUid/challengeId"] = challenge.id
                            updates["captains/$captainUid/challengeStartedAt"] = startedAt
                            updates["captains/$captainUid/challengeCompletedRides"] = nextCount
                            updates["captains/$captainUid/updatedAt"] = ServerValue.TIMESTAMP

                            if (prevRewarded == 0L && nextCount >= challenge.targetRides && nowMillis <= deadline) {
                                challengeRewardGranted = true
                                val rewardDurationMs = challenge.rewardHours * 3_600_000L
                                val newExpiry = maxOf(nowMillis, cap.dutyPassExpiresAt) + rewardDurationMs
                                val passKey = rtdb.getReference("duty_passes").push().key ?: "challenge_pass_$nowMillis"
                                updates["captains/$captainUid/dutyPassExpiresAt"] = newExpiry
                                updates["captains/$captainUid/challengeRewardedAt"] = nowMillis
                                updates["duty_passes/$passKey"] = mapOf(
                                    "captainId" to captainUid,
                                    "captainName" to cap.name.take(80),
                                    "durationLabel" to "Ride Challenge Reward (24h)",
                                    "durationHours" to challenge.rewardHours,
                                    "durationDays" to 1L,
                                    "activatedAt" to ServerValue.TIMESTAMP,
                                    "expiresAt" to newExpiry,
                                    "activatedBy" to "AUTO_RIDE_CHALLENGE"
                                )
                                challengeProgressText = "${challenge.title} completed! 24-Hour Free Duty Pass credited."
                            } else {
                                updates["captains/$captainUid/challengeRewardedAt"] = prevRewarded
                                if (prevRewarded == 0L) {
                                    challengeProgressText = "Challenge: $nextCount/${challenge.targetRides} rides completed."
                                }
                            }
                        }
                    }

                    // 2b. Captain 1st Completed Ride Referral Settlement (15-Day Pending -> Success or Failed)
                    if (rideEligibleForIncentives && !cap.hasCompletedFirstRide) {
                        updates["captains/$captainUid/hasCompletedFirstRide"] = true
                        updates["captains/$captainUid/updatedAt"] = ServerValue.TIMESTAMP
                    }
                    if (rideEligibleForIncentives && !cap.referralBonusRewarded) {
                        val kycRefUid = if (cap.referredByCaptainUid.isBlank()) {
                            runCatching {
                                fetchSnapshotOnce(rtdb.getReference("kyc_requests").child(captainUid))
                                    .str("referredByCaptainUid")
                            }.getOrDefault("")
                        } else {
                            ""
                        }
                        val referrerCaptainUid = cap.referredByCaptainUid.ifBlank { kycRefUid }.trim()
                        if (referrerCaptainUid.isNotBlank() && referrerCaptainUid != captainUid) {
                            val existingRefRec = runCatching {
                                fetchSnapshotOnce(
                                    rtdb.getReference("referrals")
                                        .child("captains")
                                        .child(referrerCaptainUid)
                                        .child(captainUid)
                                ).toReferralRecord()
                            }.getOrNull()
                            val alreadySettled = existingRefRec?.isRewarded == true || existingRefRec?.isExplicitlyFailed == true
                            updates["captains/$captainUid/referredByCaptainUid"] = referrerCaptainUid
                            updates["captains/$captainUid/referralBonusRewarded"] = true
                            updates["captains/$captainUid/updatedAt"] = ServerValue.TIMESTAMP

                            if (!alreadySettled) {
                                val refCreatedAt = existingRefRec?.createdAt?.takeIf { it > 0L }
                                    ?: cap.createdAt.takeIf { it > 0L }
                                    ?: nowMillis
                                val refExpiresAt = existingRefRec?.effectiveExpiresAt?.takeIf { it > 0L }
                                    ?: (refCreatedAt + REFERRAL_EXPIRY_WINDOW_MS)
                                val within15Days = isReferralEligibleForFirstRideBonus(
                                    referralCreatedAt = refCreatedAt,
                                    referralExpiresAt = refExpiresAt,
                                    nowMillis = nowMillis
                                )

                                if (within15Days) {
                                    val refSettingsSnap = runCatching {
                                        fetchSnapshotOnce(rtdb.getReference("appConfig").child("referralSettings"))
                                    }.getOrNull()
                                    val captainRefEnabled = isCaptainReferralEnabled(refSettingsSnap)
                                    val captainRefBonus = captainRewardAmountInr(refSettingsSnap)
                                    if (captainRefEnabled && captainRefBonus > 0L) {
                                        updates["captains/$referrerCaptainUid/bonusWalletBalance"] =
                                            ServerValue.increment(captainRefBonus)
                                        updates["captains/$referrerCaptainUid/updatedAt"] = ServerValue.TIMESTAMP
                                        updates["captains/$referrerCaptainUid/promoTransactions/ref_$captainUid"] = mapOf(
                                            "type" to "REFERRAL_BONUS",
                                            "walletType" to "BONUS_WALLET",
                                            "title" to "Referral Bonus",
                                            "direction" to "CREDIT",
                                            "amount" to captainRefBonus,
                                            "description" to "Bonus Wallet (Duty Pass Only • Non-Withdrawable): Referred Captain ${cap.name.ifBlank { captainUid }} completed 1st ride within 15 days!",
                                            "referenceId" to rideId,
                                            "status" to "completed",
                                            "createdAt" to ServerValue.TIMESTAMP
                                        )
                                        updates["referrals/captains/$referrerCaptainUid/$captainUid"] = mapOf(
                                            "referrerUid" to referrerCaptainUid,
                                            "referredUid" to captainUid,
                                            "referredName" to cap.name.take(80),
                                            "referredPhone" to cap.phone.ifBlank { captainUid },
                                            "role" to REFERRAL_ROLE_CAPTAIN,
                                            "status" to REFERRAL_STATUS_REWARDED,
                                            "rewardAmountInr" to captainRefBonus,
                                            "rewardHours" to 0L,
                                            "createdAt" to refCreatedAt,
                                            "expiresAt" to refExpiresAt,
                                            "rewardedAt" to ServerValue.TIMESTAMP,
                                            "failedAt" to 0L,
                                            "failedReason" to ""
                                        )
                                        updates["pushNotifications/captains/$referrerCaptainUid/ref_reward_$captainUid"] = buildPushEventMap(
                                            type = "referral_reward",
                                            title = "₹$captainRefBonus Referral Bonus Credited!",
                                            body = "Captain ${cap.name.ifBlank { captainUid }} completed their 1st ride within 15 days. ₹$captainRefBonus added to your Bonus Wallet!",
                                            channelId = Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL
                                        )
                                    }
                                } else {
                                    updates["referrals/captains/$referrerCaptainUid/$captainUid"] = mapOf(
                                        "referrerUid" to referrerCaptainUid,
                                        "referredUid" to captainUid,
                                        "referredName" to cap.name.take(80),
                                        "referredPhone" to cap.phone.ifBlank { captainUid },
                                        "role" to REFERRAL_ROLE_CAPTAIN,
                                        "status" to REFERRAL_STATUS_FAILED,
                                        "rewardAmountInr" to 0L,
                                        "rewardHours" to 0L,
                                        "createdAt" to refCreatedAt,
                                        "expiresAt" to refExpiresAt,
                                        "rewardedAt" to 0L,
                                        "failedAt" to ServerValue.TIMESTAMP,
                                        "failedReason" to "15-day window expired before 1st completed ride"
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. First Ride Completion: Unlock User's Locked Welcome Bonus (if not expired) & credit Referrer
            val passengerUid = ride.passengerUid
            if (passengerUid.isNotBlank()) {
                val userSnap = runCatching {
                    fetchSnapshotOnce(rtdb.getReference("users").child(passengerUid))
                }.getOrNull()
                val passenger = userSnap?.toSawariUser()
                val captainDeviceForPassengerCheck = if (captainUid.isNotBlank()) {
                    runCatching {
                        fetchSnapshotOnce(rtdb.getReference("captains").child(captainUid).child("trustedDeviceId"))
                            .value?.toString().orEmpty().trim()
                    }.getOrDefault("")
                } else ""
                val passengerRideGenuine = passenger != null && SawariAntiFraudGuard.isRideEligibleForIncentives(
                    passengerUid = passengerUid,
                    passengerPhone = passenger.phone,
                    passengerDeviceId = passenger.trustedDeviceId,
                    captainUid = captainUid,
                    captainPhone = ride.captainPhone,
                    captainDeviceId = captainDeviceForPassengerCheck,
                    totalRideFareInr = ride.totalRideFareInr
                )
                if (passenger != null && passengerRideGenuine && !passenger.hasCompletedFirstRide) {
                    updates["users/$passengerUid/hasCompletedFirstRide"] = true
                    updates["users/$passengerUid/updatedAt"] = ServerValue.TIMESTAMP

                    if (passenger.lockedBonusBalance > 0L) {
                        val bonusAmt = passenger.lockedBonusBalance
                        if (passenger.lockedBonusExpiresAt == 0L || nowMillis < passenger.lockedBonusExpiresAt) {
                            updates["users/$passengerUid/bonusWalletBalance"] = ServerValue.increment(bonusAmt)
                            updates["users/$passengerUid/lockedBonusBalance"] = 0L
                            updates["users/$passengerUid/walletTransactions/welcome_unlocked"] = mapOf(
                                "type" to "WELCOME_UNLOCKED",
                                "walletType" to "BONUS_WALLET",
                                "title" to "Welcome Bonus Unlocked",
                                "direction" to "CREDIT",
                                "amount" to bonusAmt,
                                "description" to "1st ride completed in time! ₹$bonusAmt unlocked into your Bonus Wallet (Ride booking only • Non-withdrawable).",
                                "referenceId" to rideId,
                                "createdAt" to ServerValue.TIMESTAMP
                            )
                        } else {
                            updates["users/$passengerUid/lockedBonusBalance"] = 0L
                            updates["users/$passengerUid/walletTransactions/welcome_expired"] = mapOf(
                                "type" to "WELCOME_EXPIRED",
                                "title" to "Welcome Bonus Expired",
                                "direction" to "INFO",
                                "amount" to bonusAmt,
                                "description" to "₹$bonusAmt Welcome Bonus expired before 1st ride was completed.",
                                "referenceId" to "welcome_bonus",
                                "createdAt" to ServerValue.TIMESTAMP
                            )
                        }
                    }

                    // Credit referring user on referred friend's 1st completed ride ONLY within 15 days
                    if (passenger.referredByUid.isNotBlank() && !passenger.referralBonusRewarded) {
                        val existingUserRef = runCatching {
                            fetchSnapshotOnce(
                                rtdb.getReference("referrals")
                                    .child("users")
                                    .child(passenger.referredByUid)
                                    .child(passengerUid)
                            ).toReferralRecord()
                        }.getOrNull()
                        val alreadySettled = existingUserRef?.isRewarded == true || existingUserRef?.isExplicitlyFailed == true
                        val refCreatedAt = existingUserRef?.createdAt?.takeIf { it > 0L }
                            ?: passenger.createdAt.takeIf { it > 0L }
                            ?: nowMillis
                        val refExpiresAt = existingUserRef?.effectiveExpiresAt?.takeIf { it > 0L }
                            ?: (refCreatedAt + REFERRAL_EXPIRY_WINDOW_MS)
                        val within15Days = isReferralEligibleForFirstRideBonus(
                            referralCreatedAt = refCreatedAt,
                            referralExpiresAt = refExpiresAt,
                            nowMillis = nowMillis
                        )
                        updates["users/$passengerUid/referralBonusRewarded"] = true

                        if (!alreadySettled) {
                            if (within15Days) {
                                val refSnap = runCatching {
                                    fetchSnapshotOnce(rtdb.getReference("appConfig").child("referralSettings"))
                                }.getOrNull()
                                val passengerRefEnabled = isPassengerReferralEnabled(refSnap)
                                val refBonus = passengerRewardAmountInr(refSnap)
                                if (passengerRefEnabled && refBonus > 0L) {
                                    updates["users/${passenger.referredByUid}/bonusWalletBalance"] = ServerValue.increment(refBonus)
                                    updates["users/${passenger.referredByUid}/updatedAt"] = ServerValue.TIMESTAMP
                                    updates["users/${passenger.referredByUid}/walletTransactions/ref_$passengerUid"] = mapOf(
                                        "type" to "REFERRAL_BONUS",
                                        "walletType" to "BONUS_WALLET",
                                        "title" to "Referral Bonus",
                                        "direction" to "CREDIT",
                                        "amount" to refBonus,
                                        "description" to "Bonus Wallet (Ride Booking Only • Non-Withdrawable): Friend ${passenger.name.ifBlank { passengerUid }} completed 1st ride within 15 days!",
                                        "referenceId" to rideId,
                                        "createdAt" to ServerValue.TIMESTAMP
                                    )
                                    updates["referrals/users/${passenger.referredByUid}/$passengerUid"] = mapOf(
                                        "referrerUid" to passenger.referredByUid,
                                        "referredUid" to passengerUid,
                                        "referredName" to passenger.name.take(80),
                                        "referredPhone" to passenger.phone.ifBlank { passengerUid },
                                        "role" to REFERRAL_ROLE_USER,
                                        "status" to REFERRAL_STATUS_REWARDED,
                                        "rewardAmountInr" to refBonus,
                                        "rewardHours" to 0L,
                                        "createdAt" to refCreatedAt,
                                        "expiresAt" to refExpiresAt,
                                        "rewardedAt" to ServerValue.TIMESTAMP,
                                        "failedAt" to 0L,
                                        "failedReason" to ""
                                    )
                                    updates["pushNotifications/users/${passenger.referredByUid}/ref_reward_$passengerUid"] = buildPushEventMap(
                                        type = "referral_reward",
                                        title = "₹$refBonus Referral Bonus Credited!",
                                        body = "${passenger.name.ifBlank { "Your friend" }} completed their 1st Sawari ride within 15 days. ₹$refBonus added to your Bonus Wallet!",
                                        channelId = Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL
                                    )
                                }
                            } else {
                                updates["referrals/users/${passenger.referredByUid}/$passengerUid"] = mapOf(
                                    "referrerUid" to passenger.referredByUid,
                                    "referredUid" to passengerUid,
                                    "referredName" to passenger.name.take(80),
                                    "referredPhone" to passenger.phone.ifBlank { passengerUid },
                                    "role" to REFERRAL_ROLE_USER,
                                    "status" to REFERRAL_STATUS_FAILED,
                                    "rewardAmountInr" to 0L,
                                    "rewardHours" to 0L,
                                    "createdAt" to refCreatedAt,
                                    "expiresAt" to refExpiresAt,
                                    "rewardedAt" to 0L,
                                    "failedAt" to ServerValue.TIMESTAMP,
                                    "failedReason" to "15-day window expired before 1st completed ride"
                                )
                            }
                        }
                    }
                }
            }

            if (passengerUid.isNotBlank()) {
                updates["pushNotifications/users/$passengerUid/completed_$rideId"] = buildPushEventMap(
                    type = "ride_completed",
                    title = "Ride Completed • Thank You!",
                    body = "Your Sawari ride to ${ride.dropAddress} is complete. Final fare: ₹${ride.fareInr}.",
                    channelId = Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL,
                    rideId = rideId
                )
            }

            rootRef.updateChildren(updates).await()
            val updatedRide = ride.copy(
                status = RideStatus.COMPLETED.wireValue,
                paymentMethod = resolvedPaymentMethod,
                captainWalletDeltaInr = settlement.captainNetWalletDeltaInr,
                captainOnlineCreditInr = settlement.walletEarningCreditInr,
                captainCashDebitInr = settlement.platformFeeDebitInr,
                sawariCommissionInr = settlement.sawariRetainedInr,
                emergencyEnded = emergencyEnd || ride.emergencyEnded,
                emergencyEndReason = if (emergencyEnd) cleanEmergencyReason else ride.emergencyEndReason,
                flaggedForAdminReview = emergencyEnd || ride.flaggedForAdminReview
            )
            Result.success(
                RideCompletionOutcome(
                    ride = updatedRide,
                    promoCreditedInr = promoCredited,
                    walletCreditedInr = walletCredited,
                    cashToCollectInr = updatedRide.effectiveCashToPayInr,
                    platformFeeAdjustedInr = platformFeeAdjusted,
                    sawariRetainedInr = settlement.sawariRetainedInr,
                    captainEarningInr = updatedRide.effectiveCaptainEarningInr,
                    captainNetRideEarningInr = settlement.captainNetRideEarningInr + updatedRide.tipInr.coerceAtLeast(0L),
                    isOnlineSettled = settlement.isPureWalletRide,
                    paymentMethodLabel = updatedRide.paymentMethodDisplayLabel,
                    autoOffDutyTriggered = autoOffDutyTriggered,
                    newCaptainWalletBalance = projectedCaptainWalletBalance,
                    maxNegativeLimitInr = maxNegativeLimitInr,
                    emergencyEnded = updatedRide.emergencyEnded,
                    challengeRewardGranted = challengeRewardGranted,
                    challengeProgressText = challengeProgressText
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelRide(rideId: String): Result<Unit> =
        cancelRideWithReason(
            rideId = rideId,
            cancelledBy = "USER",
            reason = "Cancelled by user",
            autoReassignForUser = false
        ).map { Unit }

    /**
     * Cancels an ACCEPTED ride before OTP verification with a structured reason.
     * - Strictly blocks cancellation once ride status is ONGOING or COMPLETED (Anti-Fraud OTP Lock).
     * - When cancelled by CAPTAIN with autoReassignForUser=true: re-queues /dispatch_requests/{reqId}
     *   carrying walletPaidAmount & cashToPay forward seamlessly.
     * - Otherwise (User cancels or Captain cancels without reassign): immediately refunds walletPaidAmount
     *   back into users/{passengerUid}/walletBalance and logs "Ride Cancelled Refund".
     */
    suspend fun cancelRideWithReason(
        rideId: String,
        cancelledBy: String,
        reason: String,
        autoReassignForUser: Boolean
    ): Result<String?> {
        return try {
            val cleanRole = if (cancelledBy.equals("CAPTAIN", ignoreCase = true)) "CAPTAIN" else "USER"
            val cleanReason = reason.trim().ifBlank { "Ride cancelled" }.take(180)
            val nowMillis = System.currentTimeMillis()

            val rideRef = rtdb.getReference("rides").child(rideId)
            val rideSnap = fetchSnapshotOnce(rideRef)
            val preRide = rideSnap.toSawariRide()
                ?: return Result.failure(IllegalStateException("Ride not found."))

            if (preRide.status == RideStatus.CANCELLED.wireValue) {
                return Result.success(null)
            }
            if (!SawariAntiFraudGuard.canCancelActiveRide(preRide.status)) {
                return Result.failure(IllegalStateException("Cannot cancel after ride has started (OTP verified)."))
            }

            // Atomically transition ACCEPTED/SEARCHING -> CANCELLED so double-taps cannot double-refund
            // or spawn duplicate reassignment requests.
            val committedCancelSnap: DataSnapshot? = withTimeout(12_000L) {
                suspendCancellableCoroutine { cont ->
                    rideRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.success(currentData)
                            val st = currentData.child("status").getValue(String::class.java).orEmpty()
                            if (!SawariAntiFraudGuard.canCancelActiveRide(st)) {
                                return Transaction.abort()
                            }
                            currentData.child("status").value = RideStatus.CANCELLED.wireValue
                            currentData.child("cancelledBy").value = cleanRole
                            currentData.child("cancellationReason").value = cleanReason
                            currentData.child("cancelledAt").value = nowMillis
                            currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                            return Transaction.success(currentData)
                        }

                        override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                !committed -> cont.resume(null)
                                else -> cont.resume(snapshot)
                            }
                        }
                    })
                }
            }
            if (committedCancelSnap == null) {
                return Result.failure(IllegalStateException("Ride was already started or cancelled."))
            }
            val ride = committedCancelSnap.toSawariRide() ?: preRide

            val cancelLogId = rtdb.getReference("cancellation_logs").push().key ?: "cancel_$nowMillis"
            val adminLogId = rtdb.getReference("admin_logs").push().key ?: "log_$nowMillis"

            val updates = mutableMapOf<String, Any?>(
                "rides/$rideId/captainSelfieBase64" to "",
                "cancellation_logs/$cancelLogId" to mapOf(
                    "rideId" to rideId,
                    "passengerUid" to ride.passengerUid,
                    "passengerName" to ride.passengerName,
                    "captainUid" to ride.captainUid,
                    "captainName" to ride.captainName,
                    "cancelledBy" to cleanRole,
                    "reason" to cleanReason,
                    "createdAt" to ServerValue.TIMESTAMP
                ),
                "admin_logs/$adminLogId" to adminLogMap(
                    action = "RIDE_CANCELLED_$cleanRole",
                    targetId = rideId,
                    details = "$cleanRole cancelled ride (${ride.passengerName} / ${ride.captainName}): $cleanReason"
                )
            )

            var reassignedRequestId: String? = null
            if (cleanRole == "CAPTAIN" && autoReassignForUser && ride.passengerUid.isNotBlank()) {
                val reqRef = rtdb.getReference("dispatch_requests").push()
                val reqId = reqRef.key ?: "reassign_$nowMillis"
                reassignedRequestId = reqId
                val rejectedMap = if (ride.captainUid.isNotBlank()) {
                    mapOf(ride.captainUid to true)
                } else {
                    emptyMap<String, Any>()
                }
                updates["dispatch_requests/$reqId"] = mapOf(
                    "passengerUid" to ride.passengerUid,
                    "passengerName" to ride.passengerName.take(80),
                    "passengerPhone" to ride.passengerPhone.take(15),
                    "vehicleType" to ride.vehicleType,
                    "bookingCategory" to ride.bookingCategory,
                    "seatsCount" to ride.seatsCount.coerceAtLeast(1),
                    "pickupAddress" to ride.pickupAddress,
                    "pickupLat" to ride.pickupLat,
                    "pickupLng" to ride.pickupLng,
                    "dropAddress" to ride.dropAddress,
                    "dropLat" to ride.dropLat,
                    "dropLng" to ride.dropLng,
                    "distanceKm" to ride.distanceKm,
                    "etaMinutes" to ride.etaMinutes,
                    "originalFareInr" to ride.totalRideFareInr,
                    "discountInr" to ride.discountInr,
                    "promoCode" to ride.promoCode,
                    "fareInr" to ride.fareInr,
                    "platformFeeInr" to ride.platformFeeInr,
                    "captainEarningInr" to ride.effectiveCaptainEarningInr,
                    "useWallet" to (ride.useWallet || ride.walletPaidAmount > 0L),
                    "walletPaidAmount" to ride.walletPaidAmount,
                    "cashToPay" to ride.effectiveCashToPayInr,
                    "walletDeducted" to ride.walletDeducted,
                    "walletRefunded" to false,
                    "claimedBy" to "",
                    "rejectedBy" to rejectedMap,
                    "createdAt" to ServerValue.TIMESTAMP
                )
            } else {
                val refundAmount = if (ride.passengerUid.isNotBlank()) {
                    resolvePreOtpCancelWalletRefundInr(
                        walletPaidAmountInr = ride.walletPaidAmount,
                        walletDeducted = ride.walletDeducted,
                        walletRefunded = ride.walletRefunded
                    )
                } else {
                    0L
                }
                if (refundAmount > 0L) {
                    updates["rides/$rideId/walletRefunded"] = true
                    updates["users/${ride.passengerUid}/walletBalance"] = ServerValue.increment(refundAmount)
                    updates["users/${ride.passengerUid}/updatedAt"] = ServerValue.TIMESTAMP
                    updates["users/${ride.passengerUid}/walletTransactions/refund_ride_$rideId"] = mapOf(
                        "type" to "RIDE_CANCELLED_REFUND",
                        "title" to "Ride Cancelled Refund",
                        "direction" to "CREDIT",
                        "amount" to refundAmount,
                        "description" to "Instant wallet refund for cancelled ride (#${rideId.takeLast(6)})",
                        "referenceId" to rideId,
                        "createdAt" to ServerValue.TIMESTAMP
                    )
                } else if (!ride.walletDeducted && ride.walletPaidAmount > 0L) {
                    // Wallet was never deducted (deferred until OTP), so clear planned amount with zero ledger spam
                    updates["rides/$rideId/walletPaidAmount"] = 0L
                }
            }

            if (cleanRole == "USER" && ride.captainUid.isNotBlank()) {
                updates["pushNotifications/captains/${ride.captainUid}/cancelled_$rideId"] = buildPushEventMap(
                    type = "ride_cancelled",
                    title = "Ride Cancelled by Passenger",
                    body = "${ride.passengerName.ifBlank { "Passenger" }} cancelled the ride: $cleanReason",
                    channelId = Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL,
                    rideId = rideId
                )
            } else if (cleanRole == "CAPTAIN" && ride.passengerUid.isNotBlank()) {
                updates["pushNotifications/users/${ride.passengerUid}/cancelled_$rideId"] = buildPushEventMap(
                    type = "ride_cancelled",
                    title = "Ride Cancelled by Captain",
                    body = "Captain cancelled ($cleanReason). Searching for another nearby Captain.",
                    channelId = Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL,
                    rideId = rideId
                )
            }

            withTimeout(12_000L) {
                rootRef.updateChildren(updates).await()
            }
            Result.success(reassignedRequestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitUserCaptainRating(
        rideId: String,
        rating: Long,
        skipped: Boolean,
        tipInr: Long = 0L
    ): Result<Unit> {
        return try {
            val safeTip = Sawari.com.model.clampPassengerTipInr(tipInr)
            val updates = mutableMapOf<String, Any?>()
            if (skipped) {
                updates["rides/$rideId/ratingSkipped"] = true
                updates["rides/$rideId/updatedAt"] = ServerValue.TIMESTAMP
            } else {
                require(rating in 1L..5L) { "Select 1 to 5 stars" }
                updates["rides/$rideId/rating"] = rating
                updates["rides/$rideId/ratingSkipped"] = false
                updates["rides/$rideId/updatedAt"] = ServerValue.TIMESTAMP
            }
            if (safeTip > 0L) {
                val rideRef = rtdb.getReference("rides").child(rideId)
                val rideSnap = fetchSnapshotOnce(rideRef)
                val ride = rideSnap.toSawariRide()
                    ?: return Result.failure(IllegalStateException("Ride not found."))
                require(ride.status == RideStatus.COMPLETED.wireValue) {
                    "Tips can only be sent for completed rides."
                }
                val passengerUid = ride.passengerUid
                val captainUid = ride.captainUid
                require(passengerUid.isNotBlank() && captainUid.isNotBlank() && passengerUid != captainUid) {
                    "Invalid tip recipient."
                }

                // 1. Atomically claim one-time tip slot on the ride (prevents double-tipping)
                val tipSlotClaimed = withTimeout(10_000L) {
                    suspendCancellableCoroutine<Boolean> { cont ->
                        rideRef.child("tipInr").runTransaction(object : Transaction.Handler {
                            override fun doTransaction(currentData: MutableData): Transaction.Result {
                                val existing = (currentData.value as? Number)?.toLong() ?: 0L
                                if (existing > 0L) return Transaction.abort()
                                currentData.value = safeTip
                                return Transaction.success(currentData)
                            }

                            override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                                if (!cont.isActive) return
                                if (error != null) cont.resumeWithException(error.toException())
                                else cont.resume(committed)
                            }
                        })
                    }
                }
                if (tipSlotClaimed) {
                    // 2. Atomically deduct tip from passenger's Main Wallet (Bonus Wallet cannot be converted to Captain cash)
                    val userBalRef = rtdb.getReference("users").child(passengerUid).child("walletBalance")
                    val deducted = withTimeout(10_000L) {
                        suspendCancellableCoroutine<Boolean> { cont ->
                            userBalRef.runTransaction(object : Transaction.Handler {
                                override fun doTransaction(currentData: MutableData): Transaction.Result {
                                    val liveBal = (currentData.value as? Number)?.toDouble() ?: 0.0
                                    if (liveBal + 1e-6 < safeTip.toDouble()) {
                                        return Transaction.abort()
                                    }
                                    currentData.value = (liveBal - safeTip.toDouble()).coerceAtLeast(0.0)
                                    return Transaction.success(currentData)
                                }

                                override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                                    if (!cont.isActive) return
                                    if (error != null) cont.resumeWithException(error.toException())
                                    else cont.resume(committed)
                                }
                            })
                        }
                    }
                    if (!deducted) {
                        // Roll back tip slot on ride if passenger lacks Main Wallet balance
                        runCatching { rideRef.child("tipInr").setValue(0L).await() }
                        return Result.failure(
                            IllegalStateException("Insufficient Main Wallet balance to send ₹$safeTip tip. Add money to your wallet first.")
                        )
                    }

                    val passengerName = ride.passengerName.ifBlank { "Passenger" }
                    updates["users/$passengerUid/updatedAt"] = ServerValue.TIMESTAMP
                    updates["users/$passengerUid/walletTransactions/tip_$rideId"] = mapOf(
                        "type" to "CAPTAIN_TIP_PAID",
                        "title" to "Tip Paid to Captain",
                        "direction" to "DEBIT",
                        "amount" to safeTip,
                        "description" to "100% tip sent to ${ride.captainName.ifBlank { "Captain" }} • Ride #${rideId.takeLast(6)}",
                        "referenceId" to rideId,
                        "createdAt" to ServerValue.TIMESTAMP
                    )
                    updates["captains/$captainUid/promoWalletBalance"] = ServerValue.increment(safeTip)
                    updates["captains/$captainUid/updatedAt"] = ServerValue.TIMESTAMP
                    updates["captains/$captainUid/promoTransactions/tip_$rideId"] = mapOf(
                        "type" to "CAPTAIN_TIP",
                        "title" to "Passenger Tip Received",
                        "direction" to "CREDIT",
                        "amount" to safeTip,
                        "description" to "100% passenger tip from $passengerName • Ride #${rideId.takeLast(6)}",
                        "referenceId" to rideId,
                        "status" to "completed",
                        "createdAt" to ServerValue.TIMESTAMP
                    )
                }
            }
            rootRef.updateChildren(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitCaptainPassengerRating(
        rideId: String,
        rating: Long,
        skipped: Boolean
    ): Result<Unit> {
        return try {
            val updates = if (skipped) {
                mapOf<String, Any?>(
                    "rides/$rideId/passengerRatingSkipped" to true,
                    "rides/$rideId/updatedAt" to ServerValue.TIMESTAMP
                )
            } else {
                require(rating in 1L..5L) { "Select 1 to 5 stars" }
                mapOf<String, Any?>(
                    "rides/$rideId/passengerRating" to rating,
                    "rides/$rideId/passengerRatingSkipped" to false,
                    "rides/$rideId/updatedAt" to ServerValue.TIMESTAMP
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

    // ---- CAPTAIN ON-DUTY SELFIE VERIFICATION LOGS ----

    /**
     * Records a VERIFIED On-Duty live selfie in Firebase WITHOUT duplicating
     * the heavy Base64 image across two nodes:
     * - Failed verification attempts are NOT saved.
     * - Full Base64 image is stored ONCE under `duty_selfie_logs/{logId}`
     * - Lightweight metadata index is stored under `captains/{uid}/dutySelfieLogs/{dateKey}/{logId}`
     * - Entries are tagged with `expiresAt` (24 hours) and auto-deleted by [SawariDataRetentionCleaner].
     */
    suspend fun recordOnDutySelfieLog(
        captain: SawariCaptain,
        matched: Boolean,
        livenessPassed: Boolean,
        confidenceScore: Double,
        failureReason: String,
        selfieBase64: String
    ): Result<Unit> {
        if (!matched || !livenessPassed) {
            return Result.success(Unit)
        }
        return try {
            val nowMillis = System.currentTimeMillis()
            val expiresAtMillis = nowMillis + DATA_RETENTION_24H_MS
            val dateKey = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
                .format(java.util.Date(nowMillis))
            val logId = rtdb.getReference("duty_selfie_logs").push().key ?: "selfie_$nowMillis"
            val fullPayload = mapOf(
                "captainUid" to captain.userId,
                "captainName" to captain.name.take(80),
                "captainPhone" to captain.phone.take(15),
                "vehicleNumber" to captain.vehicleNumber.take(24),
                "dateKey" to dateKey,
                "matched" to true,
                "livenessPassed" to true,
                "confidenceScore" to confidenceScore,
                "failureReason" to "",
                "selfieBase64" to selfieBase64,
                "createdAt" to ServerValue.TIMESTAMP,
                "expiresAt" to expiresAtMillis
            )
            // Lightweight captain index without duplicating Base64 blob
            val lightweightSummary = mapOf(
                "logId" to logId,
                "dateKey" to dateKey,
                "matched" to true,
                "livenessPassed" to true,
                "confidenceScore" to confidenceScore,
                "failureReason" to "",
                "createdAt" to ServerValue.TIMESTAMP,
                "expiresAt" to expiresAtMillis
            )
            val updates = mapOf<String, Any?>(
                "duty_selfie_logs/$logId" to fullPayload,
                "captains/${captain.userId}/dutySelfieLogs/$dateKey/$logId" to lightweightSummary
            )
            rootRef.updateChildren(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- DUTY PASS PLANS (appConfig/dutyPassPlans) & UPI REQUESTS (dutyPassRequests) ----

    fun observeDutyPassPlans(): Flow<List<DutyPassPlan>> =
        observeNode(rtdb.getReference("appConfig").child("dutyPassPlans")) { snap ->
            snap.children.mapNotNull { it.toDutyPassPlan() }
                .sortedWith(compareBy<DutyPassPlan> { it.offerPrice }.thenBy { it.durationHours })
        }

    /**
     * Instant one-time Free Trial activation (offerPrice == 0) without UPI payment.
     * Atomically locks `freeTrialUsed` via RTDB transaction so double-taps cannot claim twice.
     */
    suspend fun activateCaptainFreeTrial(
        captain: SawariCaptain,
        plan: DutyPassPlan
    ): Result<DutyPassPurchaseResult> {
        return try {
            require(plan.isActive && plan.offerPrice == 0L) {
                "Selected plan is not an active Free Trial."
            }
            val capRef = rtdb.getReference("captains").child(captain.userId)
            var txError: String? = null
            val capSnap = withTimeout(12_000L) {
                suspendCancellableCoroutine<DataSnapshot> { cont ->
                    capRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) return Transaction.success(currentData)
                            val kyc = currentData.child("kycStatus").getValue(String::class.java).orEmpty()
                            if (kyc != KycStatus.APPROVED.wireValue) {
                                txError = "Captain KYC must be approved first."
                                return Transaction.abort()
                            }
                            if (currentData.child("dutyPassPaused").getValue(Boolean::class.java) == true) {
                                txError = "Your Duty Pass has been paused by Admin. Please contact Support."
                                return Transaction.abort()
                            }
                            if (currentData.child("freeTrialUsed").getValue(Boolean::class.java) == true) {
                                txError = "You have already used your one-time Free Trial pass."
                                return Transaction.abort()
                            }
                            currentData.child("freeTrialUsed").value = true
                            currentData.child("updatedAt").value = ServerValue.TIMESTAMP
                            return Transaction.success(currentData)
                        }

                        override fun onComplete(error: DatabaseError?, committed: Boolean, snapshot: DataSnapshot?) {
                            if (!cont.isActive) return
                            when {
                                error != null -> cont.resumeWithException(error.toException())
                                !committed || snapshot == null -> cont.resumeWithException(
                                    IllegalStateException(txError ?: "You have already used your one-time Free Trial pass.")
                                )
                                else -> cont.resume(snapshot)
                            }
                        }
                    })
                }
            }
            val latest = capSnap.toSawariCaptain()
                ?: return Result.failure(IllegalStateException("Captain profile not found."))

            val nowMillis = System.currentTimeMillis()
            val passKey = rtdb.getReference("duty_passes").push().key ?: "trial_$nowMillis"
            val purchasePlan = planDutyPassPurchase(
                currentActive = latest.activeDutyPass,
                legacyExpiresAt = latest.dutyPassExpiresAt,
                queuedPasses = latest.sortedQueuedDutyPasses,
                isPaused = latest.dutyPassPaused,
                newPassId = passKey,
                plan = plan,
                source = "FREE_TRIAL",
                priceInr = 0L,
                nowMillis = nowMillis
            )

            val updates = mutableMapOf<String, Any?>(
                "captains/${captain.userId}/freeTrialUsed" to true,
                "captains/${captain.userId}/updatedAt" to ServerValue.TIMESTAMP
            )

            purchasePlan.autoActivatedBeforePurchase?.let { promoted ->
                updates["captains/${captain.userId}/activeDutyPass"] = promoted.toFirebaseMap()
                updates["captains/${captain.userId}/dutyPassExpiresAt"] = promoted.expiresAt
                updates["captains/${captain.userId}/dutyPassPaused"] = false
                updates["captains/${captain.userId}/dutyPassRemainingMs"] = 0L
                updates["captains/${captain.userId}/queuedDutyPasses/${promoted.id}"] = null
            }

            if (purchasePlan.wasQueued) {
                updates["captains/${captain.userId}/queuedDutyPasses/$passKey"] = purchasePlan.newEntry.toFirebaseMap()
                updates["duty_passes/$passKey"] = mapOf(
                    "captainId" to captain.userId,
                    "captainName" to captain.name.take(80),
                    "planId" to plan.id,
                    "durationLabel" to plan.name,
                    "durationHours" to plan.durationHours,
                    "durationDays" to (plan.durationHours / 24L).coerceAtLeast(1L),
                    "amountPaid" to 0L,
                    "status" to DutyPassEntryStatus.QUEUED.wireValue,
                    "purchasedAt" to nowMillis,
                    "activatedAt" to 0L,
                    "expiresAt" to 0L,
                    "activatedBy" to "FREE_TRIAL_QUEUED"
                )
            } else {
                updates["captains/${captain.userId}/activeDutyPass"] = purchasePlan.newEntry.toFirebaseMap()
                updates["captains/${captain.userId}/dutyPassExpiresAt"] = purchasePlan.effectiveExpiresAt
                updates["captains/${captain.userId}/dutyPassPaused"] = false
                updates["captains/${captain.userId}/dutyPassRemainingMs"] = 0L
                updates["duty_passes/$passKey"] = mapOf(
                    "captainId" to captain.userId,
                    "captainName" to captain.name.take(80),
                    "planId" to plan.id,
                    "durationLabel" to plan.name,
                    "durationHours" to plan.durationHours,
                    "durationDays" to (plan.durationHours / 24L).coerceAtLeast(1L),
                    "amountPaid" to 0L,
                    "status" to DutyPassEntryStatus.ACTIVE.wireValue,
                    "purchasedAt" to nowMillis,
                    "activatedAt" to nowMillis,
                    "expiresAt" to purchasePlan.effectiveExpiresAt,
                    "activatedBy" to "FREE_TRIAL_SELF_ACTIVATE"
                )
            }

            rootRef.updateChildren(updates).await()
            Result.success(
                DutyPassPurchaseResult(
                    entry = purchasePlan.newEntry,
                    wasQueued = purchasePlan.wasQueued,
                    queuePosition = purchasePlan.queuePosition
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Submits a Captain's UPI payment proof (12-digit UTR + optional Base64 screenshot)
     * into dutyPassRequests/{requestId} with global duplicate-UTR atomic lock & 1-pending-request guard.
     */
    suspend fun submitDutyPassRequest(
        captain: SawariCaptain,
        plan: DutyPassPlan,
        utrNumber: String,
        screenshotBase64: String
    ): Result<String> {
        return try {
            val cleanUtr = utrNumber.filter { it.isDigit() }
            require(cleanUtr.length == 12) { "Please enter a valid 12-digit UTR / Transaction ID." }
            require(plan.isActive && plan.activePrice > 0L) { "Selected pass plan is not available for UPI payment." }

            // Enforce 1 pending Duty Pass request per Captain
            val existingReqs = runCatching {
                fetchSnapshotOnce(rtdb.getReference("dutyPassRequests"))
            }.getOrNull()
            val hasPendingPassReq = existingReqs?.children?.any {
                it.str("captainUid") == captain.userId && it.str("status").equals("pending", ignoreCase = true)
            } == true
            require(!hasPendingPassReq) {
                "You already have a pending Duty Pass request. Wait for Admin verification first."
            }

            val reqRef = rtdb.getReference("dutyPassRequests").push()
            val requestId = reqRef.key ?: "dpr_${System.currentTimeMillis()}"

            // Atomic global duplicate-UTR lock across top-ups and duty pass requests
            claimUniqueKeyAtomically(
                ref = rtdb.getReference("usedUtrNumbers").child(cleanUtr),
                payload = mapOf(
                    "requestId" to requestId,
                    "captainUid" to captain.userId,
                    "purpose" to "DUTY_PASS",
                    "amount" to plan.activePrice,
                    "createdAt" to ServerValue.TIMESTAMP
                ),
                alreadyExistsMessage = "Duplicate UTR detected: UTR $cleanUtr has already been submitted."
            )

            val payload = mapOf(
                "captainUid" to captain.userId,
                "captainName" to captain.name.take(80),
                "captainPhone" to captain.phone.take(20),
                "planId" to plan.id,
                "planName" to plan.name.take(60),
                "durationHours" to plan.durationHours,
                "amountPaid" to plan.activePrice,
                "utrNumber" to cleanUtr,
                "screenshotBase64" to screenshotBase64,
                "status" to "pending",
                "rejectionReason" to "",
                "createdAt" to ServerValue.TIMESTAMP,
                "updatedAt" to ServerValue.TIMESTAMP
            )

            withTimeout(15_000L) {
                reqRef.setValue(payload).await()
            }
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeCaptainDutyPassRequests(captainUid: String): Flow<List<DutyPassRequest>> =
        observeNode(rtdb.getReference("dutyPassRequests")) { snap ->
            snap.children.mapNotNull { it.toDutyPassRequest() }
                .filter { it.captainUid == captainUid }
                .sortedByDescending { it.createdAt }
        }

    private fun isPassengerReferralEnabled(snap: DataSnapshot?): Boolean {
        if (snap == null || !snap.exists()) return true
        val legacy = snap.bool("enabled", true)
        return if (snap.hasChild("passengerReferralEnabled")) {
            snap.bool("passengerReferralEnabled", legacy)
        } else {
            legacy
        }
    }

    private fun passengerRewardAmountInr(snap: DataSnapshot?): Long {
        if (snap == null || !snap.exists()) return 25L
        return if (snap.hasChild("passengerRewardAmount")) {
            snap.lng("passengerRewardAmount", 25L)
        } else {
            snap.lng("userReferralBonusInr", 25L)
        }.coerceAtLeast(0L)
    }

    private fun isCaptainReferralEnabled(snap: DataSnapshot?): Boolean {
        if (snap == null || !snap.exists()) return true
        val legacy = snap.bool("enabled", true)
        return if (snap.hasChild("captainReferralEnabled")) {
            snap.bool("captainReferralEnabled", legacy)
        } else {
            legacy
        }
    }

    private fun captainRewardAmountInr(snap: DataSnapshot?): Long {
        if (snap == null || !snap.exists()) return 50L
        return if (snap.hasChild("captainRewardAmount")) {
            snap.lng("captainRewardAmount", 50L)
        } else {
            50L
        }.coerceAtLeast(0L)
    }

    private fun adminLogMap(
        action: String,
        targetId: String,
        details: String
    ): Map<String, Any> =
        mapOf(
            "adminEmail" to "System",
            "actionById" to "SYSTEM",
            "actionByName" to "System",
            "action" to action.take(80),
            "targetId" to targetId.take(128),
            "details" to details.take(300),
            "createdAt" to ServerValue.TIMESTAMP
        )

    // ---- ACCOUNT DELETION REQUESTS (USER & CAPTAIN) ----

    private fun DataSnapshot.toAccountDeletionRequest(): AccountDeletionRequest? {
        if (!exists()) return null
        val idVal = str("id").ifBlank { key.orEmpty() }
        if (idVal.isBlank()) return null
        return AccountDeletionRequest(
            id = idVal,
            accountRole = str("accountRole", "USER"),
            uid = str("uid"),
            name = str("name"),
            phone = str("phone"),
            vehicleType = str("vehicleType"),
            vehicleNumber = str("vehicleNumber"),
            walletBalance = lng("walletBalance", 0L),
            bonusWalletBalance = lng("bonusWalletBalance", 0L),
            reasonCode = str("reasonCode"),
            reasonText = str("reasonText"),
            customDetails = str("customDetails"),
            status = str("status", "pending"),
            requestedAt = lng("requestedAt", 0L),
            processedAt = lng("processedAt", 0L),
            processedBy = str("processedBy"),
            adminNote = str("adminNote")
        )
    }

    fun observeAccountDeletionRequest(role: String, uid: String): Flow<AccountDeletionRequest?> =
        observeNode(
            rtdb.getReference("account_deletion_requests")
                .child(accountDeletionRequestKey(role, uid))
        ) { it.toAccountDeletionRequest() }

    suspend fun submitAccountDeletionRequest(
        accountRole: String,
        uid: String,
        name: String,
        phone: String,
        reasonCode: String,
        reasonText: String,
        customDetails: String,
        vehicleType: String = "",
        vehicleNumber: String = "",
        walletBalance: Long = 0L,
        bonusWalletBalance: Long = 0L
    ): Result<Unit> {
        return try {
            val cleanUid = uid.trim()
            require(cleanUid.isNotBlank()) { "Account session missing." }
            val normalizedRole = if (accountRole.equals("CAPTAIN", ignoreCase = true)) "CAPTAIN" else "USER"
            val reqId = accountDeletionRequestKey(normalizedRole, cleanUid)
            val profileRoot = if (normalizedRole == "CAPTAIN") "captains" else "users"
            val cleanReasonText = reasonText.trim().take(200)
            val cleanDetails = customDetails.trim().take(300)
            val summaryReason = listOf(cleanReasonText, cleanDetails)
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(" - ")
                .take(250)
            val logId = rtdb.getReference("admin_logs").push().key ?: "del_${System.currentTimeMillis()}"

            val updates = mapOf<String, Any?>(
                "account_deletion_requests/$reqId" to mapOf(
                    "id" to reqId,
                    "accountRole" to normalizedRole,
                    "uid" to cleanUid,
                    "name" to name.trim().take(80),
                    "phone" to phone.trim().take(20),
                    "vehicleType" to vehicleType.trim().take(40),
                    "vehicleNumber" to vehicleNumber.trim().take(32),
                    "walletBalance" to walletBalance,
                    "bonusWalletBalance" to bonusWalletBalance,
                    "reasonCode" to reasonCode.trim().take(40),
                    "reasonText" to cleanReasonText,
                    "customDetails" to cleanDetails,
                    "status" to "pending",
                    "requestedAt" to ServerValue.TIMESTAMP,
                    "updatedAt" to ServerValue.TIMESTAMP
                ),
                "$profileRoot/$cleanUid/accountDeletionRequested" to true,
                "$profileRoot/$cleanUid/accountDeletionStatus" to "pending",
                "$profileRoot/$cleanUid/accountDeletionReason" to summaryReason,
                "$profileRoot/$cleanUid/accountDeletionRequestedAt" to ServerValue.TIMESTAMP,
                "admin_logs/$logId" to adminLogMap(
                    action = "ACCOUNT_DELETION_REQUESTED",
                    targetId = reqId,
                    details = "$normalizedRole ${name.ifBlank { cleanUid }} requested deletion: $summaryReason"
                )
            )
            rootRef.updateChildren(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun cancelAccountDeletionRequest(accountRole: String, uid: String): Result<Unit> {
        return try {
            val cleanUid = uid.trim()
            require(cleanUid.isNotBlank()) { "Account session missing." }
            val normalizedRole = if (accountRole.equals("CAPTAIN", ignoreCase = true)) "CAPTAIN" else "USER"
            val reqId = accountDeletionRequestKey(normalizedRole, cleanUid)
            val profileRoot = if (normalizedRole == "CAPTAIN") "captains" else "users"
            val updates = mapOf<String, Any?>(
                "account_deletion_requests/$reqId" to null,
                "$profileRoot/$cleanUid/accountDeletionRequested" to false,
                "$profileRoot/$cleanUid/accountDeletionStatus" to "",
                "$profileRoot/$cleanUid/accountDeletionReason" to "",
                "$profileRoot/$cleanUid/accountDeletionRequestedAt" to 0L
            )
            rootRef.updateChildren(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

