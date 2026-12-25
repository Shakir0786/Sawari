package Sawari.com.data

import Sawari.com.model.KycStatus
import Sawari.com.model.RideStatus
import Sawari.com.model.ServiceBookingStatus
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.FirebaseDatabase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

private const val RETENTION_RTDB_URL = "https://sawari-d41ac-default-rtdb.firebaseio.com"

/** Standard 24-hour automatic retention window (in milliseconds). */
const val DATA_RETENTION_24H_MS: Long = 24L * 3_600_000L

/** 48-hour retention window (disabled/expired banner ad images). */
const val DATA_RETENTION_48H_MS: Long = 48L * 3_600_000L

/** 72-hour retention window (rejected top-up & duty pass payment screenshots). */
const val DATA_RETENTION_72H_MS: Long = 72L * 3_600_000L

/** 7-day retention window (completed ride chats, cancelled/expired scheduled & rental bookings). */
const val DATA_RETENTION_7D_MS: Long = 7L * 24L * 3_600_000L

/** 30-day retention window (resolved support ticket proof photos & chats). */
const val DATA_RETENTION_30D_MS: Long = 30L * 24L * 3_600_000L

/** 90-day retention window (cancellation logs, admin logs, resolved safety alerts). */
const val DATA_RETENTION_90D_MS: Long = 90L * 24L * 3_600_000L

/** Minimum interval between background cleanup sweeps on the same device (1 hour). */
const val AUTO_CLEANUP_THROTTLE_MS: Long = 3_600_000L

/** All 9 Base64 image fields stored on a Captain KYC request. */
val KYC_BASE64_IMAGE_FIELDS: List<String> = listOf(
    "aadhaarFrontBase64",
    "aadhaarBackBase64",
    "panPhotoBase64",
    "dlFrontBase64",
    "dlBackBase64",
    "rcPhotoBase64",
    "evPurchaseBillBase64",
    "captainWithEvPhotoBase64",
    "selfieBase64"
)

data class DataRetentionCleanupSummary(
    val approvedTopUpScreenshotsCleared: Int = 0,
    val dutyOnSelfiesCleared: Int = 0,
    val parcelProofPhotosCleared: Int = 0,
    val expiredOrCancelledRequestsDeleted: Int = 0,
    val trackingNodesCleared: Int = 0,
    val readNotifsAndExpiredOtpsDeleted: Int = 0,
    val rejectedKycImagesCleared: Int = 0,
    val rideChatsCleared: Int = 0,
    val rejectedTopUpAndDutyPassScreenshotsCleared: Int = 0,
    val resolvedSupportMediaAndChatsCleared: Int = 0,
    val scheduledAndRentalBookingsDeleted: Int = 0,
    val oldLogsAndResolvedAlertsDeleted: Int = 0,
    val disabledBannerAdImagesCleared: Int = 0
) {
    val totalActions: Int
        get() = approvedTopUpScreenshotsCleared +
            dutyOnSelfiesCleared +
            parcelProofPhotosCleared +
            expiredOrCancelledRequestsDeleted +
            trackingNodesCleared +
            readNotifsAndExpiredOtpsDeleted +
            rejectedKycImagesCleared +
            rideChatsCleared +
            rejectedTopUpAndDutyPassScreenshotsCleared +
            resolvedSupportMediaAndChatsCleared +
            scheduledAndRentalBookingsDeleted +
            oldLogsAndResolvedAlertsDeleted +
            disabledBannerAdImagesCleared
}

/**
 * Pure, unit-testable retention rules for all 13 approved automatic cleanup categories:
 * - 7 categories at 24 hours
 * - 6 additional user-approved timed categories (48h / 72h / 7d / 30d / 90d)
 * Strictly preserves permanent records (UTR/amount, permanent KYC photos, order bills, ticket summaries, active rides).
 */
object SawariRetentionRules {

    fun isOlderThanRetention(
        timestampMillis: Long,
        nowMillis: Long,
        retentionMs: Long = DATA_RETENTION_24H_MS
    ): Boolean = timestampMillis > 0L && (nowMillis - timestampMillis) >= retentionMs

    /** 1. Approved Top-Up Payment Screenshots > 24h (keeps UTR number & amount intact). */
    fun shouldClearApprovedTopUpScreenshot(
        status: String,
        screenshotBase64: String,
        effectiveTimestampMillis: Long,
        nowMillis: Long
    ): Boolean = status.equals("approved", ignoreCase = true) &&
        screenshotBase64.isNotBlank() &&
        isOlderThanRetention(effectiveTimestampMillis, nowMillis, DATA_RETENTION_24H_MS)

    /** 2. Captain's Duty-On Selfie logs > 24h (never touches permanent KYC profile selfie). */
    fun shouldClearDutyOnSelfie(
        selfieBase64: String,
        createdAtMillis: Long,
        nowMillis: Long
    ): Boolean = selfieBase64.isNotBlank() &&
        isOlderThanRetention(createdAtMillis, nowMillis, DATA_RETENTION_24H_MS)

    /** 2B. Deletes any failed Duty-On selfie log immediately and removes entire log nodes >= 24h old. */
    fun shouldDeleteDutySelfieLog(
        matched: Boolean,
        livenessPassed: Boolean,
        createdAtMillis: Long,
        nowMillis: Long,
        expiresAtMillis: Long = 0L
    ): Boolean {
        if (!matched || !livenessPassed) return true
        if (expiresAtMillis > 0L && nowMillis >= expiresAtMillis) return true
        return isOlderThanRetention(createdAtMillis, nowMillis, DATA_RETENTION_24H_MS)
    }

    /** 3. Completed/Cancelled Parcel Pickup & Delivery Photos > 24h (keeps order bill intact). */
    fun shouldClearParcelProofPhotos(
        status: String,
        pickupPhotoBase64: String,
        dropPhotoBase64: String,
        effectiveTimestampMillis: Long,
        nowMillis: Long
    ): Boolean {
        val isTerminal = status.equals(ServiceBookingStatus.DELIVERED.wireValue, ignoreCase = true) ||
            status.equals(ServiceBookingStatus.COMPLETED.wireValue, ignoreCase = true) ||
            status.equals(ServiceBookingStatus.CANCELLED.wireValue, ignoreCase = true)
        return isTerminal &&
            (pickupPhotoBase64.isNotBlank() || dropPhotoBase64.isNotBlank()) &&
            isOlderThanRetention(effectiveTimestampMillis, nowMillis, DATA_RETENTION_24H_MS)
    }

    /** 4A. Expired open ride dispatch requests > 24h. */
    fun shouldDeleteExpiredDispatchRequest(
        createdAtMillis: Long,
        nowMillis: Long
    ): Boolean = isOlderThanRetention(createdAtMillis, nowMillis, DATA_RETENTION_24H_MS)

    /** 4B. Cancelled or expired searching ride records > 24h (never deletes completed/active rides). */
    fun shouldDeleteCancelledOrExpiredRide(
        status: String,
        effectiveTimestampMillis: Long,
        nowMillis: Long
    ): Boolean {
        val isCancelOrExpiredSearch = status.equals(RideStatus.CANCELLED.wireValue, ignoreCase = true) ||
            status.equals(RideStatus.SEARCHING.wireValue, ignoreCase = true)
        return isCancelOrExpiredSearch && isOlderThanRetention(effectiveTimestampMillis, nowMillis, DATA_RETENTION_24H_MS)
    }

    /** 4C. Cancelled (unpaid) or expired open parcel requests > 24h (preserves delivered/paid bills). */
    fun shouldDeleteCancelledOrExpiredParcelRequest(
        status: String,
        cashCollected: Boolean,
        effectiveTimestampMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (cashCollected) return false
        val isExpiredOpen = status.equals(ServiceBookingStatus.OPEN.wireValue, ignoreCase = true)
        val isCancelled = status.equals(ServiceBookingStatus.CANCELLED.wireValue, ignoreCase = true)
        return (isExpiredOpen || isCancelled) && isOlderThanRetention(effectiveTimestampMillis, nowMillis, DATA_RETENTION_24H_MS)
    }

    /** 5. Live GPS tracking / route breadcrumbs once ride has finished (completed/cancelled) or > 24h old. */
    fun shouldDeleteRideTrackingNode(
        rideStatus: String?,
        lastUpdatedMillis: Long,
        nowMillis: Long
    ): Boolean {
        val finished = rideStatus == null ||
            rideStatus.equals(RideStatus.COMPLETED.wireValue, ignoreCase = true) ||
            rideStatus.equals(RideStatus.CANCELLED.wireValue, ignoreCase = true)
        if (finished && rideStatus != null) return true
        return isOlderThanRetention(lastUpdatedMillis, nowMillis, DATA_RETENTION_24H_MS)
    }

    /** 6. Read notifications and old/expired OTP logs > 24h. */
    fun shouldDeleteNotificationOrOtpLog(
        type: String,
        otpValue: String,
        isRead: Boolean,
        isDismissed: Boolean,
        createdAtMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (!isOlderThanRetention(createdAtMillis, nowMillis, DATA_RETENTION_24H_MS)) return false
        val isOtpEntry = otpValue.isNotBlank() ||
            type.equals("ride_otp", ignoreCase = true) ||
            type.equals("parcel_otp", ignoreCase = true) ||
            type.equals("otp", ignoreCase = true) ||
            type.equals("otp_log", ignoreCase = true)
        return isRead || isDismissed || isOtpEntry
    }

    /** 7. Rejected KYC old images > 24h (never touches pending or approved KYC photos). */
    fun shouldClearRejectedKycImages(
        status: String,
        hasAnyImage: Boolean,
        effectiveTimestampMillis: Long,
        nowMillis: Long
    ): Boolean = status.equals(KycStatus.REJECTED.wireValue, ignoreCase = true) &&
        hasAnyImage &&
        isOlderThanRetention(effectiveTimestampMillis, nowMillis, DATA_RETENTION_24H_MS)

    /** 8 (New #1). Completed/cancelled ride in-app chat messages > 7 days. */
    fun shouldDeleteRideChatMessages(
        rideStatus: String,
        hasMessages: Boolean,
        effectiveTimestampMillis: Long,
        nowMillis: Long
    ): Boolean {
        val isTerminal = rideStatus.equals(RideStatus.COMPLETED.wireValue, ignoreCase = true) ||
            rideStatus.equals(RideStatus.CANCELLED.wireValue, ignoreCase = true)
        return isTerminal &&
            hasMessages &&
            isOlderThanRetention(effectiveTimestampMillis, nowMillis, DATA_RETENTION_7D_MS)
    }

    /** 9A (New #2). Rejected Top-Up payment screenshots > 72 hours (keeps UTR, amount & reason). */
    fun shouldClearRejectedTopUpScreenshot(
        status: String,
        screenshotBase64: String,
        effectiveTimestampMillis: Long,
        nowMillis: Long
    ): Boolean = status.equals("rejected", ignoreCase = true) &&
        screenshotBase64.isNotBlank() &&
        isOlderThanRetention(effectiveTimestampMillis, nowMillis, DATA_RETENTION_72H_MS)

    /** 9B (New #2). Approved/Rejected Duty Pass payment screenshots > 72 hours (keeps UTR, amount & plan). */
    fun shouldClearDutyPassScreenshot(
        status: String,
        screenshotBase64: String,
        effectiveTimestampMillis: Long,
        nowMillis: Long
    ): Boolean {
        val isProcessed = status.equals("approved", ignoreCase = true) ||
            status.equals("rejected", ignoreCase = true)
        return isProcessed &&
            screenshotBase64.isNotBlank() &&
            isOlderThanRetention(effectiveTimestampMillis, nowMillis, DATA_RETENTION_72H_MS)
    }

    /** 10 (New #3). Resolved/closed support complaint proof photos & chat logs > 30 days (keeps ticket summary). */
    fun shouldClearResolvedSupportMediaAndChats(
        status: String,
        hasProofPhotoOrChat: Boolean,
        effectiveTimestampMillis: Long,
        nowMillis: Long
    ): Boolean {
        val isResolved = status.equals("resolved", ignoreCase = true) ||
            status.equals("closed", ignoreCase = true)
        return isResolved &&
            hasProofPhotoOrChat &&
            isOlderThanRetention(effectiveTimestampMillis, nowMillis, DATA_RETENTION_30D_MS)
    }

    /** 11 (New #4). Cancelled or expired unaccepted Scheduled Rides & Outstation/Rental bookings > 7 days. */
    fun shouldDeleteCancelledOrExpiredScheduledOrRental(
        status: String,
        scheduledForMillis: Long,
        updatedOrCreatedMillis: Long,
        nowMillis: Long
    ): Boolean {
        val isCancelled = status.equals(ServiceBookingStatus.CANCELLED.wireValue, ignoreCase = true)
        if (isCancelled) {
            return isOlderThanRetention(updatedOrCreatedMillis, nowMillis, DATA_RETENTION_7D_MS)
        }
        val isUnacceptedOpen = status.equals(ServiceBookingStatus.SCHEDULED.wireValue, ignoreCase = true) ||
            status.equals(ServiceBookingStatus.OPEN.wireValue, ignoreCase = true)
        if (!isUnacceptedOpen) return false
        val expiryAnchor = maxOf(scheduledForMillis, updatedOrCreatedMillis)
        return isOlderThanRetention(expiryAnchor, nowMillis, DATA_RETENTION_7D_MS)
    }

    /** 12A (New #5). Old cancellation_logs and admin_logs > 90 days. */
    fun shouldDeleteOldAuditOrCancelLog(
        createdAtMillis: Long,
        nowMillis: Long
    ): Boolean = isOlderThanRetention(createdAtMillis, nowMillis, DATA_RETENTION_90D_MS)

    /** 12B (New #5). Resolved/closed/dismissed safety alerts > 90 days (never deletes ACTIVE alerts). */
    fun shouldDeleteResolvedSafetyAlert(
        status: String,
        effectiveTimestampMillis: Long,
        nowMillis: Long
    ): Boolean {
        val isResolved = status.equals("resolved", ignoreCase = true) ||
            status.equals("closed", ignoreCase = true) ||
            status.equals("dismissed", ignoreCase = true)
        return isResolved && isOlderThanRetention(effectiveTimestampMillis, nowMillis, DATA_RETENTION_90D_MS)
    }

    /** 13 (New #6). Disabled or expired banner ad images > 48 hours (never touches active, non-expired ads). */
    fun shouldClearDisabledOrExpiredBannerImage(
        isActive: Boolean,
        hasImage: Boolean,
        disabledOrUpdatedAtMillis: Long,
        expiresAtMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (!hasImage) return false
        val expiredOver48h = expiresAtMillis > 0L &&
            isOlderThanRetention(expiresAtMillis, nowMillis, DATA_RETENTION_48H_MS)
        if (expiredOver48h) return true
        return !isActive && isOlderThanRetention(disabledOrUpdatedAtMillis, nowMillis, DATA_RETENTION_48H_MS)
    }
}

/**
 * Automatic 24-hour Firebase RTDB Data Retention Cleaner.
 * Executes silently in background IO threads and batches mutations via atomic `updateChildren`.
 */
class SawariDataRetentionCleaner(
    private val rtdb: FirebaseDatabase = FirebaseDatabase.getInstance(RETENTION_RTDB_URL)
) {
    private val rootRef get() = rtdb.reference

    private suspend fun fetchOnceOrNull(path: String): DataSnapshot? = runCatching {
        withTimeout(10_000L) {
            rtdb.getReference(path).get().await()
        }
    }.getOrNull()

    private fun DataSnapshot.str(key: String): String =
        child(key).value?.toString().orEmpty().trim()

    private fun DataSnapshot.lng(key: String): Long =
        (child(key).value as? Number)?.toLong() ?: 0L

    private fun DataSnapshot.bool(key: String): Boolean =
        when (val v = child(key).value) {
            is Boolean -> v
            is String -> v.equals("true", ignoreCase = true)
            else -> false
        }

    /**
     * Immediately removes ephemeral live GPS tracking coordinates / route breadcrumbs
     * when a ride completes or is cancelled.
     */
    suspend fun cleanupFinishedRideTracking(rideId: String) {
        if (rideId.isBlank()) return
        withContext(Dispatchers.IO) {
            runCatching {
                val updates = mapOf<String, Any?>(
                    "rides/$rideId/liveLocation" to null,
                    "rides/$rideId/routeBreadcrumbs" to null,
                    "rides/$rideId/gpsBreadcrumbs" to null,
                    "live_tracking/$rideId" to null,
                    "route_breadcrumbs/$rideId" to null,
                    "safetyRadarLogs/$rideId" to null
                )
                withTimeout(8_000L) {
                    rootRef.updateChildren(updates).await()
                }
            }
        }
    }

    /**
     * Runs the automatic multi-window cleanup sweep across all 13 approved categories:
     * - 7 categories at 24h
     * - Ride in-app chat messages at 7d
     * - Rejected top-up & processed duty pass screenshots at 72h
     * - Resolved support complaint proof photos & chats at 30d
     * - Cancelled/expired scheduled rides & rental/outstation bookings at 7d
     * - Cancellation logs, admin logs & resolved safety alerts at 90d
     * - Disabled/expired banner ad images at 48h
     */
    suspend fun run24HourCleanupSweep(
        activeUserUid: String? = null,
        activeCaptainUid: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Result<DataRetentionCleanupSummary> = withContext(Dispatchers.IO) {
        try {
            val updates = mutableMapOf<String, Any?>()
            var approvedTopUpsCleared = 0
            var dutySelfiesCleared = 0
            var parcelPhotosCleared = 0
            var requestsDeleted = 0
            var trackingCleared = 0
            var notifsAndOtpsDeleted = 0
            var rejectedKycCleared = 0
            var rideChatsCleared = 0
            var rejectedTopUpAndDutyPassCleared = 0
            var resolvedSupportCleared = 0
            var scheduledAndRentalDeleted = 0
            var oldLogsAndAlertsDeleted = 0
            var disabledBannerAdsCleared = 0

            // 1 & 9A. Wallet Top-Up Screenshots (Captain & User): Approved > 24h, Rejected > 72h (keep UTR, amount & reason intact)
            listOf("walletTopUpRequests", "userWalletTopUpRequests").forEach { topUpNode ->
                fetchOnceOrNull(topUpNode)?.children?.forEach { snap ->
                    val reqId = snap.key.orEmpty()
                    if (reqId.isBlank()) return@forEach
                    val status = snap.str("status")
                    val screenshot = snap.str("screenshotBase64")
                    val effectiveTs = maxOf(
                        snap.lng("processedAt"),
                        snap.lng("approvedAt"),
                        snap.lng("rejectedAt"),
                        snap.lng("updatedAt"),
                        snap.lng("createdAt")
                    )
                    if (SawariRetentionRules.shouldClearApprovedTopUpScreenshot(status, screenshot, effectiveTs, nowMillis)) {
                        updates["$topUpNode/$reqId/screenshotBase64"] = ""
                        updates["$topUpNode/$reqId/screenshotPrunedAt"] = nowMillis
                        approvedTopUpsCleared++
                    } else if (SawariRetentionRules.shouldClearRejectedTopUpScreenshot(status, screenshot, effectiveTs, nowMillis)) {
                        updates["$topUpNode/$reqId/screenshotBase64"] = ""
                        updates["$topUpNode/$reqId/screenshotPrunedAt"] = nowMillis
                        rejectedTopUpAndDutyPassCleared++
                    }
                }
            }

            // 9B. Duty Pass Request Screenshots: Approved/Rejected > 72h (keep UTR, amount & plan intact)
            fetchOnceOrNull("dutyPassRequests")?.children?.forEach { snap ->
                val reqId = snap.key.orEmpty()
                if (reqId.isBlank()) return@forEach
                val status = snap.str("status")
                val screenshot = snap.str("screenshotBase64")
                val effectiveTs = maxOf(
                    snap.lng("processedAt"),
                    snap.lng("approvedAt"),
                    snap.lng("rejectedAt"),
                    snap.lng("updatedAt"),
                    snap.lng("createdAt")
                )
                if (SawariRetentionRules.shouldClearDutyPassScreenshot(status, screenshot, effectiveTs, nowMillis)) {
                    updates["dutyPassRequests/$reqId/screenshotBase64"] = ""
                    updates["dutyPassRequests/$reqId/screenshotPrunedAt"] = nowMillis
                    rejectedTopUpAndDutyPassCleared++
                }
            }

            // 2. Captain Duty-On Selfie logs: delete failed logs immediately & delete any log >= 24h old
            // (never touches permanent KYC selfie on /captains/{uid}/selfieBase64)
            fetchOnceOrNull("duty_selfie_logs")?.children?.forEach { snap ->
                val logId = snap.key.orEmpty()
                if (logId.isBlank()) return@forEach
                val matched = snap.bool("matched")
                val livenessPassed = if (snap.hasChild("livenessPassed")) snap.bool("livenessPassed") else matched
                val createdAt = snap.lng("createdAt")
                val expiresAt = snap.lng("expiresAt")
                if (SawariRetentionRules.shouldDeleteDutySelfieLog(
                        matched = matched,
                        livenessPassed = livenessPassed,
                        createdAtMillis = createdAt,
                        nowMillis = nowMillis,
                        expiresAtMillis = expiresAt
                    )
                ) {
                    updates["duty_selfie_logs/$logId"] = null
                    val capUid = snap.str("captainUid")
                    val dateKey = snap.str("dateKey")
                    if (capUid.isNotBlank() && dateKey.isNotBlank()) {
                        updates["captains/$capUid/dutySelfieLogs/$dateKey/$logId"] = null
                    }
                    dutySelfiesCleared++
                }
            }
            if (!activeCaptainUid.isNullOrBlank()) {
                fetchOnceOrNull("captains/$activeCaptainUid/dutySelfieLogs")?.children?.forEach { dateSnap ->
                    val dateKey = dateSnap.key.orEmpty()
                    if (dateKey.isBlank()) return@forEach
                    dateSnap.children.forEach { logSnap ->
                        val logId = logSnap.key.orEmpty()
                        if (logId.isBlank()) return@forEach
                        val matched = logSnap.bool("matched")
                        val livenessPassed = if (logSnap.hasChild("livenessPassed")) logSnap.bool("livenessPassed") else matched
                        val createdAt = logSnap.lng("createdAt")
                        val expiresAt = logSnap.lng("expiresAt")
                        if (SawariRetentionRules.shouldDeleteDutySelfieLog(
                                matched = matched,
                                livenessPassed = livenessPassed,
                                createdAtMillis = createdAt,
                                nowMillis = nowMillis,
                                expiresAtMillis = expiresAt
                            )
                        ) {
                            updates["captains/$activeCaptainUid/dutySelfieLogs/$dateKey/$logId"] = null
                            dutySelfiesCleared++
                        }
                    }
                }
            }

            // 3 & 4C. Completed/Cancelled Parcel Proof Photos > 24h (keep bill) + Cancelled/Expired Parcel Requests > 24h
            fetchOnceOrNull("parcel_deliveries")?.children?.forEach { snap ->
                val orderId = snap.key.orEmpty()
                if (orderId.isBlank()) return@forEach
                val status = snap.str("status")
                val cashCollected = snap.bool("cashCollected")
                val effectiveTs = maxOf(snap.lng("deliveredAt"), snap.lng("updatedAt"), snap.lng("createdAt"))
                if (SawariRetentionRules.shouldDeleteCancelledOrExpiredParcelRequest(status, cashCollected, effectiveTs, nowMillis)) {
                    updates["parcel_deliveries/$orderId"] = null
                    requestsDeleted++
                } else {
                    val pickupPhoto = snap.str("pickupParcelPhotoBase64")
                    val dropPhoto = snap.str("dropParcelPhotoBase64")
                    if (SawariRetentionRules.shouldClearParcelProofPhotos(status, pickupPhoto, dropPhoto, effectiveTs, nowMillis)) {
                        updates["parcel_deliveries/$orderId/pickupParcelPhotoBase64"] = ""
                        updates["parcel_deliveries/$orderId/dropParcelPhotoBase64"] = ""
                        updates["parcel_deliveries/$orderId/photosPrunedAt"] = nowMillis
                        parcelPhotosCleared++
                    }
                    // Also clear expired OTP on completed/delivered parcels > 24h
                    val otp = snap.str("deliveryOtp")
                    if (otp.isNotBlank() &&
                        (status.equals(ServiceBookingStatus.DELIVERED.wireValue, ignoreCase = true) ||
                            status.equals(ServiceBookingStatus.COMPLETED.wireValue, ignoreCase = true)) &&
                        SawariRetentionRules.isOlderThanRetention(effectiveTs, nowMillis, DATA_RETENTION_24H_MS)
                    ) {
                        updates["parcel_deliveries/$orderId/deliveryOtp"] = ""
                        notifsAndOtpsDeleted++
                    }
                }
            }

            // 4A. Expired open ride dispatch requests > 24h
            fetchOnceOrNull("dispatch_requests")?.children?.forEach { snap ->
                val reqId = snap.key.orEmpty()
                if (reqId.isBlank()) return@forEach
                val createdAt = snap.lng("createdAt")
                if (SawariRetentionRules.shouldDeleteExpiredDispatchRequest(createdAt, nowMillis)) {
                    updates["dispatch_requests/$reqId"] = null
                    requestsDeleted++
                }
            }

            // 4B, 5, 6 & 8. Rides: delete cancelled/expired > 24h, clear finished tracking/breadcrumbs, expired rideOtp > 24h, & ride chat messages > 7d
            val rideStatusById = mutableMapOf<String, String>()
            fetchOnceOrNull("rides")?.children?.forEach { snap ->
                val rideId = snap.key.orEmpty()
                if (rideId.isBlank()) return@forEach
                val status = snap.str("status")
                rideStatusById[rideId] = status
                val effectiveTs = maxOf(
                    snap.lng("completedAt"),
                    snap.lng("cancelledAt"),
                    snap.lng("updatedAt"),
                    snap.lng("createdAt")
                )
                if (SawariRetentionRules.shouldDeleteCancelledOrExpiredRide(status, effectiveTs, nowMillis)) {
                    updates["rides/$rideId"] = null
                    requestsDeleted++
                } else if (status.equals(RideStatus.COMPLETED.wireValue, ignoreCase = true)) {
                    if (snap.hasChild("liveLocation")) {
                        updates["rides/$rideId/liveLocation"] = null
                        trackingCleared++
                    }
                    if (snap.hasChild("routeBreadcrumbs")) {
                        updates["rides/$rideId/routeBreadcrumbs"] = null
                        trackingCleared++
                    }
                    if (snap.hasChild("gpsBreadcrumbs")) {
                        updates["rides/$rideId/gpsBreadcrumbs"] = null
                        trackingCleared++
                    }
                    val otp = snap.str("rideOtp")
                    if (otp.isNotBlank() && SawariRetentionRules.isOlderThanRetention(effectiveTs, nowMillis, DATA_RETENTION_24H_MS)) {
                        updates["rides/$rideId/rideOtp"] = ""
                        notifsAndOtpsDeleted++
                    }
                    // Prune redundant duplicated Captain Base64 selfie on already-completed rides
                    if (snap.str("captainSelfieBase64").isNotBlank()) {
                        updates["rides/$rideId/captainSelfieBase64"] = ""
                        trackingCleared++
                    }
                    // 8 (New #1). In-app ride chat messages > 7 days after ride completion
                    val messagesSnap = snap.child("messages")
                    val hasMessages = messagesSnap.exists() && messagesSnap.childrenCount > 0L
                    if (hasMessages) {
                        val latestMsgTs = messagesSnap.children.maxOfOrNull { it.lng("createdAt") } ?: 0L
                        val chatAnchorTs = maxOf(effectiveTs, latestMsgTs)
                        if (SawariRetentionRules.shouldDeleteRideChatMessages(status, true, chatAnchorTs, nowMillis)) {
                            updates["rides/$rideId/messages"] = null
                            updates["rides/$rideId/chatPrunedAt"] = nowMillis
                            rideChatsCleared++
                        }
                    }
                }
            }

            // 5. Live GPS tracking coordinates / route breadcrumbs after ride ends or > 24h stale
            listOf("safetyRadarLogs", "live_tracking", "route_breadcrumbs").forEach { nodeName ->
                fetchOnceOrNull(nodeName)?.children?.forEach { rideNode ->
                    val rideId = rideNode.key.orEmpty()
                    if (rideId.isBlank()) return@forEach
                    val latestTs = maxOf(
                        rideNode.lng("updatedAt"),
                        rideNode.lng("timestamp"),
                        rideNode.children.maxOfOrNull { maxOf(it.lng("timestamp"), it.lng("createdAt"), it.lng("updatedAt")) } ?: 0L
                    )
                    val rideStatus = rideStatusById[rideId]
                    if (SawariRetentionRules.shouldDeleteRideTrackingNode(rideStatus, latestTs, nowMillis)) {
                        updates["$nodeName/$rideId"] = null
                        trackingCleared++
                    }
                }
            }
            fetchOnceOrNull("active_captains")?.children?.forEach { capNode ->
                val capUid = capNode.key.orEmpty()
                if (capUid.isBlank()) return@forEach
                val updatedAt = capNode.lng("updatedAt")
                if (SawariRetentionRules.isOlderThanRetention(updatedAt, nowMillis, DATA_RETENTION_24H_MS)) {
                    updates["active_captains/$capUid"] = null
                    trackingCleared++
                }
            }

            // 6. Read Notifications & Old/Expired OTP Logs > 24h
            suspend fun sweepNotificationBucket(path: String) {
                fetchOnceOrNull(path)?.children?.forEach { snap ->
                    val notifId = snap.key.orEmpty()
                    if (notifId.isBlank()) return@forEach
                    val type = snap.str("type")
                    val otpVal = snap.str("otp")
                    val isRead = snap.bool("isRead") || snap.bool("read")
                    val isDismissed = snap.bool("isDismissed")
                    val createdAt = maxOf(snap.lng("createdAt"), snap.lng("timestamp"))
                    if (SawariRetentionRules.shouldDeleteNotificationOrOtpLog(type, otpVal, isRead, isDismissed, createdAt, nowMillis)) {
                        updates["$path/$notifId"] = null
                        notifsAndOtpsDeleted++
                    }
                }
            }
            if (!activeUserUid.isNullOrBlank()) {
                sweepNotificationBucket("pushNotifications/users/$activeUserUid")
            }
            if (!activeCaptainUid.isNullOrBlank()) {
                sweepNotificationBucket("pushNotifications/captains/$activeCaptainUid")
            }
            fetchOnceOrNull("pushNotifications/captain_dispatch")?.children?.forEach { snap ->
                val reqId = snap.key.orEmpty()
                if (reqId.isBlank()) return@forEach
                val createdAt = maxOf(snap.lng("createdAt"), snap.lng("timestamp"))
                if (SawariRetentionRules.isOlderThanRetention(createdAt, nowMillis, DATA_RETENTION_24H_MS)) {
                    updates["pushNotifications/captain_dispatch/$reqId"] = null
                    notifsAndOtpsDeleted++
                }
            }
            fetchOnceOrNull("otp_logs")?.children?.forEach { snap ->
                val logId = snap.key.orEmpty()
                if (logId.isBlank()) return@forEach
                val createdAt = maxOf(snap.lng("createdAt"), snap.lng("timestamp"))
                if (SawariRetentionRules.isOlderThanRetention(createdAt, nowMillis, DATA_RETENTION_24H_MS)) {
                    updates["otp_logs/$logId"] = null
                    notifsAndOtpsDeleted++
                }
            }

            // 7. Rejected KYC old images > 24h (never touches pending or approved KYC records)
            fetchOnceOrNull("kyc_requests")?.children?.forEach { snap ->
                val kycId = snap.key.orEmpty()
                if (kycId.isBlank()) return@forEach
                val status = snap.str("status")
                val effectiveTs = maxOf(snap.lng("updatedAt"), snap.lng("createdAt"))
                val hasAnyImage = KYC_BASE64_IMAGE_FIELDS.any { field -> snap.str(field).isNotBlank() }
                if (SawariRetentionRules.shouldClearRejectedKycImages(status, hasAnyImage, effectiveTs, nowMillis)) {
                    KYC_BASE64_IMAGE_FIELDS.forEach { field ->
                        if (snap.str(field).isNotBlank()) {
                            updates["kyc_requests/$kycId/$field"] = ""
                        }
                    }
                    updates["kyc_requests/$kycId/rejectedImagesPrunedAt"] = nowMillis
                    rejectedKycCleared++
                }
            }

            // 10 (New #3). Resolved Support Complaint proof photos & chats > 30 days (keeps ticket summary intact)
            fetchOnceOrNull("supportComplaints")?.children?.forEach { snap ->
                val ticketId = snap.key.orEmpty()
                if (ticketId.isBlank()) return@forEach
                val status = snap.str("status")
                val hasProof = snap.str("proofImageBase64").isNotBlank()
                val hasUserChat = snap.child("userChat").exists() && snap.child("userChat").childrenCount > 0L
                val hasCaptainChat = snap.child("captainChat").exists() && snap.child("captainChat").childrenCount > 0L
                val hasLegacyMessages = snap.child("messages").exists() && snap.child("messages").childrenCount > 0L
                val hasMediaOrChat = hasProof || hasUserChat || hasCaptainChat || hasLegacyMessages
                val effectiveTs = maxOf(snap.lng("resolvedAt"), snap.lng("updatedAt"), snap.lng("createdAt"))
                if (SawariRetentionRules.shouldClearResolvedSupportMediaAndChats(status, hasMediaOrChat, effectiveTs, nowMillis)) {
                    if (hasProof) updates["supportComplaints/$ticketId/proofImageBase64"] = ""
                    if (hasUserChat) updates["supportComplaints/$ticketId/userChat"] = null
                    if (hasCaptainChat) updates["supportComplaints/$ticketId/captainChat"] = null
                    if (hasLegacyMessages) updates["supportComplaints/$ticketId/messages"] = null
                    updates["supportComplaints/$ticketId/mediaAndChatsPrunedAt"] = nowMillis
                    resolvedSupportCleared++
                }
            }

            // 11 (New #4). Cancelled / Expired Scheduled Rides & Rental/Outstation Bookings > 7 days
            listOf("scheduled_rides", "rental_outstation_bookings").forEach { nodeName ->
                fetchOnceOrNull(nodeName)?.children?.forEach { snap ->
                    val bookingId = snap.key.orEmpty()
                    if (bookingId.isBlank()) return@forEach
                    val status = snap.str("status")
                    val scheduledFor = snap.lng("scheduledForMillis")
                    val updatedOrCreated = maxOf(snap.lng("updatedAt"), snap.lng("createdAt"))
                    if (SawariRetentionRules.shouldDeleteCancelledOrExpiredScheduledOrRental(
                            status = status,
                            scheduledForMillis = scheduledFor,
                            updatedOrCreatedMillis = updatedOrCreated,
                            nowMillis = nowMillis
                        )
                    ) {
                        updates["$nodeName/$bookingId"] = null
                        scheduledAndRentalDeleted++
                    }
                }
            }

            // 12 (New #5). Old Cancellation Logs, Admin Logs & Resolved Safety Alerts > 90 days
            listOf("cancellation_logs", "admin_logs").forEach { logNode ->
                fetchOnceOrNull(logNode)?.children?.forEach { snap ->
                    val logId = snap.key.orEmpty()
                    if (logId.isBlank()) return@forEach
                    val createdAt = maxOf(snap.lng("createdAt"), snap.lng("timestamp"))
                    if (SawariRetentionRules.shouldDeleteOldAuditOrCancelLog(createdAt, nowMillis)) {
                        updates["$logNode/$logId"] = null
                        oldLogsAndAlertsDeleted++
                    }
                }
            }
            fetchOnceOrNull("safetyAlerts")?.children?.forEach { snap ->
                val alertId = snap.key.orEmpty()
                if (alertId.isBlank()) return@forEach
                val status = snap.str("status")
                val effectiveTs = maxOf(
                    snap.lng("resolvedAt"),
                    snap.lng("updatedAt"),
                    snap.lng("timestamp"),
                    snap.lng("createdAt")
                )
                if (SawariRetentionRules.shouldDeleteResolvedSafetyAlert(status, effectiveTs, nowMillis)) {
                    updates["safetyAlerts/$alertId"] = null
                    oldLogsAndAlertsDeleted++
                }
            }

            // 13 (New #6). Disabled / Expired Banner Ads Images > 48 hours (never touches active, non-expired ads)
            fetchOnceOrNull("appConfig/bannerAds")?.children?.forEach { snap ->
                val adId = snap.key.orEmpty()
                if (adId.isBlank()) return@forEach
                val isActive = snap.bool("isActive")
                val imageBase64 = snap.str("imageBase64")
                val imageUrl = snap.str("imageUrl")
                val hasImage = imageBase64.isNotBlank() || imageUrl.isNotBlank()
                val disabledOrUpdated = maxOf(snap.lng("disabledAt"), snap.lng("updatedAt"), snap.lng("createdAt"))
                val expiresAt = snap.lng("expiresAt")
                if (SawariRetentionRules.shouldClearDisabledOrExpiredBannerImage(
                        isActive = isActive,
                        hasImage = hasImage,
                        disabledOrUpdatedAtMillis = disabledOrUpdated,
                        expiresAtMillis = expiresAt,
                        nowMillis = nowMillis
                    )
                ) {
                    if (imageBase64.isNotBlank()) updates["appConfig/bannerAds/$adId/imageBase64"] = ""
                    if (imageUrl.isNotBlank()) updates["appConfig/bannerAds/$adId/imageUrl"] = ""
                    if (isActive && expiresAt > 0L) updates["appConfig/bannerAds/$adId/isActive"] = false
                    updates["appConfig/bannerAds/$adId/imagePrunedAt"] = nowMillis
                    disabledBannerAdsCleared++
                }
            }

            if (updates.isNotEmpty()) {
                withTimeout(15_000L) {
                    rootRef.updateChildren(updates).await()
                }
            }

            Result.success(
                DataRetentionCleanupSummary(
                    approvedTopUpScreenshotsCleared = approvedTopUpsCleared,
                    dutyOnSelfiesCleared = dutySelfiesCleared,
                    parcelProofPhotosCleared = parcelPhotosCleared,
                    expiredOrCancelledRequestsDeleted = requestsDeleted,
                    trackingNodesCleared = trackingCleared,
                    readNotifsAndExpiredOtpsDeleted = notifsAndOtpsDeleted,
                    rejectedKycImagesCleared = rejectedKycCleared,
                    rideChatsCleared = rideChatsCleared,
                    rejectedTopUpAndDutyPassScreenshotsCleared = rejectedTopUpAndDutyPassCleared,
                    resolvedSupportMediaAndChatsCleared = resolvedSupportCleared,
                    scheduledAndRentalBookingsDeleted = scheduledAndRentalDeleted,
                    oldLogsAndResolvedAlertsDeleted = oldLogsAndAlertsDeleted,
                    disabledBannerAdImagesCleared = disabledBannerAdsCleared
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
