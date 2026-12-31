package Sawari.com.data

import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.AdMobAudience
import Sawari.com.model.AdMobConfig
import Sawari.com.model.AdMobSettings
import Sawari.com.model.AppSettings
import Sawari.com.model.BANNER_TARGET_BOTH
import Sawari.com.model.BANNER_TARGET_CAPTAIN
import Sawari.com.model.BANNER_TARGET_USER
import Sawari.com.model.BannerAd
import Sawari.com.model.resolveAdMobConfig
import Sawari.com.model.resolveAdMobInterfaceSettings
import Sawari.com.model.CaptainChallengeProgress
import Sawari.com.model.CaptainDutyPassEntry
import Sawari.com.model.DEFAULT_AUTO_DISPATCH_RADIUS_KM
import Sawari.com.model.DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR
import Sawari.com.model.DEFAULT_PLATFORM_FEE_INR
import Sawari.com.model.DutyPassEntryStatus
import Sawari.com.model.DutyPassPlan
import Sawari.com.model.DutyPassPurchaseResult
import Sawari.com.model.FAV_TAG_HOME
import Sawari.com.model.FAV_TAG_OTHER
import Sawari.com.model.FAV_TAG_WORK
import Sawari.com.model.FareSettings
import Sawari.com.model.FareSlabConfig
import Sawari.com.model.FavoriteLocation
import Sawari.com.model.GlobalFreePassCampaign
import Sawari.com.model.KycStatus
import Sawari.com.model.MAX_AUTO_DISPATCH_RADIUS_KM
import Sawari.com.model.MAX_USER_WALLET_TOPUP_INR
import Sawari.com.model.MIN_AUTO_DISPATCH_RADIUS_KM
import Sawari.com.model.MIN_CAPTAIN_WALLET_TOPUP_INR
import Sawari.com.model.MIN_USER_WALLET_TOPUP_INR
import Sawari.com.model.OperationsSettings
import Sawari.com.model.PromoTransaction
import Sawari.com.model.ReferralSettings
import Sawari.com.model.RideChallenge
import Sawari.com.model.RideChatMessage
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariUser
import Sawari.com.model.UserPromo
import Sawari.com.model.UserWalletTopUpRequest
import Sawari.com.model.WalletTopUpRequest
import Sawari.com.model.calculateBonusAndMainWalletDeduction
import Sawari.com.model.canCaptainAcceptChallenge
import Sawari.com.model.planDutyPassPurchase
import Sawari.com.model.resolveDutyPassQueueState
import Sawari.com.model.sortQueuedDutyPassesFifo
import Sawari.com.model.validateCaptainTopUpSubmission
import Sawari.com.model.validateUserWalletTopUpSubmission
import Sawari.com.util.SawariAntiFraudGuard
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.DatabaseReference
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.MutableData
import com.google.firebase.database.ServerValue
import com.google.firebase.database.Transaction
import com.google.firebase.database.ValueEventListener
import java.util.Collections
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

private const val SAWARI_GROWTH_RTDB_URL = "https://sawari-d41ac-default-rtdb.firebaseio.com"

class SawariGrowthRepository(
    private val rtdb: FirebaseDatabase = FirebaseDatabase.getInstance(SAWARI_GROWTH_RTDB_URL)
) {
    private val rootRef: DatabaseReference get() = rtdb.reference
    private val inFlightPayoutCaptains: MutableSet<String> = Collections.synchronizedSet(mutableSetOf())

    /**
     * Atomically claims a unique RTDB key (such as a Razorpay payment ID or 12-digit UTR)
     * via `runTransaction`. Aborts if the key already exists so simultaneous retries or replay
     * attempts can NEVER credit a wallet or submit a duplicate UTR twice.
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

    private suspend fun fetchOnce(ref: DatabaseReference): DataSnapshot =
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
        child(key).value?.toString() ?: default

    private fun DataSnapshot.lng(key: String, default: Long = 0L): Long =
        when (val v = child(key).value) {
            is Long -> v
            is Int -> v.toLong()
            is Double -> v.toLong()
            is String -> v.toLongOrNull() ?: default
            else -> default
        }

    private fun DataSnapshot.dbl(key: String, default: Double = 0.0): Double =
        when (val v = child(key).value) {
            is Double -> v
            is Float -> v.toDouble()
            is Long -> v.toDouble()
            is Int -> v.toDouble()
            is String -> v.toDoubleOrNull() ?: default
            else -> default
        }

    private fun DataSnapshot.bool(key: String, default: Boolean = false): Boolean =
        when (val v = child(key).value) {
            is Boolean -> v
            is String -> v.equals("true", ignoreCase = true)
            else -> default
        }

    private fun DataSnapshot.toUserPromo(): UserPromo? {
        if (!exists()) return null
        val id = str("id").ifBlank { key.orEmpty() }
        val code = str("code").trim().uppercase()
        if (code.isBlank()) return null
        return UserPromo(
            id = id,
            code = code,
            discountType = str("discountType", "FLAT").uppercase(),
            discountValue = lng("discountValue", 0L).coerceAtLeast(0L),
            maxDiscountInr = lng("maxDiscountInr", 0L).coerceAtLeast(0L),
            minRideFare = lng("minRideFare", 0L).coerceAtLeast(0L),
            description = str("description"),
            isActive = bool("isActive", true),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    private fun DataSnapshot.toPromoTransaction(): PromoTransaction? {
        if (!exists()) return null
        val exactAmt = dbl("amount", Double.NaN).let { parsed ->
            if (parsed.isNaN()) lng("amount", 0L).toDouble() else parsed
        }.coerceAtLeast(0.0)
        return PromoTransaction(
            id = key.orEmpty(),
            type = str("type", "RIDE_CREDIT"),
            direction = str("direction", "CREDIT"),
            amount = kotlin.math.floor(exactAmt + 1e-6).toLong().coerceAtLeast(0L),
            exactAmount = exactAmt,
            description = str("description"),
            referenceId = str("referenceId"),
            status = str("status", "completed"),
            createdAt = lng("createdAt", 0L)
        )
    }

    private fun DataSnapshot.toWalletTopUpRequest(): WalletTopUpRequest? {
        if (!exists()) return null
        return WalletTopUpRequest(
            id = key.orEmpty(),
            captainUid = str("captainUid"),
            captainName = str("captainName"),
            captainPhone = str("captainPhone"),
            amount = lng("amount", 0L).coerceAtLeast(0L),
            utrNumber = str("utrNumber"),
            screenshotBase64 = str("screenshotBase64"),
            status = str("status", "pending"),
            isFakeProof = bool("isFakeProof", false),
            rejectionReason = str("rejectionReason"),
            actionByName = str("actionByName"),
            actionById = str("actionById"),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    // ---- 1. USER PROMOS (appConfig/userPromos) ----

    fun observeUserPromos(): Flow<List<UserPromo>> =
        observeNode(rtdb.getReference("appConfig").child("userPromos")) { snap ->
            snap.children.mapNotNull { it.toUserPromo() }
                .sortedByDescending { it.updatedAt }
        }

    // ---- 2. CAPTAIN PROMO WALLET, TRANSACTIONS & PAYOUTS ----

    fun observeCaptainPromoTransactions(captainUid: String): Flow<List<PromoTransaction>> =
        observeNode(
            rtdb.getReference("captains").child(captainUid).child("promoTransactions")
        ) { snap ->
            snap.children.mapNotNull { it.toPromoTransaction() }
                .sortedByDescending { it.createdAt }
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

    /**
     * Option A: Buy Duty Pass directly using Captain's wallet balance (atomic ServerValue.increment).
     * - If the Captain has no active pass, activates immediately as `activeDutyPass` + `dutyPassExpiresAt`.
     * - If the Captain already has an active pass, stores the new pass in `queuedDutyPasses` (standby FIFO queue)
     *   so it automatically activates upon expiration of the current pass.
     */
    suspend fun buyDutyPassWithPromoWallet(
        captain: SawariCaptain,
        plan: DutyPassPlan
    ): Result<DutyPassPurchaseResult> {
        return try {
            require(plan.isActive && plan.activePrice > 0L) {
                "Select an active paid Duty Pass plan to activate from Wallet."
            }
            // Atomically verify & deduct Bonus + Main wallet balance via RTDB transaction so double-taps
            // can NEVER overdraft or buy 2 passes with balance for 1.
            var txValidationError: String? = null
            var committedBonusDeducted = 0L
            var committedMainDeducted = 0L
            val captainRef = rtdb.getReference("captains").child(captain.userId)
            val capSnap = withTimeout(12_000L) {
                suspendCancellableCoroutine<DataSnapshot> { cont ->
                    captainRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            if (currentData.value == null) {
                                return Transaction.success(currentData)
                            }
                            val liveStatus = currentData.child("status").getValue(String::class.java).orEmpty()
                            val liveSuspended = currentData.child("isSuspended").getValue(Boolean::class.java) == true ||
                                liveStatus.equals("blocked", ignoreCase = true) ||
                                liveStatus.equals("suspended", ignoreCase = true)
                            if (liveSuspended) {
                                txValidationError = "Your account is temporarily suspended."
                                return Transaction.abort()
                            }
                            val liveKyc = currentData.child("kycStatus").getValue(String::class.java).orEmpty()
                            if (liveKyc != KycStatus.APPROVED.wireValue) {
                                txValidationError = "Approved KYC required."
                                return Transaction.abort()
                            }
                            val livePaused = currentData.child("dutyPassPaused").getValue(Boolean::class.java) == true
                            if (livePaused) {
                                txValidationError = "Your Duty Pass has been paused by Admin. Please contact Support."
                                return Transaction.abort()
                            }
                            val liveMainNum = currentData.child("promoWalletBalance").value as? Number
                            val liveMainDouble = liveMainNum?.toDouble() ?: 0.0
                            val liveMainLong = liveMainNum?.toLong() ?: 0L
                            val liveBonusLong = ((currentData.child("bonusWalletBalance").value as? Number)?.toLong() ?: 0L)
                                .coerceAtLeast(0L)
                            val split = calculateBonusAndMainWalletDeduction(
                                amountToDeductInr = plan.activePrice,
                                bonusWalletBalanceInr = liveBonusLong,
                                mainWalletBalanceInr = liveMainLong.coerceAtLeast(0L)
                            )
                            if (split.remainingShortfallInr > 0L) {
                                txValidationError =
                                    "Insufficient Balance (Bonus ₹$liveBonusLong + Main ₹${liveMainLong.coerceAtLeast(0L)}) — Please add minimum ₹$MIN_CAPTAIN_WALLET_TOPUP_INR to your Captain Wallet to buy a Duty Pass."
                                return Transaction.abort()
                            }
                            committedBonusDeducted = split.bonusDeductedInr
                            committedMainDeducted = split.mainDeductedInr
                            if (split.bonusDeductedInr > 0L) {
                                currentData.child("bonusWalletBalance").value = (liveBonusLong - split.bonusDeductedInr).coerceAtLeast(0L)
                            }
                            if (split.mainDeductedInr > 0L) {
                                val updatedMain = liveMainDouble - split.mainDeductedInr.toDouble()
                                currentData.child("promoWalletBalance").value =
                                    if (kotlin.math.abs(updatedMain - updatedMain.toLong().toDouble()) < 0.005) {
                                        updatedMain.toLong()
                                    } else {
                                        updatedMain
                                    }
                            }
                            currentData.child("updatedAt").value = ServerValue.TIMESTAMP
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
                                !committed || snapshot == null -> cont.resumeWithException(
                                    IllegalStateException(txValidationError ?: "Could not complete Duty Pass wallet payment. Please retry.")
                                )
                                else -> cont.resume(snapshot)
                            }
                        }
                    })
                }
            }

            val existingExpiry = capSnap.lng("dutyPassExpiresAt", 0L)
            val isPausedByAdmin = capSnap.bool("dutyPassPaused", false)
            val currentActive = capSnap.child("activeDutyPass").toDutyPassEntry("active")
            val existingQueue = sortQueuedDutyPassesFifo(
                capSnap.child("queuedDutyPasses").children.mapNotNull { it.toDutyPassEntry() }
            )

            val nowMillis = System.currentTimeMillis()
            val txKey = rtdb.getReference("captains/${captain.userId}/promoTransactions").push().key
                ?: "tx_$nowMillis"
            val passKey = rtdb.getReference("duty_passes").push().key ?: "pass_$nowMillis"

            val purchasePlan = planDutyPassPurchase(
                currentActive = currentActive,
                legacyExpiresAt = existingExpiry,
                queuedPasses = existingQueue,
                isPaused = isPausedByAdmin,
                newPassId = passKey,
                plan = plan,
                source = "WALLET",
                priceInr = plan.activePrice,
                nowMillis = nowMillis
            )

            val sourceLabel = when {
                committedBonusDeducted > 0L && committedMainDeducted > 0L ->
                    "Bonus Wallet ₹$committedBonusDeducted + Main Wallet ₹$committedMainDeducted"
                committedBonusDeducted > 0L ->
                    "Bonus Wallet (₹$committedBonusDeducted)"
                else ->
                    "Captain Wallet (₹$committedMainDeducted)"
            }

            val updates = mutableMapOf<String, Any?>(
                "captains/${captain.userId}/updatedAt" to ServerValue.TIMESTAMP,
                "captains/${captain.userId}/promoTransactions/$txKey" to mapOf(
                    "type" to "DUTY_PASS_REDEEM",
                    "walletType" to if (committedBonusDeducted > 0L) "BONUS_WALLET" else "MAIN_WALLET",
                    "direction" to "DEBIT",
                    "amount" to plan.activePrice,
                    "bonusAmountUsed" to committedBonusDeducted,
                    "mainAmountUsed" to committedMainDeducted,
                    "description" to if (purchasePlan.wasQueued) {
                        "Queued Standby Pass #${purchasePlan.queuePosition}: ${plan.name} (${plan.formattedDuration()}) via $sourceLabel"
                    } else {
                        "Activated ${plan.name} (${plan.formattedDuration()}) via $sourceLabel"
                    },
                    "referenceId" to passKey,
                    "status" to "completed",
                    "createdAt" to ServerValue.TIMESTAMP
                )
            )

            // If an expired pass was auto-promoted right before queueing the new pass, persist that promotion atomically.
            purchasePlan.autoActivatedBeforePurchase?.let { promoted ->
                updates["captains/${captain.userId}/activeDutyPass"] = promoted.toFirebaseMap()
                updates["captains/${captain.userId}/dutyPassExpiresAt"] = promoted.expiresAt
                updates["captains/${captain.userId}/dutyPassPaused"] = false
                updates["captains/${captain.userId}/dutyPassRemainingMs"] = 0L
                updates["captains/${captain.userId}/queuedDutyPasses/${promoted.id}"] = null
                updates["duty_passes/${promoted.id}/status"] = DutyPassEntryStatus.ACTIVE.wireValue
                updates["duty_passes/${promoted.id}/activatedAt"] = promoted.activatedAt
                updates["duty_passes/${promoted.id}/expiresAt"] = promoted.expiresAt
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
                    "amountPaid" to plan.activePrice,
                    "status" to DutyPassEntryStatus.QUEUED.wireValue,
                    "purchasedAt" to nowMillis,
                    "activatedAt" to 0L,
                    "expiresAt" to 0L,
                    "activatedBy" to "CAPTAIN_WALLET_QUEUED"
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
                    "amountPaid" to plan.activePrice,
                    "status" to DutyPassEntryStatus.ACTIVE.wireValue,
                    "purchasedAt" to nowMillis,
                    "activatedAt" to nowMillis,
                    "expiresAt" to purchasePlan.effectiveExpiresAt,
                    "activatedBy" to "CAPTAIN_WALLET_INSTANT"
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
     * Checks live Captain Duty Pass state in RTDB and automatically activates the earliest FIFO
     * standby pass from `captains/{uid}/queuedDutyPasses` if the current pass has expired.
     */
    suspend fun activateNextQueuedDutyPassIfExpired(
        captainUid: String
    ): Result<CaptainDutyPassEntry?> {
        return try {
            require(captainUid.isNotBlank()) { "Captain ID required." }
            val capSnap = fetchOnce(rtdb.getReference("captains").child(captainUid))
            if (!capSnap.exists()) return Result.success(null)

            val rawStatus = capSnap.str("status", "active")
            val isSuspended = capSnap.bool("isSuspended", false) ||
                rawStatus.equals("blocked", ignoreCase = true) ||
                rawStatus.equals("suspended", ignoreCase = true)
            val isPaused = capSnap.bool("dutyPassPaused", false)
            if (isSuspended || isPaused) return Result.success(null)

            val existingExpiry = capSnap.lng("dutyPassExpiresAt", 0L)
            val currentActive = capSnap.child("activeDutyPass").toDutyPassEntry("active")
            val existingQueue = sortQueuedDutyPassesFifo(
                capSnap.child("queuedDutyPasses").children.mapNotNull { it.toDutyPassEntry() }
            )
            if (existingQueue.isEmpty()) return Result.success(null)

            val nowMillis = System.currentTimeMillis()
            val resolution = resolveDutyPassQueueState(
                currentActive = currentActive,
                legacyExpiresAt = existingExpiry,
                queuedPasses = existingQueue,
                isPaused = false,
                nowMillis = nowMillis
            )
            val activated = resolution.newlyActivatedPass ?: return Result.success(null)

            val updates = mutableMapOf<String, Any?>(
                "captains/$captainUid/activeDutyPass" to activated.toFirebaseMap(),
                "captains/$captainUid/dutyPassExpiresAt" to activated.expiresAt,
                "captains/$captainUid/dutyPassPaused" to false,
                "captains/$captainUid/dutyPassRemainingMs" to 0L,
                "captains/$captainUid/queuedDutyPasses/${activated.id}" to null,
                "captains/$captainUid/updatedAt" to ServerValue.TIMESTAMP,
                "duty_passes/${activated.id}/status" to DutyPassEntryStatus.ACTIVE.wireValue,
                "duty_passes/${activated.id}/activatedAt" to activated.activatedAt,
                "duty_passes/${activated.id}/expiresAt" to activated.expiresAt,
                "pushNotifications/captains/$captainUid/pass_auto_${activated.id}" to mapOf(
                    "title" to "Standby Duty Pass Activated!",
                    "body" to "Your queued ${activated.planName} (${activated.formattedDuration()}) is now active automatically.",
                    "type" to "DUTY_PASS_AUTO_ACTIVATED",
                    "isRead" to false,
                    "createdAt" to ServerValue.TIMESTAMP
                )
            )
            rootRef.updateChildren(updates).await()
            Result.success(activated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- 2B. CAPTAIN WALLET TOP-UPS (walletTopUpRequests) WITH ANTI-SPAM LOCKS ----

    fun observeCaptainWalletTopUpRequests(captainUid: String): Flow<List<WalletTopUpRequest>> =
        observeNode(rtdb.getReference("walletTopUpRequests")) { snap ->
            snap.children.mapNotNull { it.toWalletTopUpRequest() }
                .filter { it.captainUid == captainUid }
                .sortedByDescending { it.createdAt }
        }

    /**
     * Submits a Captain Wallet Top-Up proof (Minimum ₹200) enforcing:
     * 1. Minimum deposit ₹200
     * 2. Both 12-digit UTR and mandatory Payment Screenshot
     * 3. 24-hour fake-proof cooldown block check
     * 4. 1 Pending Request Lock per Captain
     * 5. Global Duplicate-UTR rejection across usedUtrNumbers, walletTopUpRequests & dutyPassRequests
     */
    suspend fun submitCaptainWalletTopUpRequest(
        captain: SawariCaptain,
        amount: Long,
        utrNumber: String,
        screenshotBase64: String
    ): Result<String> {
        return try {
            val nowMillis = System.currentTimeMillis()
            val cleanUtr = utrNumber.filter { it.isDigit() }

            val capSnap = fetchOnce(rtdb.getReference("captains").child(captain.userId))
            val blockedUntil = capSnap.lng("topUpBlockedUntil", 0L).coerceAtLeast(0L)

            val allTopUpsSnap = fetchOnce(rtdb.getReference("walletTopUpRequests"))
            val existingTopUps = allTopUpsSnap.children.mapNotNull { it.toWalletTopUpRequest() }
            val hasPending = existingTopUps.any {
                it.captainUid == captain.userId && it.status.equals("pending", ignoreCase = true)
            }

            val validationError = validateCaptainTopUpSubmission(
                amount = amount,
                utrNumber = cleanUtr,
                screenshotBase64 = screenshotBase64,
                hasPendingRequest = hasPending,
                topUpBlockedUntil = blockedUntil,
                nowMillis = nowMillis
            )
            require(validationError == null) { validationError ?: "Invalid top-up request." }

            // Duplicate-UTR rejection check
            val usedUtrSnap = runCatching {
                fetchOnce(rtdb.getReference("usedUtrNumbers").child(cleanUtr))
            }.getOrNull()
            val utrAlreadyUsedInIndex = usedUtrSnap?.exists() == true
            val utrAlreadyInTopUps = existingTopUps.any { it.utrNumber == cleanUtr }
            val utrAlreadyInLegacyPassReqs = runCatching {
                fetchOnce(rtdb.getReference("dutyPassRequests")).children.any {
                    it.str("utrNumber") == cleanUtr
                }
            }.getOrDefault(false)

            require(!utrAlreadyUsedInIndex && !utrAlreadyInTopUps && !utrAlreadyInLegacyPassReqs) {
                "Duplicate UTR detected: UTR $cleanUtr has already been submitted. Please enter a unique 12-digit UTR."
            }

            val reqRef = rtdb.getReference("walletTopUpRequests").push()
            val requestId = reqRef.key ?: "topup_$nowMillis"

            // Atomically claim the 12-digit UTR first so concurrent duplicate submissions abort cleanly
            claimUniqueKeyAtomically(
                ref = rtdb.getReference("usedUtrNumbers").child(cleanUtr),
                payload = mapOf(
                    "requestId" to requestId,
                    "captainUid" to captain.userId,
                    "amount" to amount,
                    "createdAt" to ServerValue.TIMESTAMP
                ),
                alreadyExistsMessage = "Duplicate UTR detected: UTR $cleanUtr has already been submitted. Please enter a unique 12-digit UTR."
            )

            withTimeout(15_000L) {
                rootRef.updateChildren(
                    mapOf(
                        "walletTopUpRequests/$requestId" to mapOf(
                            "captainUid" to captain.userId,
                            "captainName" to captain.name.take(80),
                            "captainPhone" to captain.phone.take(20),
                            "amount" to amount,
                            "utrNumber" to cleanUtr,
                            "screenshotBase64" to screenshotBase64,
                            "status" to "pending",
                            "isFakeProof" to false,
                            "rejectionReason" to "",
                            "createdAt" to ServerValue.TIMESTAMP,
                            "updatedAt" to ServerValue.TIMESTAMP
                        ),
                        "captains/${captain.userId}/promoTransactions/$requestId" to mapOf(
                            "type" to "WALLET_TOPUP",
                            "direction" to "CREDIT",
                            "amount" to amount,
                            "description" to "Wallet Top-Up Request (UTR $cleanUtr)",
                            "referenceId" to requestId,
                            "status" to "pending",
                            "createdAt" to ServerValue.TIMESTAMP
                        )
                    )
                ).await()
            }
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- 2C. PASSENGER / USER WALLET ADD MONEY (userWalletTopUpRequests) ----

    private fun DataSnapshot.toUserWalletTopUpRequest(): UserWalletTopUpRequest? {
        if (!exists()) return null
        val id = key.orEmpty()
        if (id.isBlank()) return null
        return UserWalletTopUpRequest(
            id = id,
            userUid = str("userUid"),
            userName = str("userName"),
            userPhone = str("userPhone"),
            amount = lng("amount", 0L).coerceAtLeast(0L),
            utrNumber = str("utrNumber"),
            screenshotBase64 = str("screenshotBase64"),
            paymentGateway = str("paymentGateway", "UPI"),
            gatewayPaymentId = str("gatewayPaymentId"),
            status = str("status", "pending").lowercase(),
            rejectionReason = str("rejectionReason"),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )
    }

    fun observeUserWalletTopUpRequests(userUid: String): Flow<List<UserWalletTopUpRequest>> =
        observeNode(rtdb.getReference("userWalletTopUpRequests")) { snap ->
            snap.children.mapNotNull { it.toUserWalletTopUpRequest() }
                .filter { it.userUid == userUid }
                .sortedByDescending { it.createdAt }
        }

    suspend fun submitUserWalletTopUpRequest(
        user: SawariUser,
        amount: Long,
        utrNumber: String,
        screenshotBase64: String
    ): Result<String> {
        return try {
            val nowMillis = System.currentTimeMillis()
            val cleanUtr = utrNumber.filter { it.isDigit() }

            val allUserTopUpsSnap = fetchOnce(rtdb.getReference("userWalletTopUpRequests"))
            val existingUserTopUps = allUserTopUpsSnap.children.mapNotNull { it.toUserWalletTopUpRequest() }
            val hasPending = existingUserTopUps.any {
                it.userUid == user.userId && it.status.equals("pending", ignoreCase = true)
            }

            val validationError = validateUserWalletTopUpSubmission(
                amount = amount,
                utrNumber = cleanUtr,
                screenshotBase64 = screenshotBase64,
                hasPendingRequest = hasPending
            )
            require(validationError == null) { validationError ?: "Invalid Add Money request." }

            // Global duplicate-UTR protection across user & captain top-ups
            val usedUtrSnap = runCatching {
                fetchOnce(rtdb.getReference("usedUtrNumbers").child(cleanUtr))
            }.getOrNull()
            val utrAlreadyUsed = usedUtrSnap?.exists() == true ||
                existingUserTopUps.any { it.utrNumber == cleanUtr } ||
                runCatching {
                    fetchOnce(rtdb.getReference("walletTopUpRequests")).children.any { it.str("utrNumber") == cleanUtr }
                }.getOrDefault(false)

            require(!utrAlreadyUsed) {
                "Duplicate UTR detected: UTR $cleanUtr has already been submitted. Please enter a unique 12-digit UTR."
            }

            val reqRef = rtdb.getReference("userWalletTopUpRequests").push()
            val requestId = reqRef.key ?: "utopup_$nowMillis"

            // Atomically claim the 12-digit UTR first so concurrent duplicate submissions abort cleanly
            claimUniqueKeyAtomically(
                ref = rtdb.getReference("usedUtrNumbers").child(cleanUtr),
                payload = mapOf(
                    "requestId" to requestId,
                    "userUid" to user.userId,
                    "role" to "USER",
                    "amount" to amount,
                    "createdAt" to ServerValue.TIMESTAMP
                ),
                alreadyExistsMessage = "Duplicate UTR detected: UTR $cleanUtr has already been submitted. Please enter a unique 12-digit UTR."
            )

            withTimeout(15_000L) {
                rootRef.updateChildren(
                    mapOf(
                        "userWalletTopUpRequests/$requestId" to mapOf(
                            "userUid" to user.userId,
                            "userName" to user.name.take(80),
                            "userPhone" to user.phone.take(20),
                            "amount" to amount,
                            "utrNumber" to cleanUtr,
                            "screenshotBase64" to screenshotBase64,
                            "paymentGateway" to "UPI",
                            "gatewayPaymentId" to "",
                            "status" to "pending",
                            "rejectionReason" to "",
                            "createdAt" to ServerValue.TIMESTAMP,
                            "updatedAt" to ServerValue.TIMESTAMP
                        )
                    )
                ).await()
            }
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Automated Razorpay Captain Wallet Top-Up Credit (zero manual Admin approval).
     * Includes global replay-attack guard on `razorpayPayments/{paymentKey}` so the same
     * Razorpay Payment ID can never credit a wallet twice.
     */
    suspend fun creditCaptainWalletFromRazorpay(
        captain: SawariCaptain,
        amountInr: Long,
        razorpayPaymentId: String,
        razorpayOrderId: String = "",
        verificationMode: String = "CLIENT_CHECKOUT"
    ): Result<String> {
        return try {
            require(captain.userId.isNotBlank()) { "Captain session missing." }
            SawariAntiFraudGuard.validateCaptainTopUpAmount(amountInr)?.let { err ->
                throw IllegalArgumentException(err)
            }
            val cleanPaymentId = razorpayPaymentId.trim()
            require(cleanPaymentId.isNotBlank()) { "Missing Razorpay Payment ID." }
            val paymentKey = Sawari.com.payment.SawariRazorpayHelper.sanitizePaymentKey(cleanPaymentId)
            require(paymentKey.isNotBlank()) { "Invalid Razorpay Payment ID." }

            // Atomic replay-protection lock via RTDB transaction: guarantees same payment ID can NEVER credit twice
            claimUniqueKeyAtomically(
                ref = rtdb.getReference("razorpayPayments").child(paymentKey),
                payload = mapOf(
                    "paymentId" to cleanPaymentId,
                    "orderId" to razorpayOrderId.trim(),
                    "role" to "CAPTAIN",
                    "uid" to captain.userId,
                    "name" to captain.name.take(80),
                    "phone" to captain.phone.take(20),
                    "purpose" to "CAPTAIN_WALLET_TOPUP",
                    "amountInr" to amountInr,
                    "gateway" to "RAZORPAY",
                    "verificationMode" to verificationMode,
                    "status" to "captured",
                    "createdAt" to ServerValue.TIMESTAMP
                ),
                alreadyExistsMessage = "Payment $cleanPaymentId has already been processed."
            )

            withTimeout(15_000L) {
                rootRef.updateChildren(
                    mapOf(
                        "captains/${captain.userId}/promoWalletBalance" to ServerValue.increment(amountInr),
                        "captains/${captain.userId}/updatedAt" to ServerValue.TIMESTAMP,
                        "captains/${captain.userId}/promoTransactions/$paymentKey" to mapOf(
                            "type" to "WALLET_TOPUP",
                            "direction" to "CREDIT",
                            "amount" to amountInr,
                            "description" to "Wallet Add Money via Razorpay ($cleanPaymentId)",
                            "referenceId" to cleanPaymentId,
                            "status" to "completed",
                            "createdAt" to ServerValue.TIMESTAMP
                        ),
                        "walletTopUpRequests/$paymentKey" to mapOf(
                            "captainUid" to captain.userId,
                            "captainName" to captain.name.take(80),
                            "captainPhone" to captain.phone.take(20),
                            "amount" to amountInr,
                            "utrNumber" to cleanPaymentId,
                            "screenshotBase64" to "",
                            "paymentGateway" to "RAZORPAY",
                            "gatewayPaymentId" to cleanPaymentId,
                            "gatewayOrderId" to razorpayOrderId.trim(),
                            "verificationMode" to verificationMode,
                            "status" to "approved",
                            "isFakeProof" to false,
                            "rejectionReason" to "",
                            "createdAt" to ServerValue.TIMESTAMP,
                            "updatedAt" to ServerValue.TIMESTAMP
                        )
                    )
                ).await()
            }
            Result.success(cleanPaymentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Automated Razorpay Passenger / User Wallet Top-Up Credit (zero manual Admin approval).
     * Uses atomic RTDB transaction replay-attack lock on `razorpayPayments/{paymentKey}`.
     */
    suspend fun creditUserWalletFromRazorpay(
        user: SawariUser,
        amountInr: Long,
        razorpayPaymentId: String,
        razorpayOrderId: String = "",
        verificationMode: String = "CLIENT_CHECKOUT"
    ): Result<String> {
        return try {
            require(user.userId.isNotBlank()) { "User session missing." }
            require(amountInr in MIN_USER_WALLET_TOPUP_INR..MAX_USER_WALLET_TOPUP_INR) {
                "Add Money amount must be between ₹$MIN_USER_WALLET_TOPUP_INR and ₹$MAX_USER_WALLET_TOPUP_INR."
            }
            val cleanPaymentId = razorpayPaymentId.trim()
            require(cleanPaymentId.isNotBlank()) { "Missing Razorpay Payment ID." }
            val paymentKey = Sawari.com.payment.SawariRazorpayHelper.sanitizePaymentKey(cleanPaymentId)
            require(paymentKey.isNotBlank()) { "Invalid Razorpay Payment ID." }

            // Atomic replay-protection lock via RTDB transaction: guarantees same payment ID can NEVER credit twice
            claimUniqueKeyAtomically(
                ref = rtdb.getReference("razorpayPayments").child(paymentKey),
                payload = mapOf(
                    "paymentId" to cleanPaymentId,
                    "orderId" to razorpayOrderId.trim(),
                    "role" to "USER",
                    "uid" to user.userId,
                    "name" to user.name.take(80),
                    "phone" to user.phone.take(20),
                    "purpose" to "USER_WALLET_TOPUP",
                    "amountInr" to amountInr,
                    "gateway" to "RAZORPAY",
                    "verificationMode" to verificationMode,
                    "status" to "captured",
                    "createdAt" to ServerValue.TIMESTAMP
                ),
                alreadyExistsMessage = "Payment $cleanPaymentId has already been processed."
            )

            withTimeout(15_000L) {
                rootRef.updateChildren(
                    mapOf(
                        "users/${user.userId}/walletBalance" to ServerValue.increment(amountInr),
                        "users/${user.userId}/updatedAt" to ServerValue.TIMESTAMP,
                        "users/${user.userId}/walletTransactions/$paymentKey" to mapOf(
                            "type" to "WALLET_TOPUP",
                            "direction" to "CREDIT",
                            "amount" to amountInr,
                            "title" to "Wallet Add Money (Razorpay)",
                            "description" to "Instant Razorpay deposit • ID: $cleanPaymentId",
                            "referenceId" to cleanPaymentId,
                            "createdAt" to ServerValue.TIMESTAMP
                        ),
                        "userWalletTopUpRequests/$paymentKey" to mapOf(
                            "userUid" to user.userId,
                            "userName" to user.name.take(80),
                            "userPhone" to user.phone.take(20),
                            "amount" to amountInr,
                            "utrNumber" to cleanPaymentId,
                            "screenshotBase64" to "",
                            "paymentGateway" to "RAZORPAY",
                            "gatewayPaymentId" to cleanPaymentId,
                            "gatewayOrderId" to razorpayOrderId.trim(),
                            "verificationMode" to verificationMode,
                            "status" to "approved",
                            "rejectionReason" to "",
                            "createdAt" to ServerValue.TIMESTAMP,
                            "updatedAt" to ServerValue.TIMESTAMP
                        )
                    )
                ).await()
            }
            Result.success(cleanPaymentId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Option B: Captain requests Weekly Payout / Withdrawal to their UPI ID.
     * Enforces single-pending withdrawal lock, strict UPI syntax, suspension block,
     * and Main Wallet available-balance guard (Bonus Wallet is strictly non-withdrawable).
     */
    suspend fun submitPromoPayoutRequest(
        captain: SawariCaptain,
        captainUpiId: String,
        amount: Long
    ): Result<String> {
        val uid = captain.userId.trim()
        if (uid.isBlank()) return Result.failure(IllegalArgumentException("Captain session missing."))
        if (!inFlightPayoutCaptains.add(uid)) {
            return Result.failure(IllegalStateException("A withdrawal request is already being submitted. Please wait."))
        }
        return try {
            val cleanUpi = captainUpiId.trim()
            val opsSnap = runCatching {
                fetchOnce(rtdb.getReference("appConfig").child("operationsSettings"))
            }.getOrNull()
            val minWithdrawal = opsSnap?.lng("minCaptainWithdrawalInr", 100L)?.coerceAtLeast(1L) ?: 100L

            val capSnap = fetchOnce(rtdb.getReference("captains").child(uid))
            val currentBalance = capSnap.lng("promoWalletBalance", 0L)
            val liveStatus = capSnap.str("status", "active")
            val isSuspended = capSnap.bool("isSuspended", false) ||
                liveStatus.equals("blocked", ignoreCase = true) ||
                liveStatus.equals("suspended", ignoreCase = true)

            // Check existing pending payout requests for this Captain so multiple requests cannot overdraft balance
            val payoutsSnap = runCatching {
                fetchOnce(rtdb.getReference("promoPayoutRequests"))
            }.getOrNull()
            var existingPendingCount = 0
            var existingPendingTotal = 0L
            payoutsSnap?.children?.forEach { node ->
                if (node.str("captainUid") == uid && node.str("status").equals("pending", ignoreCase = true)) {
                    existingPendingCount++
                    existingPendingTotal += node.lng("amount", 0L).coerceAtLeast(0L)
                }
            }

            SawariAntiFraudGuard.validateWithdrawalRequest(
                amountInr = amount,
                minWithdrawalInr = minWithdrawal,
                currentMainBalanceInr = currentBalance,
                existingPendingCount = existingPendingCount,
                existingPendingTotalInr = existingPendingTotal,
                upiId = cleanUpi,
                isSuspended = isSuspended
            )?.let { err ->
                throw IllegalArgumentException(err)
            }

            val reqRef = rtdb.getReference("promoPayoutRequests").push()
            val requestId = reqRef.key ?: "payout_${System.currentTimeMillis()}"

            rootRef.updateChildren(
                mapOf(
                    "promoPayoutRequests/$requestId" to mapOf(
                        "captainUid" to uid,
                        "captainName" to captain.name.take(80),
                        "captainPhone" to captain.phone.take(20),
                        "captainUpiId" to cleanUpi.take(80),
                        "amount" to amount,
                        "status" to "pending",
                        "rejectionReason" to "",
                        "createdAt" to ServerValue.TIMESTAMP,
                        "updatedAt" to ServerValue.TIMESTAMP
                    ),
                    "captains/$uid/promoTransactions/$requestId" to mapOf(
                        "type" to "PAYOUT_WITHDRAWAL",
                        "direction" to "DEBIT",
                        "amount" to amount,
                        "description" to "Wallet Withdrawal to $cleanUpi",
                        "referenceId" to requestId,
                        "status" to "pending",
                        "createdAt" to ServerValue.TIMESTAMP
                    )
                )
            ).await()
            Result.success(requestId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        } finally {
            inFlightPayoutCaptains.remove(uid)
        }
    }

    // ---- 3. GLOBAL FREE PASS CAMPAIGN (appConfig/globalFreePassCampaign) ----

    fun observeGlobalFreePassCampaign(): Flow<GlobalFreePassCampaign> =
        observeNode(rtdb.getReference("appConfig").child("globalFreePassCampaign")) { snap ->
            if (!snap.exists()) GlobalFreePassCampaign()
            else GlobalFreePassCampaign(
                enabled = snap.bool("enabled", false),
                title = snap.str("title", "Global Free Pass Campaign").ifBlank { "Global Free Pass Campaign" },
                startTimeMillis = snap.lng("startTimeMillis", 0L),
                endTimeMillis = snap.lng("endTimeMillis", 0L),
                updatedAt = snap.lng("updatedAt", 0L)
            )
        }

    // ---- 4. AUTOMATED RIDE TARGET REWARDS (appConfig/rideChallenges + appConfig/rideChallengesList) ----

    private fun DataSnapshot.toRideChallenge(defaultId: String = "default_challenge"): RideChallenge =
        RideChallenge(
            id = str("id", key ?: defaultId).ifBlank { key ?: defaultId },
            title = str("title", "Captain Ride Challenge").ifBlank { "Captain Ride Challenge" },
            description = str("description"),
            targetRides = lng("targetRides", 15L).coerceAtLeast(1L),
            durationHours = lng("durationHours", 72L).coerceAtLeast(1L),
            rewardHours = lng("rewardHours", 24L).coerceAtLeast(1L),
            rewardCashInr = listOf("rewardCashInr", "rewardCash", "cashReward", "rewardAmount", "bonusCash", "rewardInr")
                .firstNotNullOfOrNull { key -> lng(key, 0L).takeIf { it > 0L } } ?: 0L,
            isActive = bool("isActive", false),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L)
        )

    fun observeRideChallenge(): Flow<RideChallenge> =
        observeNode(rtdb.getReference("appConfig").child("rideChallenges")) { snap ->
            if (!snap.exists()) RideChallenge() else snap.toRideChallenge()
        }

    fun observeAllRideChallenges(): Flow<List<RideChallenge>> =
        observeNode(rtdb.getReference("appConfig")) { rootSnap ->
            val listSnap = rootSnap.child("rideChallengesList")
            val byId = linkedMapOf<String, RideChallenge>()
            if (listSnap.exists()) {
                listSnap.children.forEach { child ->
                    val parsed = child.toRideChallenge(child.key ?: return@forEach)
                    if (parsed.id.isNotBlank()) {
                        byId[parsed.id] = parsed
                    }
                }
            }
            val legacySnap = rootSnap.child("rideChallenges")
            if (legacySnap.exists()) {
                val legacy = legacySnap.toRideChallenge()
                if (legacy.id.isNotBlank() && legacy.id !in byId && (legacy.isActive || byId.isEmpty())) {
                    byId[legacy.id] = legacy
                }
            }
            byId.values.sortedByDescending { it.effectivePublishedAt }
        }

    fun observeCaptainJoinedChallenges(captainUid: String): Flow<List<CaptainChallengeProgress>> =
        observeNode(rtdb.getReference("captains").child(captainUid).child("joinedChallenges")) { snap ->
            if (!snap.exists()) emptyList()
            else snap.children.mapNotNull { child ->
                val cid = child.str("challengeId", child.key.orEmpty()).ifBlank { child.key.orEmpty() }
                if (cid.isBlank()) return@mapNotNull null
                CaptainChallengeProgress(
                    challengeId = cid,
                    title = child.str("title", "Captain Ride Challenge"),
                    description = child.str("description"),
                    targetRides = child.lng("targetRides", 15L).coerceAtLeast(1L),
                    durationHours = child.lng("durationHours", 72L).coerceAtLeast(1L),
                    rewardHours = child.lng("rewardHours", 24L).coerceAtLeast(1L),
                    rewardCashInr = listOf("rewardCashInr", "rewardCash", "cashReward", "rewardAmount", "bonusCash", "rewardInr")
                        .firstNotNullOfOrNull { key -> child.lng(key, 0L).takeIf { it > 0L } } ?: 0L,
                    joinedAt = child.lng("joinedAt", 0L),
                    expiresAt = child.lng("expiresAt", 0L),
                    completedRides = child.lng("completedRides", 0L).coerceAtLeast(0L),
                    rewardedAt = child.lng("rewardedAt", 0L),
                    status = child.str("status", "active").ifBlank { "active" }
                )
            }.sortedByDescending { it.joinedAt }
        }

    suspend fun captainAcceptChallenge(
        captainUid: String,
        challenge: RideChallenge
    ): Result<CaptainChallengeProgress> {
        return try {
            require(captainUid.isNotBlank()) { "Captain account required." }
            require(challenge.id.isNotBlank()) { "Invalid challenge." }
            require(challenge.isActive) { "This challenge is no longer active." }

            // Strict On-Duty enforcement: verify live onlineActive flag in Firebase
            val captainSnap = fetchOnce(rtdb.getReference("captains").child(captainUid))
            val isCaptainOnline = captainSnap.bool("onlineActive", false)
            require(canCaptainAcceptChallenge(isCaptainOnline)) {
                "You must be actively On-Duty to accept challenges. Switch On-Duty from your dashboard first."
            }

            val existingSnap = fetchOnce(
                rtdb.getReference("captains")
                    .child(captainUid)
                    .child("joinedChallenges")
                    .child(challenge.id)
            )
            if (existingSnap.exists()) {
                val existing = CaptainChallengeProgress(
                    challengeId = challenge.id,
                    title = existingSnap.str("title", challenge.title),
                    description = existingSnap.str("description", challenge.description),
                    targetRides = existingSnap.lng("targetRides", challenge.targetRides).coerceAtLeast(1L),
                    durationHours = existingSnap.lng("durationHours", challenge.durationHours).coerceAtLeast(1L),
                    rewardHours = existingSnap.lng("rewardHours", challenge.rewardHours).coerceAtLeast(1L),
                    rewardCashInr = listOf("rewardCashInr", "rewardCash", "cashReward", "rewardAmount", "bonusCash", "rewardInr")
                        .firstNotNullOfOrNull { key -> existingSnap.lng(key, 0L).takeIf { it > 0L } }
                        ?: challenge.rewardCashInr.coerceAtLeast(0L),
                    joinedAt = existingSnap.lng("joinedAt", 0L),
                    expiresAt = existingSnap.lng("expiresAt", 0L),
                    completedRides = existingSnap.lng("completedRides", 0L),
                    rewardedAt = existingSnap.lng("rewardedAt", 0L),
                    status = existingSnap.str("status", "active")
                )
                return Result.success(existing)
            }

            val now = System.currentTimeMillis()
            val expiresAt = now + (challenge.durationHours.coerceAtLeast(1L) * 3_600_000L)
            val progress = CaptainChallengeProgress(
                challengeId = challenge.id,
                title = challenge.title.ifBlank { "Captain Ride Challenge" },
                description = challenge.description,
                targetRides = challenge.targetRides.coerceAtLeast(1L),
                durationHours = challenge.durationHours.coerceAtLeast(1L),
                rewardHours = challenge.rewardHours.coerceAtLeast(1L),
                rewardCashInr = challenge.rewardCashInr.coerceAtLeast(0L),
                joinedAt = now,
                expiresAt = expiresAt,
                completedRides = 0L,
                rewardedAt = 0L,
                status = "active"
            )
            val updates = mapOf<String, Any?>(
                "captains/$captainUid/joinedChallenges/${challenge.id}" to mapOf(
                    "challengeId" to progress.challengeId,
                    "title" to progress.title,
                    "description" to progress.description,
                    "targetRides" to progress.targetRides,
                    "durationHours" to progress.durationHours,
                    "rewardHours" to progress.rewardHours,
                    "rewardCashInr" to progress.rewardCashInr,
                    "joinedAt" to progress.joinedAt,
                    "expiresAt" to progress.expiresAt,
                    "completedRides" to 0L,
                    "rewardedAt" to 0L,
                    "status" to "active"
                ),
                "captains/$captainUid/challengeId" to progress.challengeId,
                "captains/$captainUid/challengeStartedAt" to progress.joinedAt,
                "captains/$captainUid/challengeCompletedRides" to 0L,
                "captains/$captainUid/challengeRewardedAt" to 0L,
                "captains/$captainUid/updatedAt" to ServerValue.TIMESTAMP
            )
            rootRef.updateChildren(updates).await()
            Result.success(progress)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- 5. MAINTENANCE MODE & FORCE UPDATE (appConfig/appSettings) ----

    fun observeAppSettings(): Flow<AppSettings> =
        observeNode(rtdb.getReference("appConfig").child("appSettings")) { snap ->
            if (!snap.exists()) AppSettings()
            else AppSettings(
                maintenanceMode = snap.bool("maintenanceMode", false),
                maintenanceMessage = snap.str(
                    "maintenanceMessage",
                    "Sawari is currently undergoing scheduled maintenance. Please check back shortly."
                ),
                requiredVersionCode = snap.lng("requiredVersionCode", 1L).coerceAtLeast(1L),
                requiredVersionName = snap.str("requiredVersionName", "1.0").ifBlank { "1.0" },
                latestVersionCode = snap.lng("latestVersionCode", snap.lng("latest_version_code", 0L)).coerceAtLeast(0L),
                latestVersionName = snap.str("latestVersionName").ifBlank { snap.str("latest_version_name") },
                updateUrl = snap.str("updateUrl"),
                appTheme = Sawari.com.model.SawariAppTheme.fromWireValue(snap.str("appTheme")).wireValue,
                spinAndWinEnabled = snap.bool("spin_and_win_enabled", snap.bool("spinAndWinEnabled", false)),
                captainSpinAndWinEnabled = snap.bool(
                    "captain_spin_and_win_enabled",
                    snap.bool("captainSpinAndWinEnabled", false)
                ),
                updatedAt = snap.lng("updatedAt", 0L)
            )
        }

    private fun DataSnapshot.parseOptionalBooleanFlag(): Boolean? {
        if (!exists()) return null
        return when (val v = value) {
            is Boolean -> v
            is Number -> v.toLong() != 0L
            is String -> when (v.trim().lowercase()) {
                "true", "1", "yes", "on", "enabled" -> true
                "false", "0", "no", "off", "disabled" -> false
                else -> null
            }
            else -> null
        }
    }

    /**
     * Observes the backend-controlled `spin_and_win_enabled` boolean flag from Firebase RTDB.
     * Supports `/spin_and_win_enabled`, `/appConfig/spin_and_win_enabled`,
     * `/appConfig/spinAndWin/spin_and_win_enabled`, and `/appConfig/appSettings/spin_and_win_enabled`.
     * Defaults strictly to `false` when unset or disabled so banners stay hidden and zero ads load.
     */
    fun observeSpinAndWinEnabled(): Flow<Boolean> {
        val rootFlagFlow = observeNode(rootRef.child("spin_and_win_enabled")) { it.parseOptionalBooleanFlag() }
        val appConfigDirectFlow = observeNode(rtdb.getReference("appConfig").child("spin_and_win_enabled")) {
            it.parseOptionalBooleanFlag()
        }
        val spinNodeFlow = observeNode(rtdb.getReference("appConfig").child("spinAndWin")) { snap ->
            if (!snap.exists()) null
            else snap.child("spin_and_win_enabled").parseOptionalBooleanFlag()
                ?: snap.child("enabled").parseOptionalBooleanFlag()
                ?: snap.child("spinAndWinEnabled").parseOptionalBooleanFlag()
        }
        val appSettingsFlagFlow = observeNode(rtdb.getReference("appConfig").child("appSettings")) { snap ->
            if (!snap.exists()) null
            else snap.child("spin_and_win_enabled").parseOptionalBooleanFlag()
                ?: snap.child("spinAndWinEnabled").parseOptionalBooleanFlag()
        }

        return combine(
            rootFlagFlow,
            appConfigDirectFlow,
            spinNodeFlow,
            appSettingsFlagFlow
        ) { rootFlag, configDirect, spinNode, settingsFlag ->
            configDirect ?: spinNode ?: settingsFlag ?: rootFlag ?: false
        }
    }

    /**
     * Observes the backend-controlled Captain Spin & Win enable/disable flag from Firebase RTDB.
     * Supports dedicated Captain overrides:
     * - `/appConfig/captain_spin_and_win_enabled` (or `/appConfig/captainSpinAndWinEnabled`)
     * - `/appConfig/spinAndWin/captain_spin_and_win_enabled` (or `captainEnabled` / `captainSpinAndWinEnabled`)
     * - `/appConfig/appSettings/captain_spin_and_win_enabled` (or `captainSpinAndWinEnabled`)
     * - `/captain_spin_and_win_enabled`
     * Falls back to the shared `spin_and_win_enabled` flag when no dedicated Captain flag is set.
     * Strictly defaults to `false` so Captain Spin & Win banner stays hidden and zero ads load when disabled.
     */
    fun observeCaptainSpinAndWinEnabled(): Flow<Boolean> {
        val captainRootFlow = observeNode(rootRef.child("captain_spin_and_win_enabled")) {
            it.parseOptionalBooleanFlag()
        }
        val captainConfigDirectFlow = observeNode(rtdb.getReference("appConfig")) { snap ->
            if (!snap.exists()) null
            else snap.child("captain_spin_and_win_enabled").parseOptionalBooleanFlag()
                ?: snap.child("captainSpinAndWinEnabled").parseOptionalBooleanFlag()
        }
        val captainSpinNodeFlow = observeNode(rtdb.getReference("appConfig").child("spinAndWin")) { snap ->
            if (!snap.exists()) null
            else snap.child("captain_spin_and_win_enabled").parseOptionalBooleanFlag()
                ?: snap.child("captainEnabled").parseOptionalBooleanFlag()
                ?: snap.child("captainSpinAndWinEnabled").parseOptionalBooleanFlag()
        }
        val captainSettingsFlow = observeNode(rtdb.getReference("appConfig").child("appSettings")) { snap ->
            if (!snap.exists()) null
            else snap.child("captain_spin_and_win_enabled").parseOptionalBooleanFlag()
                ?: snap.child("captainSpinAndWinEnabled").parseOptionalBooleanFlag()
        }

        return combine(
            captainConfigDirectFlow,
            captainSpinNodeFlow,
            captainSettingsFlow,
            captainRootFlow,
            observeSpinAndWinEnabled()
        ) { configDirect, spinNode, settingsFlag, rootFlag, sharedEnabled ->
            Sawari.com.model.resolveCaptainSpinAndWinEnabled(
                captainConfigDirect = configDirect,
                captainSpinNode = spinNode,
                captainSettingsFlag = settingsFlag,
                captainRootFlag = rootFlag,
                sharedSpinAndWinEnabled = sharedEnabled
            )
        }
    }

    /**
     * Observes central Google AdMob App ID and Ad Unit IDs from Firebase RTDB so Admin Panel
     * updates take effect remotely without an app release.
     *
     * Priority lookup across central config locations:
     * 1. `/appConfig/admobConfig` (and aliases `adMobConfig`, `admob_config`, `admob`, `adMob`)
     * 2. `/appConfig/spinAndWin` (and `spin_and_win`)
     * 3. `/appConfig/appSettings`
     * 4. Direct fields on `/appConfig`
     * 5. Root `/admobConfig` fallback
     */
    fun observeAdMobConfig(): Flow<AdMobConfig> {
        val appConfigFlow = observeNode(rtdb.getReference("appConfig")) { it }
        val rootAdMobFlow = observeNode(rootRef.child("admobConfig")) { it }

        val appIdKeys = listOf(
            "appId", "app_id", "admobAppId", "adMobAppId", "admob_app_id",
            "androidAppId", "android_app_id"
        )
        val rewardedKeys = listOf(
            "rewardedAdUnitId", "rewarded_ad_unit_id",
            "spinRewardedAdUnitId", "spin_rewarded_ad_unit_id",
            "rewardedUnitId", "rewarded_unit_id",
            "rewardedId", "rewarded_id",
            "adUnitId", "ad_unit_id"
        )
        val bannerKeys = listOf(
            "bannerAdUnitId", "banner_ad_unit_id", "bannerUnitId", "banner_unit_id",
            "bannerId", "banner_id"
        )
        val interstitialKeys = listOf(
            "interstitialAdUnitId", "interstitial_ad_unit_id",
            "interstitialUnitId", "interstitial_unit_id",
            "interstitialId", "interstitial_id"
        )
        val appOpenKeys = listOf(
            "appOpenAdUnitId", "app_open_ad_unit_id",
            "appOpenUnitId", "app_open_unit_id",
            "appOpenId", "app_open_id"
        )
        val nativeKeys = listOf(
            "nativeAdUnitId", "native_ad_unit_id",
            "nativeUnitId", "native_unit_id",
            "nativeId", "native_id"
        )

        fun firstNonBlankAcross(sources: List<DataSnapshot>, keys: List<String>): String? {
            for (snap in sources) {
                if (!snap.exists()) continue
                for (key in keys) {
                    val v = snap.child(key).value?.toString()?.trim().orEmpty()
                    if (v.isNotBlank()) return v
                }
            }
            return null
        }

        fun firstUpdatedAt(sources: List<DataSnapshot>): Long {
            for (snap in sources) {
                if (!snap.exists()) continue
                val ts = snap.lng("updatedAt", snap.lng("updated_at", 0L))
                if (ts > 0L) return ts
            }
            return 0L
        }

        return combine(appConfigFlow, rootAdMobFlow) { appConfigSnap, rootAdMobSnap ->
            val sources = listOf(
                appConfigSnap.child("admobSettings"),
                appConfigSnap.child("adMobSettings"),
                appConfigSnap.child("admob_settings"),
                appConfigSnap.child("admobConfig"),
                appConfigSnap.child("adMobConfig"),
                appConfigSnap.child("admob_config"),
                appConfigSnap.child("admob"),
                appConfigSnap.child("adMob"),
                appConfigSnap.child("spinAndWin"),
                appConfigSnap.child("spin_and_win"),
                appConfigSnap.child("appSettings"),
                appConfigSnap,
                rootAdMobSnap
            )
            resolveAdMobConfig(
                remoteAppId = firstNonBlankAcross(sources, appIdKeys),
                remoteRewardedAdUnitId = firstNonBlankAcross(sources, rewardedKeys),
                remoteBannerAdUnitId = firstNonBlankAcross(sources, bannerKeys),
                remoteInterstitialAdUnitId = firstNonBlankAcross(sources, interstitialKeys),
                remoteAppOpenAdUnitId = firstNonBlankAcross(sources, appOpenKeys),
                remoteNativeAdUnitId = firstNonBlankAcross(sources, nativeKeys),
                updatedAt = firstUpdatedAt(sources)
            )
        }
    }

    /**
     * Observes independent per-interface, per-placement AdMob control flags and Ad Unit IDs
     * from Firebase RTDB under `/appConfig/admobSettings` (combined with fallback unit IDs
     * from `/appConfig/admobConfig` when role-specific unit IDs are omitted).
     *
     * Supports BOTH flat keys under `/appConfig/admobSettings` (e.g. `userBannerEnabled`,
     * `user_banner_enabled`, `captainInterstitialEnabled`, `captain_interstitial_enabled`, etc.)
     * AND nested `/appConfig/admobSettings/user/...` & `/appConfig/admobSettings/captain/...` nodes.
     *
     * Every boolean placement flag strictly defaults to `false` and User & Captain flags are
     * completely isolated so Admin can enable/disable each placement independently per screen.
     */
    fun observeAdMobSettings(): Flow<AdMobSettings> {
        val admobSettingsFlow = observeNode(rtdb.getReference("appConfig").child("admobSettings")) { it }
        val adMobConfigFlow = observeAdMobConfig()

        fun firstBoolAcross(sources: List<DataSnapshot>, keys: List<String>): Boolean? {
            for (snap in sources) {
                if (!snap.exists()) continue
                for (key in keys) {
                    val parsed = snap.child(key).parseOptionalBooleanFlag()
                    if (parsed != null) return parsed
                }
            }
            return null
        }

        fun firstStrAcross(sources: List<DataSnapshot>, keys: List<String>): String? {
            for (snap in sources) {
                if (!snap.exists()) continue
                for (key in keys) {
                    val v = snap.child(key).value?.toString()?.trim().orEmpty()
                    if (v.isNotBlank()) return v
                }
            }
            return null
        }

        return combine(admobSettingsFlow, adMobConfigFlow) { settingsSnap, centralConfig ->
            val userNode = settingsSnap.child("user")
            val passengerNode = settingsSnap.child("passenger")
            val captainNode = settingsSnap.child("captain")

            val userNestedSources = listOf(userNode, passengerNode)
            val captainNestedSources = listOf(captainNode)
            val rootSettingsSources = listOf(settingsSnap)

            val updatedAt = maxOf(
                settingsSnap.lng("updatedAt", settingsSnap.lng("updated_at", 0L)),
                userNode.lng("updatedAt", userNode.lng("updated_at", 0L)),
                captainNode.lng("updatedAt", captainNode.lng("updated_at", 0L)),
                centralConfig.updatedAt
            )

            val userBannerEnabled = firstBoolAcross(
                userNestedSources,
                listOf("bannerEnabled", "banner_enabled", "homeBannerEnabled", "home_banner_enabled", "banner")
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "userBannerEnabled", "user_banner_enabled",
                    "userHomeBannerEnabled", "user_home_banner_enabled",
                    "passengerBannerEnabled", "passenger_banner_enabled"
                )
            )

            val userWalletBannerEnabled = firstBoolAcross(
                userNestedSources,
                listOf("walletBannerEnabled", "wallet_banner_enabled", "walletBanner")
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "userWalletBannerEnabled", "user_wallet_banner_enabled",
                    "walletBannerEnabled", "wallet_banner_enabled",
                    "passengerWalletBannerEnabled", "passenger_wallet_banner_enabled"
                )
            )

            val userHistoryBannerEnabled = firstBoolAcross(
                userNestedSources,
                listOf(
                    "historyBannerEnabled", "history_banner_enabled",
                    "rideHistoryBannerEnabled", "ride_history_banner_enabled",
                    "historyBanner"
                )
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "userHistoryBannerEnabled", "user_history_banner_enabled",
                    "userRideHistoryBannerEnabled", "user_ride_history_banner_enabled",
                    "historyBannerEnabled", "history_banner_enabled",
                    "passengerHistoryBannerEnabled", "passenger_history_banner_enabled"
                )
            )

            val userInterstitialEnabled = firstBoolAcross(
                userNestedSources,
                listOf(
                    "interstitialEnabled", "interstitial_enabled",
                    "rideCompleteInterstitialEnabled", "ride_complete_interstitial_enabled",
                    "interstitial"
                )
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "userInterstitialEnabled", "user_interstitial_enabled",
                    "userRideCompleteInterstitialEnabled", "user_ride_complete_interstitial_enabled",
                    "passengerInterstitialEnabled", "passenger_interstitial_enabled"
                )
            )

            val userNativeEnabled = firstBoolAcross(
                userNestedSources,
                listOf(
                    "nativeEnabled", "native_enabled",
                    "historyNativeEnabled", "history_native_enabled",
                    "native"
                )
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "userNativeEnabled", "user_native_enabled",
                    "userHistoryNativeEnabled", "user_history_native_enabled",
                    "passengerNativeEnabled", "passenger_native_enabled"
                )
            )

            val userAppOpenEnabled = firstBoolAcross(
                userNestedSources,
                listOf(
                    "appOpenEnabled", "app_open_enabled",
                    "startupAppOpenEnabled", "startup_app_open_enabled",
                    "appOpen"
                )
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "userAppOpenEnabled", "user_app_open_enabled",
                    "userStartupAppOpenEnabled", "user_startup_app_open_enabled",
                    "passengerAppOpenEnabled", "passenger_app_open_enabled"
                )
            )

            val captainBannerEnabled = firstBoolAcross(
                captainNestedSources,
                listOf("bannerEnabled", "banner_enabled", "homeBannerEnabled", "home_banner_enabled", "banner")
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "captainBannerEnabled", "captain_banner_enabled",
                    "captainHomeBannerEnabled", "captain_home_banner_enabled"
                )
            )

            val captainInterstitialEnabled = firstBoolAcross(
                captainNestedSources,
                listOf(
                    "interstitialEnabled", "interstitial_enabled",
                    "rideCompleteInterstitialEnabled", "ride_complete_interstitial_enabled",
                    "interstitial"
                )
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "captainInterstitialEnabled", "captain_interstitial_enabled",
                    "captainRideCompleteInterstitialEnabled", "captain_ride_complete_interstitial_enabled"
                )
            )

            val captainNativeEnabled = firstBoolAcross(
                captainNestedSources,
                listOf(
                    "nativeEnabled", "native_enabled",
                    "historyNativeEnabled", "history_native_enabled",
                    "native"
                )
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "captainNativeEnabled", "captain_native_enabled",
                    "captainHistoryNativeEnabled", "captain_history_native_enabled"
                )
            )

            val captainAppOpenEnabled = firstBoolAcross(
                captainNestedSources,
                listOf(
                    "appOpenEnabled", "app_open_enabled",
                    "startupAppOpenEnabled", "startup_app_open_enabled",
                    "appOpen"
                )
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "captainAppOpenEnabled", "captain_app_open_enabled",
                    "captainStartupAppOpenEnabled", "captain_startup_app_open_enabled"
                )
            )

            val captainWalletBannerEnabled = firstBoolAcross(
                captainNestedSources,
                listOf("walletBannerEnabled", "wallet_banner_enabled", "walletBanner")
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "captainWalletBannerEnabled", "captain_wallet_banner_enabled",
                    "driverWalletBannerEnabled", "driver_wallet_banner_enabled"
                )
            )

            val captainHistoryBannerEnabled = firstBoolAcross(
                captainNestedSources,
                listOf(
                    "historyBannerEnabled", "history_banner_enabled",
                    "rideHistoryBannerEnabled", "ride_history_banner_enabled",
                    "historyBanner"
                )
            ) ?: firstBoolAcross(
                rootSettingsSources,
                listOf(
                    "captainHistoryBannerEnabled", "captain_history_banner_enabled",
                    "captainRideHistoryBannerEnabled", "captain_ride_history_banner_enabled",
                    "driverHistoryBannerEnabled", "driver_history_banner_enabled"
                )
            )

            val userAppId = firstStrAcross(userNestedSources, listOf("appId", "app_id", "admobAppId", "admob_app_id"))
                ?: firstStrAcross(rootSettingsSources, listOf("userAppId", "user_app_id", "appId", "app_id", "admobAppId"))

            val captainAppId = firstStrAcross(captainNestedSources, listOf("appId", "app_id", "admobAppId", "admob_app_id"))
                ?: firstStrAcross(rootSettingsSources, listOf("captainAppId", "captain_app_id", "appId", "app_id", "admobAppId"))

            val userBannerUnitId = firstStrAcross(
                userNestedSources,
                listOf("bannerAdUnitId", "banner_ad_unit_id", "bannerUnitId", "banner_unit_id", "bannerId", "banner_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "userBannerAdUnitId", "user_banner_ad_unit_id",
                    "userBannerUnitId", "user_banner_unit_id",
                    "bannerAdUnitId", "banner_ad_unit_id"
                )
            )

            val userWalletBannerUnitId = firstStrAcross(
                userNestedSources,
                listOf("walletBannerAdUnitId", "wallet_banner_ad_unit_id", "walletBannerUnitId", "wallet_banner_unit_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "userWalletBannerAdUnitId", "user_wallet_banner_ad_unit_id",
                    "walletBannerAdUnitId", "wallet_banner_ad_unit_id"
                )
            )

            val userHistoryBannerUnitId = firstStrAcross(
                userNestedSources,
                listOf("historyBannerAdUnitId", "history_banner_ad_unit_id", "historyBannerUnitId", "history_banner_unit_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "userHistoryBannerAdUnitId", "user_history_banner_ad_unit_id",
                    "historyBannerAdUnitId", "history_banner_ad_unit_id"
                )
            )

            val userInterstitialUnitId = firstStrAcross(
                userNestedSources,
                listOf("interstitialAdUnitId", "interstitial_ad_unit_id", "interstitialUnitId", "interstitial_unit_id", "interstitialId", "interstitial_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "userInterstitialAdUnitId", "user_interstitial_ad_unit_id",
                    "userInterstitialUnitId", "user_interstitial_unit_id",
                    "interstitialAdUnitId", "interstitial_ad_unit_id"
                )
            )

            val userNativeUnitId = firstStrAcross(
                userNestedSources,
                listOf("nativeAdUnitId", "native_ad_unit_id", "nativeUnitId", "native_unit_id", "nativeId", "native_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "userNativeAdUnitId", "user_native_ad_unit_id",
                    "userNativeUnitId", "user_native_unit_id",
                    "nativeAdUnitId", "native_ad_unit_id"
                )
            )

            val userAppOpenUnitId = firstStrAcross(
                userNestedSources,
                listOf("appOpenAdUnitId", "app_open_ad_unit_id", "appOpenUnitId", "app_open_unit_id", "appOpenId", "app_open_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "userAppOpenAdUnitId", "user_app_open_ad_unit_id",
                    "userAppOpenUnitId", "user_app_open_unit_id",
                    "appOpenAdUnitId", "app_open_ad_unit_id"
                )
            )

            val captainBannerUnitId = firstStrAcross(
                captainNestedSources,
                listOf("bannerAdUnitId", "banner_ad_unit_id", "bannerUnitId", "banner_unit_id", "bannerId", "banner_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "captainBannerAdUnitId", "captain_banner_ad_unit_id",
                    "captainBannerUnitId", "captain_banner_unit_id",
                    "bannerAdUnitId", "banner_ad_unit_id"
                )
            )

            val captainWalletBannerUnitId = firstStrAcross(
                captainNestedSources,
                listOf("walletBannerAdUnitId", "wallet_banner_ad_unit_id", "walletBannerUnitId", "wallet_banner_unit_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "captainWalletBannerAdUnitId", "captain_wallet_banner_ad_unit_id",
                    "captainWalletBannerUnitId", "captain_wallet_banner_unit_id"
                )
            )

            val captainHistoryBannerUnitId = firstStrAcross(
                captainNestedSources,
                listOf("historyBannerAdUnitId", "history_banner_ad_unit_id", "historyBannerUnitId", "history_banner_unit_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "captainHistoryBannerAdUnitId", "captain_history_banner_ad_unit_id",
                    "captainHistoryBannerUnitId", "captain_history_banner_unit_id"
                )
            )

            val captainInterstitialUnitId = firstStrAcross(
                captainNestedSources,
                listOf("interstitialAdUnitId", "interstitial_ad_unit_id", "interstitialUnitId", "interstitial_unit_id", "interstitialId", "interstitial_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "captainInterstitialAdUnitId", "captain_interstitial_ad_unit_id",
                    "captainInterstitialUnitId", "captain_interstitial_unit_id",
                    "interstitialAdUnitId", "interstitial_ad_unit_id"
                )
            )

            val captainNativeUnitId = firstStrAcross(
                captainNestedSources,
                listOf("nativeAdUnitId", "native_ad_unit_id", "nativeUnitId", "native_unit_id", "nativeId", "native_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "captainNativeAdUnitId", "captain_native_ad_unit_id",
                    "captainNativeUnitId", "captain_native_unit_id",
                    "nativeAdUnitId", "native_ad_unit_id"
                )
            )

            val captainAppOpenUnitId = firstStrAcross(
                captainNestedSources,
                listOf("appOpenAdUnitId", "app_open_ad_unit_id", "appOpenUnitId", "app_open_unit_id", "appOpenId", "app_open_id")
            ) ?: firstStrAcross(
                rootSettingsSources,
                listOf(
                    "captainAppOpenAdUnitId", "captain_app_open_ad_unit_id",
                    "captainAppOpenUnitId", "captain_app_open_unit_id",
                    "appOpenAdUnitId", "app_open_ad_unit_id"
                )
            )

            AdMobSettings(
                user = resolveAdMobInterfaceSettings(
                    audience = AdMobAudience.USER,
                    remoteAppId = userAppId,
                    fallbackAppId = centralConfig.effectiveAppId,
                    bannerEnabled = userBannerEnabled,
                    remoteBannerAdUnitId = userBannerUnitId,
                    fallbackBannerAdUnitId = centralConfig.effectiveBannerAdUnitId,
                    interstitialEnabled = userInterstitialEnabled,
                    remoteInterstitialAdUnitId = userInterstitialUnitId,
                    fallbackInterstitialAdUnitId = centralConfig.effectiveInterstitialAdUnitId,
                    nativeEnabled = userNativeEnabled,
                    remoteNativeAdUnitId = userNativeUnitId,
                    fallbackNativeAdUnitId = centralConfig.effectiveNativeAdUnitId,
                    appOpenEnabled = userAppOpenEnabled,
                    remoteAppOpenAdUnitId = userAppOpenUnitId,
                    fallbackAppOpenAdUnitId = centralConfig.effectiveAppOpenAdUnitId,
                    walletBannerEnabled = userWalletBannerEnabled,
                    remoteWalletBannerAdUnitId = userWalletBannerUnitId,
                    historyBannerEnabled = userHistoryBannerEnabled,
                    remoteHistoryBannerAdUnitId = userHistoryBannerUnitId,
                    updatedAt = updatedAt
                ),
                captain = resolveAdMobInterfaceSettings(
                    audience = AdMobAudience.CAPTAIN,
                    remoteAppId = captainAppId,
                    fallbackAppId = centralConfig.effectiveAppId,
                    bannerEnabled = captainBannerEnabled,
                    remoteBannerAdUnitId = captainBannerUnitId,
                    fallbackBannerAdUnitId = centralConfig.effectiveBannerAdUnitId,
                    interstitialEnabled = captainInterstitialEnabled,
                    remoteInterstitialAdUnitId = captainInterstitialUnitId,
                    fallbackInterstitialAdUnitId = centralConfig.effectiveInterstitialAdUnitId,
                    nativeEnabled = captainNativeEnabled,
                    remoteNativeAdUnitId = captainNativeUnitId,
                    fallbackNativeAdUnitId = centralConfig.effectiveNativeAdUnitId,
                    appOpenEnabled = captainAppOpenEnabled,
                    remoteAppOpenAdUnitId = captainAppOpenUnitId,
                    fallbackAppOpenAdUnitId = centralConfig.effectiveAppOpenAdUnitId,
                    walletBannerEnabled = captainWalletBannerEnabled,
                    remoteWalletBannerAdUnitId = captainWalletBannerUnitId,
                    historyBannerEnabled = captainHistoryBannerEnabled,
                    remoteHistoryBannerAdUnitId = captainHistoryBannerUnitId,
                    updatedAt = updatedAt
                ),
                updatedAt = updatedAt
            )
        }
    }

    // ---- 6. FARE, PRICING, SURGE & WAITING SETTINGS (appConfig/fareSettings) ----

    private fun DataSnapshot.toSlabConfig(default: FareSlabConfig): FareSlabConfig {
        if (!exists()) return default
        val s1 = dbl("slab1LimitKm", default.slab1LimitKm).coerceIn(0.5, 50.0)
        val s2 = dbl("slab2LimitKm", default.slab2LimitKm).coerceIn(s1, 150.0)
        return FareSlabConfig(
            slab1LimitKm = s1,
            slab1BaseFareInr = dbl("slab1BaseFareInr", default.slab1BaseFareInr).coerceIn(1.0, 2000.0),
            slab2LimitKm = s2,
            slab2RatePerKmInr = dbl("slab2RatePerKmInr", default.slab2RatePerKmInr).coerceIn(0.5, 500.0),
            slab3RatePerKmInr = dbl("slab3RatePerKmInr", default.slab3RatePerKmInr).coerceIn(0.5, 500.0)
        )
    }

    fun observeFareSettings(): Flow<FareSettings> =
        observeNode(rtdb.getReference("appConfig").child("fareSettings")) { snap ->
            val defaults = FareSettings()
            if (!snap.exists()) defaults
            else {
                val slabsNode = snap.child("slabs")
                FareSettings(
                    freeWaitingMinutes = snap.lng("freeWaitingMinutes", 3L).coerceAtLeast(1L),
                    waitingChargePerMinuteInr = snap.lng("waitingChargePerMinuteInr", 2L).coerceAtLeast(0L),
                    adminHelplinePhone = snap.str("adminHelplinePhone", "")
                        .takeIf { it != "+919999999999" }.orEmpty(),
                    bikeBaseFareInr = snap.lng("bikeBaseFareInr", 20L).coerceAtLeast(1L),
                    bikePerKmInr = snap.lng("bikePerKmInr", 7L).coerceAtLeast(1L),
                    autoBaseFareInr = snap.lng("autoBaseFareInr", 35L).coerceAtLeast(1L),
                    autoPerKmInr = snap.lng("autoPerKmInr", 12L).coerceAtLeast(1L),
                    surgeEnabled = snap.bool("surgeEnabled", false),
                    surgePercent = snap.lng("surgePercent", 20L).coerceIn(0L, 300L),
                    bikeTaxiSlab = slabsNode.child("bikeTaxi").toSlabConfig(defaults.bikeTaxiSlab),
                    eRickshawSharingSlab = slabsNode.child("eRickshawSharing").toSlabConfig(defaults.eRickshawSharingSlab),
                    eRickshawFullSlab = slabsNode.child("eRickshawFull").toSlabConfig(defaults.eRickshawFullSlab),
                    autoSharingSlab = slabsNode.child("autoSharing").toSlabConfig(defaults.autoSharingSlab),
                    autoFullSlab = slabsNode.child("autoFull").toSlabConfig(defaults.autoFullSlab),
                    carTaxiSlab = slabsNode.child("carTaxi").toSlabConfig(defaults.carTaxiSlab),
                    updatedAt = snap.lng("updatedAt", 0L)
                )
            }
        }

    // ---- 6B. WELCOME BONUS & REFER-EARN SETTINGS (appConfig/referralSettings) ----

    fun observeReferralSettings(): Flow<ReferralSettings> =
        observeNode(rtdb.getReference("appConfig").child("referralSettings")) { snap ->
            if (!snap.exists()) ReferralSettings()
            else {
                val legacyEnabled = snap.bool("enabled", true)
                val passengerEnabled = if (snap.hasChild("passengerReferralEnabled")) {
                    snap.bool("passengerReferralEnabled", legacyEnabled)
                } else {
                    legacyEnabled
                }
                val captainEnabled = if (snap.hasChild("captainReferralEnabled")) {
                    snap.bool("captainReferralEnabled", legacyEnabled)
                } else {
                    legacyEnabled
                }
                val passengerReward = if (snap.hasChild("passengerRewardAmount")) {
                    snap.lng("passengerRewardAmount", 25L)
                } else {
                    snap.lng("userReferralBonusInr", 25L)
                }.coerceAtLeast(0L)
                val captainReward = if (snap.hasChild("captainRewardAmount")) {
                    snap.lng("captainRewardAmount", 50L)
                } else {
                    50L
                }.coerceAtLeast(0L)
                val customDownloadUrl = snap.str("appDownloadUrl").trim()
                    .ifBlank { snap.str("inviteLink").trim() }
                    .ifBlank { snap.str("playStoreUrl").trim() }
                ReferralSettings(
                    enabled = passengerEnabled || captainEnabled,
                    passengerReferralEnabled = passengerEnabled,
                    passengerRewardAmount = passengerReward,
                    captainReferralEnabled = captainEnabled,
                    captainRewardAmount = captainReward,
                    welcomeBonusAmount = snap.lng("welcomeBonusAmount", 50L).coerceAtLeast(0L),
                    welcomeBonusValidityHours = snap.lng("welcomeBonusValidityHours", 48L).coerceAtLeast(1L),
                    userReferralBonusInr = passengerReward,
                    captainReferralRewardHours = snap.lng("captainReferralRewardHours", 24L).coerceAtLeast(0L),
                    appDownloadUrl = customDownloadUrl,
                    updatedAt = snap.lng("updatedAt", 0L)
                )
            }
        }

    // ---- 6C. PAYOUT LIMIT, PLATFORM FEE & LIVE BOOKING CONTROL (appConfig/operationsSettings) ----

    fun observeOperationsSettings(): Flow<OperationsSettings> =
        observeNode(rtdb.getReference("appConfig").child("operationsSettings")) { snap ->
            if (!snap.exists()) OperationsSettings()
            else {
                val rawNegLimit = snap.lng("captainWalletMaxNegativeLimitInr", DEFAULT_CAPTAIN_MAX_NEGATIVE_WALLET_INR)
                val normalizedNegLimit = if (rawNegLimit > 0L) -rawNegLimit else rawNegLimit
                val rawRadius = snap.dbl("autoDispatchRadiusKm", DEFAULT_AUTO_DISPATCH_RADIUS_KM)
                    .coerceIn(MIN_AUTO_DISPATCH_RADIUS_KM, MAX_AUTO_DISPATCH_RADIUS_KM)
                val platformFee = snap.lng("platformFeeInr", DEFAULT_PLATFORM_FEE_INR).coerceAtLeast(0L)
                val fallbackCommPct = when {
                    snap.hasChild("commissionPercent") -> snap.dbl("commissionPercent", 0.0).coerceIn(0.0, 100.0)
                    snap.hasChild("captainCommissionPercent") -> snap.dbl("captainCommissionPercent", 0.0).coerceIn(0.0, 100.0)
                    else -> 0.0
                }
                val cashDebitMode = snap.str("cashWalletDebitMode", Sawari.com.model.SETTLEMENT_MODE_FLAT).uppercase()
                val cashDebitFlat = if (snap.hasChild("cashWalletDebitFlatInr")) {
                    snap.lng("cashWalletDebitFlatInr", platformFee).coerceAtLeast(0L)
                } else -1L
                val cashDebitPercent = if (snap.hasChild("cashWalletDebitPercent")) {
                    snap.dbl("cashWalletDebitPercent", 0.0).coerceIn(0.0, 100.0)
                } else fallbackCommPct
                val onlineCreditMode = snap.str("onlineWalletCreditMode", Sawari.com.model.SETTLEMENT_MODE_FLAT).uppercase()
                val onlineFlatCut = if (snap.hasChild("onlinePlatformDeductionFlatInr")) {
                    snap.lng("onlinePlatformDeductionFlatInr", platformFee).coerceAtLeast(0L)
                } else -1L
                val onlineCreditPercent = when {
                    snap.hasChild("onlineCaptainCreditPercent") -> snap.dbl("onlineCaptainCreditPercent", 100.0).coerceIn(0.0, 100.0)
                    snap.hasChild("onlineCommissionPercent") -> (100.0 - snap.dbl("onlineCommissionPercent", 0.0).coerceIn(0.0, 100.0)).coerceIn(0.0, 100.0)
                    fallbackCommPct > 0.0 -> (100.0 - fallbackCommPct).coerceIn(0.0, 100.0)
                    else -> 100.0
                }
                OperationsSettings(
                    minCaptainWithdrawalInr = snap.lng("minCaptainWithdrawalInr", 100L).coerceAtLeast(1L),
                    acceptingNewRideBookings = snap.bool("acceptingNewRideBookings", true),
                    platformFeeInr = platformFee,
                    captainWalletMaxNegativeLimitInr = normalizedNegLimit,
                    autoDispatchRadiusKm = rawRadius,
                    cashWalletDebitMode = cashDebitMode,
                    cashWalletDebitFlatInr = cashDebitFlat,
                    cashWalletDebitPercent = cashDebitPercent,
                    onlineWalletCreditMode = onlineCreditMode,
                    onlinePlatformDeductionFlatInr = onlineFlatCut,
                    onlineCaptainCreditPercent = onlineCreditPercent,
                    razorpayKeyId = snap.str("razorpayKeyId", "").trim(),
                    razorpayBackendUrl = snap.str("razorpayBackendUrl", "").trim(),
                    updatedAt = snap.lng("updatedAt", 0L)
                )
            }
        }

    // ---- 6D. LOCAL BANNER ADS (appConfig/bannerAds) ----

    fun observeBannerAds(): Flow<List<BannerAd>> =
        observeNode(rtdb.getReference("appConfig").child("bannerAds")) { snap ->
            snap.children.mapNotNull { ch ->
                if (!ch.exists()) return@mapNotNull null
                val rawTarget = ch.str("targetScreen", BANNER_TARGET_BOTH).uppercase()
                val safeTarget = when (rawTarget) {
                    BANNER_TARGET_USER, BANNER_TARGET_CAPTAIN, BANNER_TARGET_BOTH -> rawTarget
                    else -> BANNER_TARGET_BOTH
                }
                BannerAd(
                    id = ch.key.orEmpty(),
                    title = ch.str("title"),
                    imageUrl = ch.str("imageUrl"),
                    imageBase64 = ch.str("imageBase64"),
                    actionLink = ch.str("actionLink"),
                    targetScreen = safeTarget,
                    isActive = ch.bool("isActive", false),
                    createdAt = ch.lng("createdAt", 0L),
                    updatedAt = ch.lng("updatedAt", 0L)
                )
            }.sortedByDescending { it.updatedAt.takeIf { ts -> ts > 0L } ?: it.createdAt }
        }

    // ---- 7. QUICK PRE-SET RIDE CHAT (rides/{rideId}/messages) ----

    fun observeRideMessages(rideId: String): Flow<List<RideChatMessage>> =
        observeNode(rtdb.getReference("rides").child(rideId).child("messages")) { snap ->
            snap.children.mapNotNull { ch ->
                if (!ch.exists()) return@mapNotNull null
                val txt = ch.str("text").trim()
                if (txt.isBlank()) return@mapNotNull null
                RideChatMessage(
                    id = ch.key.orEmpty(),
                    senderRole = ch.str("senderRole", "USER"),
                    senderName = ch.str("senderName"),
                    text = txt,
                    createdAt = ch.lng("createdAt", 0L)
                )
            }.sortedBy { it.createdAt }
        }

    suspend fun sendRideMessage(
        rideId: String,
        senderRole: String,
        senderName: String,
        text: String
    ): Result<Unit> {
        return try {
            val cleanText = text.trim().take(240)
            require(rideId.isNotBlank() && cleanText.isNotBlank()) { "Message cannot be empty." }
            val msgRef = rtdb.getReference("rides").child(rideId).child("messages").push()
            msgRef.setValue(
                mapOf(
                    "senderRole" to senderRole.uppercase(),
                    "senderName" to senderName.trim().take(60),
                    "text" to cleanText,
                    "createdAt" to ServerValue.TIMESTAMP
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // ---- 8. PASSENGER FAVORITE LOCATIONS (userFavorites/{userUid}) ----

    fun observeUserFavorites(userUid: String): Flow<List<FavoriteLocation>> =
        observeNode(rtdb.getReference("userFavorites").child(userUid)) { snap ->
            snap.children.mapNotNull { ch ->
                if (!ch.exists()) return@mapNotNull null
                val label = ch.str("label").trim()
                val address = ch.str("address").trim()
                if (label.isBlank() && address.isBlank()) return@mapNotNull null
                FavoriteLocation(
                    id = ch.key.orEmpty(),
                    label = label.ifBlank { address.take(28) },
                    address = address.ifBlank { label },
                    lat = ch.dbl("lat", BijnorGeoFence.DISTRICT_CENTER.latitude),
                    lng = ch.dbl("lng", BijnorGeoFence.DISTRICT_CENTER.longitude),
                    tag = ch.str("tag", FAV_TAG_OTHER),
                    createdAt = ch.lng("createdAt", 0L)
                )
            }.sortedWith(
                compareBy<FavoriteLocation> {
                    when (it.normalizedTag) {
                        FAV_TAG_HOME -> 0
                        FAV_TAG_WORK -> 1
                        else -> 2
                    }
                }.thenByDescending { it.createdAt }
            )
        }

    suspend fun saveUserFavoriteLocation(
        userUid: String,
        label: String,
        address: String,
        lat: Double,
        lng: Double,
        tag: String = FAV_TAG_OTHER
    ): Result<FavoriteLocation> {
        return try {
            require(userUid.isNotBlank()) { "Please log in to save favorite locations." }
            require(BijnorGeoFence.isInsideBijnorBounds(lat, lng)) {
                "Favorite location must be inside Bijnor District boundary."
            }
            val normalizedTag = when (tag.trim().uppercase()) {
                FAV_TAG_HOME -> FAV_TAG_HOME
                FAV_TAG_WORK -> FAV_TAG_WORK
                else -> FAV_TAG_OTHER
            }
            val cleanLabel = label.trim().take(40).ifBlank {
                when (normalizedTag) {
                    FAV_TAG_HOME -> "Home"
                    FAV_TAG_WORK -> "Work"
                    else -> "Saved Place"
                }
            }
            val cleanAddress = BijnorGeoFence.sanitizeLocationLabel(
                rawLabel = address.trim().take(180),
                lat = lat,
                lng = lng,
                isPickup = true
            )
            // Keep HOME and WORK as single upsert slots so updating Home/Work replaces cleanly
            val favId = when (normalizedTag) {
                FAV_TAG_HOME -> "slot_home"
                FAV_TAG_WORK -> "slot_work"
                else -> rtdb.getReference("userFavorites").child(userUid).push().key
                    ?: "fav_${System.currentTimeMillis()}"
            }
            val nowMillis = System.currentTimeMillis()
            val payload = mapOf(
                "label" to cleanLabel,
                "address" to cleanAddress,
                "lat" to lat,
                "lng" to lng,
                "tag" to normalizedTag,
                "createdAt" to nowMillis
            )
            rtdb.getReference("userFavorites").child(userUid).child(favId).setValue(payload).await()
            Result.success(
                FavoriteLocation(
                    id = favId,
                    label = cleanLabel,
                    address = cleanAddress,
                    lat = lat,
                    lng = lng,
                    tag = normalizedTag,
                    createdAt = nowMillis
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteUserFavoriteLocation(
        userUid: String,
        favoriteId: String
    ): Result<Unit> {
        return try {
            require(userUid.isNotBlank() && favoriteId.isNotBlank()) { "Invalid favorite location." }
            rtdb.getReference("userFavorites").child(userUid).child(favoriteId).removeValue().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
