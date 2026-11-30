package Sawari.com.data

import Sawari.com.model.CreateComplaintResult
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariRide
import Sawari.com.model.SawariUser
import Sawari.com.model.SupportChatMessage
import Sawari.com.model.SupportComplaint
import Sawari.com.model.VehicleType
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

private const val SAWARI_SUPPORT_RTDB_URL = "https://sawari-d41ac-default-rtdb.firebaseio.com"

class SupportComplaintRepository(
    private val rtdb: FirebaseDatabase = FirebaseDatabase.getInstance(SAWARI_SUPPORT_RTDB_URL)
) {
    private val rootRef: DatabaseReference get() = rtdb.reference
    private val complaintsRef: DatabaseReference get() = rtdb.getReference("supportComplaints")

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

    private fun DataSnapshot.intVal(key: String, default: Int = 0): Int =
        lng(key, default.toLong()).toInt()

    private fun DataSnapshot.toSupportComplaint(): SupportComplaint? {
        if (!exists()) return null
        val id = key.orEmpty()
        if (id.isBlank()) return null
        return SupportComplaint(
            id = id,
            ticketNumber = str("ticketNumber").ifBlank { "#TKT-${id.takeLast(4).uppercase()}" },
            status = str("status", "open"),
            closingNote = str("closingNote"),
            rideId = str("rideId"),
            rideDate = lng("rideDate", 0L),
            pickupAddress = str("pickupAddress"),
            dropAddress = str("dropAddress"),
            totalFare = lng("totalFare", 0L),
            finalPaidFare = lng("finalPaidFare", 0L),
            promoCodeUsed = str("promoCodeUsed"),
            paymentMethod = str("paymentMethod"),
            captainUid = str("captainUid"),
            captainName = str("captainName"),
            captainPhone = str("captainPhone"),
            vehicleNumber = str("vehicleNumber"),
            vehicleModel = str("vehicleModel"),
            userUid = str("userUid"),
            userName = str("userName"),
            userPhone = str("userPhone"),
            reporterUid = str("reporterUid"),
            reporterRole = str("reporterRole", "user"),
            accusedUid = str("accusedUid"),
            reason = str("reason"),
            description = str("description"),
            proofImageBase64 = str("proofImageBase64"),
            unreadForUser = intVal("unreadForUser", 0).coerceAtLeast(0),
            unreadForCaptain = intVal("unreadForCaptain", 0).coerceAtLeast(0),
            unreadForAdminFromUser = intVal("unreadForAdminFromUser", 0).coerceAtLeast(0),
            unreadForAdminFromCaptain = intVal("unreadForAdminFromCaptain", 0).coerceAtLeast(0),
            lastMessagePreview = str("lastMessagePreview"),
            actionByName = str("actionByName"),
            actionById = str("actionById"),
            createdAt = lng("createdAt", 0L),
            updatedAt = lng("updatedAt", 0L),
            resolvedAt = lng("resolvedAt", 0L)
        )
    }

    private fun DataSnapshot.toSupportChatMessage(): SupportChatMessage? {
        if (!exists()) return null
        val txt = str("text").trim()
        val img = str("imageBase64").trim()
        if (txt.isBlank() && img.isBlank()) return null
        return SupportChatMessage(
            id = key.orEmpty(),
            senderUid = str("senderUid"),
            senderRole = str("senderRole", "user"),
            senderName = str("senderName"),
            text = txt,
            imageBase64 = img,
            createdAt = lng("createdAt", 0L)
        )
    }

    private suspend fun allocateNextTicketNumber(): String {
        val counterRef = rtdb.getReference("appConfig").child("ticketCounter")
        return runCatching {
            withTimeout(8_000L) {
                suspendCancellableCoroutine<Long> { cont ->
                    counterRef.runTransaction(object : Transaction.Handler {
                        override fun doTransaction(currentData: MutableData): Transaction.Result {
                            val current = when (val v = currentData.value) {
                                is Long -> v
                                is Int -> v.toLong()
                                is Double -> v.toLong()
                                else -> 1000L
                            }
                            currentData.value = maxOf(current, 1000L) + 1L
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
                            } else {
                                val nextVal = currentData?.getValue(Long::class.java)
                                    ?: (1001L..9999L).random()
                                cont.resume(nextVal)
                            }
                        }
                    })
                }
            }
        }.getOrElse { (1001L..9999L).random() }.let { num -> "#TKT-$num" }
    }

    /**
     * Checks if this user/captain already has an open ticket for the selected rideId.
     */
    suspend fun findExistingOpenComplaint(rideId: String, reporterUid: String): SupportComplaint? {
        if (rideId.isBlank() || reporterUid.isBlank()) return null
        val snap = fetchOnce(complaintsRef)
        return snap.children.mapNotNull { it.toSupportComplaint() }.firstOrNull {
            it.isOpen && it.rideId == rideId && it.reporterUid == reporterUid
        }
    }

    /**
     * Creates a new ride complaint or general suspension support ticket with a complete
     * Ride, User, and Captain snapshot. Enforces duplicate open-ticket prevention per rideId.
     */
    suspend fun createComplaint(
        reporterRole: String,
        reporterUser: SawariUser? = null,
        reporterCaptain: SawariCaptain? = null,
        ride: SawariRide? = null,
        reason: String,
        description: String,
        proofImageBase64: String = ""
    ): Result<CreateComplaintResult> {
        return try {
            val isCaptainReporter = reporterRole.equals("captain", ignoreCase = true)
            val cleanRole = if (isCaptainReporter) "captain" else "user"
            val reporterUid = if (isCaptainReporter) {
                reporterCaptain?.userId.orEmpty()
            } else {
                reporterUser?.userId.orEmpty()
            }
            require(reporterUid.isNotBlank()) { "Account session missing. Please log in again." }
            val cleanReason = reason.trim().take(120)
            require(cleanReason.isNotEmpty()) { "Please select a complaint reason." }
            val cleanDesc = description.trim().take(600)
            require(cleanDesc.isNotEmpty()) { "Please describe your issue briefly." }

            val effectiveRideId = ride?.id?.trim().orEmpty()

            // Duplicate Complaint Prevention: if an open ticket already exists for this ride & reporter, return it directly
            if (effectiveRideId.isNotBlank()) {
                val existing = findExistingOpenComplaint(effectiveRideId, reporterUid)
                if (existing != null) {
                    return Result.success(CreateComplaintResult.ExistingOpenTicket(existing))
                }
            } else {
                // For general suspension appeal / account support without a ride, reuse open ACCOUNT_SUPPORT ticket if any
                val existingSupport = findExistingOpenComplaint("ACCOUNT_SUPPORT", reporterUid)
                if (existingSupport != null) {
                    return Result.success(CreateComplaintResult.ExistingOpenTicket(existingSupport))
                }
            }

            // Enrich User & Captain snapshots from Firebase if ride has IDs
            val userUid = ride?.passengerUid?.ifBlank { reporterUser?.userId.orEmpty() }
                ?: reporterUser?.userId.orEmpty()
            val captainUid = ride?.captainUid?.ifBlank { reporterCaptain?.userId.orEmpty() }
                ?: reporterCaptain?.userId.orEmpty()

            var userName = ride?.passengerName?.ifBlank { reporterUser?.name.orEmpty() }
                ?: reporterUser?.name.orEmpty()
            var userPhone = ride?.passengerPhone?.ifBlank { reporterUser?.phone.orEmpty() }
                ?: reporterUser?.phone.orEmpty()

            var captainName = ride?.captainName?.ifBlank { reporterCaptain?.name.orEmpty() }
                ?: reporterCaptain?.name.orEmpty()
            var captainPhone = ride?.captainPhone?.ifBlank { reporterCaptain?.phone.orEmpty() }
                ?: reporterCaptain?.phone.orEmpty()
            var vehicleNumber = ride?.captainVehicleNumber?.ifBlank { reporterCaptain?.vehicleNumber.orEmpty() }
                ?: reporterCaptain?.vehicleNumber.orEmpty()
            var vehicleModel = ride?.vehicleType?.let { VehicleType.fromRaw(it).displayName }
                ?: reporterCaptain?.vehicleType?.let { VehicleType.fromRaw(it).displayName }.orEmpty()

            if (userUid.isNotBlank() && (userName.isBlank() || userPhone.isBlank())) {
                runCatching { fetchOnce(rtdb.getReference("users").child(userUid)) }.getOrNull()?.let { uSnap ->
                    if (uSnap.exists()) {
                        if (userName.isBlank()) userName = uSnap.str("name")
                        if (userPhone.isBlank()) userPhone = uSnap.str("phone").ifBlank { userUid }
                    }
                }
            }
            if (captainUid.isNotBlank() && (captainName.isBlank() || captainPhone.isBlank() || vehicleNumber.isBlank())) {
                runCatching { fetchOnce(rtdb.getReference("captains").child(captainUid)) }.getOrNull()?.let { cSnap ->
                    if (cSnap.exists()) {
                        if (captainName.isBlank()) captainName = cSnap.str("name")
                        if (captainPhone.isBlank()) captainPhone = cSnap.str("phone").ifBlank { captainUid }
                        if (vehicleNumber.isBlank()) vehicleNumber = cSnap.str("vehicleNumber")
                        if (vehicleModel.isBlank()) vehicleModel = VehicleType.fromRaw(cSnap.str("vehicleType")).displayName
                    }
                }
            }

            val accusedUid = if (isCaptainReporter) userUid else captainUid
            val ticketNumber = allocateNextTicketNumber()
            val complaintRef = complaintsRef.push()
            val complaintId = complaintRef.key ?: "cmp_${System.currentTimeMillis()}"
            val nowMillis = System.currentTimeMillis()
            val rideIdValue = effectiveRideId.ifBlank { "ACCOUNT_SUPPORT" }

            val initialChatChannel = if (isCaptainReporter) "captainChat" else "userChat"
            val initialMsgKey = complaintRef.child(initialChatChannel).push().key ?: "msg_init_$nowMillis"
            val reporterDisplayName = if (isCaptainReporter) captainName.ifBlank { "Captain" } else userName.ifBlank { "User" }

            val complaintPayload = mapOf(
                "ticketNumber" to ticketNumber,
                "status" to "open",
                "closingNote" to "",
                "rideId" to rideIdValue,
                "rideDate" to (ride?.createdAt ?: nowMillis),
                "pickupAddress" to (ride?.pickupAddress ?: "Account Support / General Inquiry"),
                "dropAddress" to (ride?.dropAddress ?: ""),
                "totalFare" to (ride?.totalRideFareInr ?: 0L),
                "finalPaidFare" to (ride?.fareInr ?: 0L),
                "promoCodeUsed" to (ride?.promoCode ?: ""),
                "paymentMethod" to (ride?.paymentMethod ?: ""),
                "captainUid" to captainUid,
                "captainName" to captainName,
                "captainPhone" to captainPhone,
                "vehicleNumber" to vehicleNumber,
                "vehicleModel" to vehicleModel,
                "userUid" to userUid,
                "userName" to userName,
                "userPhone" to userPhone,
                "reporterUid" to reporterUid,
                "reporterRole" to cleanRole,
                "accusedUid" to accusedUid,
                "reason" to cleanReason,
                "description" to cleanDesc,
                "proofImageBase64" to proofImageBase64,
                "unreadForUser" to 0,
                "unreadForCaptain" to 0,
                "unreadForAdminFromUser" to if (!isCaptainReporter) 1 else 0,
                "unreadForAdminFromCaptain" to if (isCaptainReporter) 1 else 0,
                "lastMessagePreview" to "$cleanReason: $cleanDesc".take(120),
                "createdAt" to nowMillis,
                "updatedAt" to nowMillis,
                "resolvedAt" to 0L
            )

            val initialChatPayload = mapOf(
                "senderUid" to reporterUid,
                "senderRole" to cleanRole,
                "senderName" to reporterDisplayName.take(60),
                "text" to "[$cleanReason] $cleanDesc",
                "imageBase64" to proofImageBase64,
                "createdAt" to nowMillis
            )

            val complaintNode = buildInitialComplaintNode(
                complaintPayload = complaintPayload,
                initialChatChannel = initialChatChannel,
                initialMsgKey = initialMsgKey,
                initialChatPayload = initialChatPayload
            )

            withTimeout(15_000L) {
                complaintsRef.child(complaintId).setValue(complaintNode).await()
            }

            val created = SupportComplaint(
                id = complaintId,
                ticketNumber = ticketNumber,
                status = "open",
                rideId = rideIdValue,
                rideDate = ride?.createdAt ?: nowMillis,
                pickupAddress = ride?.pickupAddress ?: "Account Support / General Inquiry",
                dropAddress = ride?.dropAddress ?: "",
                totalFare = ride?.totalRideFareInr ?: 0L,
                finalPaidFare = ride?.fareInr ?: 0L,
                promoCodeUsed = ride?.promoCode ?: "",
                paymentMethod = ride?.paymentMethod ?: "",
                captainUid = captainUid,
                captainName = captainName,
                captainPhone = captainPhone,
                vehicleNumber = vehicleNumber,
                vehicleModel = vehicleModel,
                userUid = userUid,
                userName = userName,
                userPhone = userPhone,
                reporterUid = reporterUid,
                reporterRole = cleanRole,
                accusedUid = accusedUid,
                reason = cleanReason,
                description = cleanDesc,
                proofImageBase64 = proofImageBase64,
                unreadForAdminFromUser = if (!isCaptainReporter) 1 else 0,
                unreadForAdminFromCaptain = if (isCaptainReporter) 1 else 0,
                lastMessagePreview = "$cleanReason: $cleanDesc".take(120),
                createdAt = nowMillis,
                updatedAt = nowMillis
            )
            Result.success(CreateComplaintResult.Created(created))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeUserComplaints(userUid: String): Flow<List<SupportComplaint>> =
        observeNode(complaintsRef) { snap ->
            snap.children.mapNotNull { it.toSupportComplaint() }
                .filter { it.userUid == userUid || it.reporterUid == userUid }
                .sortedWith(
                    compareBy<SupportComplaint> { if (it.isOpen) 0 else 1 }
                        .thenByDescending { it.unreadForUser }
                        .thenByDescending { it.updatedAt }
                )
        }

    fun observeCaptainComplaints(captainUid: String): Flow<List<SupportComplaint>> =
        observeNode(complaintsRef) { snap ->
            snap.children.mapNotNull { it.toSupportComplaint() }
                .filter { it.captainUid == captainUid || it.reporterUid == captainUid }
                .sortedWith(
                    compareBy<SupportComplaint> { if (it.isOpen) 0 else 1 }
                        .thenByDescending { it.unreadForCaptain }
                        .thenByDescending { it.updatedAt }
                )
        }

    fun observeTicketChat(complaintId: String, channel: String): Flow<List<SupportChatMessage>> {
        val safeChannel = if (channel == "captainChat") "captainChat" else "userChat"
        return observeNode(complaintsRef.child(complaintId).child(safeChannel)) { snap ->
            snap.children.mapNotNull { it.toSupportChatMessage() }
                .sortedBy { it.createdAt }
        }
    }

    suspend fun sendTicketMessage(
        complaintId: String,
        channel: String, // "userChat" or "captainChat"
        senderUid: String,
        senderRole: String, // "user", "captain", or "admin"
        senderName: String,
        text: String,
        imageBase64: String = ""
    ): Result<Unit> {
        return try {
            val cleanText = text.trim().take(500)
            val cleanImg = imageBase64.trim()
            require(complaintId.isNotBlank()) { "Ticket ID missing." }
            require(cleanText.isNotEmpty() || cleanImg.isNotEmpty()) { "Enter a message or attach an image." }

            val safeChannel = if (channel == "captainChat") "captainChat" else "userChat"
            val msgKey = complaintsRef.child(complaintId).child(safeChannel).push().key
                ?: "msg_${System.currentTimeMillis()}"
            val nowMillis = System.currentTimeMillis()
            val preview = cleanText.ifBlank { "[Photo Attachment]" }.take(120)

            val updates = mutableMapOf<String, Any?>(
                "supportComplaints/$complaintId/$safeChannel/$msgKey" to mapOf(
                    "senderUid" to senderUid,
                    "senderRole" to senderRole.lowercase(),
                    "senderName" to senderName.trim().take(60),
                    "text" to cleanText,
                    "imageBase64" to cleanImg,
                    "createdAt" to nowMillis
                ),
                "supportComplaints/$complaintId/lastMessagePreview" to preview,
                "supportComplaints/$complaintId/updatedAt" to nowMillis
            )

            when (senderRole.lowercase()) {
                "admin" -> {
                    if (safeChannel == "userChat") {
                        updates["supportComplaints/$complaintId/unreadForUser"] = ServerValue.increment(1L)
                        updates["supportComplaints/$complaintId/unreadForAdminFromUser"] = 0
                    } else {
                        updates["supportComplaints/$complaintId/unreadForCaptain"] = ServerValue.increment(1L)
                        updates["supportComplaints/$complaintId/unreadForAdminFromCaptain"] = 0
                    }
                }
                "user" -> {
                    updates["supportComplaints/$complaintId/unreadForAdminFromUser"] = ServerValue.increment(1L)
                    updates["supportComplaints/$complaintId/unreadForUser"] = 0
                }
                "captain" -> {
                    updates["supportComplaints/$complaintId/unreadForAdminFromCaptain"] = ServerValue.increment(1L)
                    updates["supportComplaints/$complaintId/unreadForCaptain"] = 0
                }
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

    suspend fun markChatRead(complaintId: String, readerRole: String, channel: String): Result<Unit> {
        return try {
            if (complaintId.isBlank()) return Result.success(Unit)
            val field = when (readerRole.lowercase()) {
                "user" -> "unreadForUser"
                "captain" -> "unreadForCaptain"
                "admin" -> if (channel == "captainChat") "unreadForAdminFromCaptain" else "unreadForAdminFromUser"
                else -> return Result.success(Unit)
            }
            complaintsRef.child(complaintId).child(field).setValue(0).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        internal fun buildInitialComplaintNode(
            complaintPayload: Map<String, Any?>,
            initialChatChannel: String,
            initialMsgKey: String,
            initialChatPayload: Map<String, Any?>
        ): Map<String, Any?> = complaintPayload + mapOf(
            initialChatChannel to mapOf(initialMsgKey to initialChatPayload)
        )
    }
}
