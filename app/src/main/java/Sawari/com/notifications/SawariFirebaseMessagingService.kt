package Sawari.com.notifications

import android.content.Context
import android.util.Log
import Sawari.com.model.NOTIFICATION_CHANNEL_OTP
import Sawari.com.model.PARCEL_OTP_NOTIFICATION_TITLE
import Sawari.com.model.RIDE_OTP_NOTIFICATION_TITLE
import Sawari.com.model.formatParcelOtpNotificationBody
import Sawari.com.model.formatRideOtpNotificationBody
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ServerValue
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Firebase Cloud Messaging (FCM) service for Sawari.
 *
 * - Persists refreshed FCM tokens into Firebase Realtime Database (`users/{uid}/fcmToken` and/or
 *   `captains/{uid}/fcmToken`) whenever an active Passenger or Captain session exists.
 * - Routes incoming FCM data/notification payloads:
 *   * `incoming_ride` (Captain side): triggers loud looping ringtone + vibration + `IMPORTANCE_HIGH`
 *     full-screen incoming ride alert notification (`sawari_ride_alerts`) that wakes the screen.
 *   * `ride_otp` / `parcel_otp` / `ride_accepted` / `parcel_accepted`: posts an `IMPORTANCE_HIGH`
 *     heads-up OTP notification on `sawari_otp_alerts` so the user can view the 4-digit OTP directly
 *     in the notification drawer without any SMS charges.
 *   * `ride_cancelled`: immediately stops any active incoming ride ringtone/notification and posts
 *     a standard cancellation alert.
 *   * All other ride & KYC events: posts standard notifications on `sawari_general_updates`.
 */
class SawariFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        if (token.isBlank()) return
        Log.d(TAG, "Refreshed FCM token received")
        persistTokenToActiveSessions(applicationContext, token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        val appContext = applicationContext
        SawariNotificationHelper.ensureChannelsCreated(appContext)

        val data = remoteMessage.data
        val eventType = data["type"].orEmpty().lowercase()
        val title = data["title"].orEmpty().ifBlank { remoteMessage.notification?.title.orEmpty() }
        val body = data["body"].orEmpty().ifBlank { remoteMessage.notification?.body.orEmpty() }
        val otp = data["otp"].orEmpty().trim()
        val channelId = data["channelId"].orEmpty()

        when {
            eventType == "incoming_ride" || eventType == "new_ride_request" -> {
                val dispatchId = data["dispatchId"].orEmpty().ifBlank { "fcm_${System.currentTimeMillis()}" }
                val pickup = data["pickupAddress"].orEmpty().ifBlank { "Bijnor Pickup" }
                val drop = data["dropAddress"].orEmpty().ifBlank { "Bijnor Drop" }
                val vehicleType = data["vehicleType"].orEmpty().ifBlank { "BIKE" }
                val distanceKm = data["distanceKm"]?.toDoubleOrNull() ?: 0.0
                val totalFareInr = data["totalFareInr"]?.toLongOrNull()
                    ?: data["fareInr"]?.toLongOrNull() ?: 0L
                val platformFeeInr = data["platformFeeInr"]?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
                val captainEarningInr = data["captainEarningInr"]?.toLongOrNull()
                    ?: (totalFareInr - platformFeeInr).coerceAtLeast(0L)
                val discountInr = data["discountInr"]?.toLongOrNull() ?: 0L
                val promoCode = data["promoCode"].orEmpty()
                val walletPaidAmount = data["walletPaidAmount"]?.toLongOrNull() ?: 0L
                val cashToPayInr = data["cashToPayInr"]?.toLongOrNull()
                    ?: (totalFareInr - discountInr - walletPaidAmount).coerceAtLeast(0L)
                val passengerName = data["passengerName"].orEmpty().ifBlank { "Sawari Passenger" }

                RideAlertSoundController.startAlert(appContext, dispatchId)
                SawariNotificationHelper.showIncomingRideFullScreenNotification(
                    context = appContext,
                    dispatchId = dispatchId,
                    pickupAddress = pickup,
                    dropAddress = drop,
                    vehicleType = vehicleType,
                    distanceKm = distanceKm,
                    totalFareInr = totalFareInr,
                    discountInr = discountInr,
                    promoCode = promoCode,
                    walletPaidAmount = walletPaidAmount,
                    cashToPayInr = cashToPayInr,
                    passengerName = passengerName,
                    platformFeeInr = platformFeeInr,
                    captainEarningInr = captainEarningInr
                )
            }

            eventType == "ride_cancelled" || eventType == "dispatch_cancelled" -> {
                val dispatchId = data["dispatchId"].orEmpty().ifBlank { null }
                RideAlertSoundController.stopAlert(appContext, expectedDispatchId = dispatchId)
                SawariNotificationHelper.cancelIncomingRideNotification(appContext)
                SawariNotificationHelper.showGeneralNotification(
                    context = appContext,
                    title = title.ifBlank { "Ride Cancelled" },
                    body = body.ifBlank { "The ride request was cancelled." },
                    notificationKey = "cancel_${data["rideId"].orEmpty().ifBlank { dispatchId ?: System.currentTimeMillis() }}"
                )
            }

            eventType == "ride_otp" ||
                eventType == "parcel_otp" ||
                eventType == "ride_accepted" ||
                eventType == "parcel_accepted" ||
                channelId == NOTIFICATION_CHANNEL_OTP ||
                otp.length == 4 -> {
                val isParcel = eventType.contains("parcel") || data["orderId"].orEmpty().isNotBlank()
                val resolvedTitle = title.ifBlank {
                    if (isParcel) PARCEL_OTP_NOTIFICATION_TITLE else RIDE_OTP_NOTIFICATION_TITLE
                }
                val resolvedBody = body.ifBlank {
                    when {
                        otp.isNotBlank() && isParcel -> formatParcelOtpNotificationBody(otp)
                        otp.isNotBlank() -> formatRideOtpNotificationBody(otp)
                        isParcel -> "Captain ne aapka parcel accept kar liya hai. OTP screen par dekhein."
                        else -> "Captain ne aapki ride accept kar li hai. OTP screen par dekhein."
                    }
                }
                val keySuffix = data["rideId"].orEmpty()
                    .ifBlank { data["orderId"].orEmpty() }
                    .ifBlank { System.currentTimeMillis().toString() }
                SawariNotificationHelper.showHighPriorityOtpNotification(
                    context = appContext,
                    title = resolvedTitle,
                    body = resolvedBody,
                    notificationKey = "otp_${eventType}_$keySuffix"
                )
            }

            else -> {
                val resolvedTitle = title.ifBlank {
                    when (eventType) {
                        "captain_arrived" -> "Captain Arrived at Pickup"
                        "ride_started" -> "Your Sawari Ride Started"
                        "ride_completed" -> "Ride Completed"
                        "parcel_picked_up" -> "Parcel Picked Up • In Progress"
                        "parcel_delivered" -> "Parcel Delivered"
                        "kyc_approved" -> "Captain KYC Approved!"
                        "kyc_rejected" -> "Captain KYC Update Required"
                        else -> "Sawari Update"
                    }
                }
                val resolvedBody = body.ifBlank { "Open Sawari to view the latest ride details." }
                SawariNotificationHelper.showGeneralNotification(
                    context = appContext,
                    title = resolvedTitle,
                    body = resolvedBody,
                    notificationKey = "${eventType}_${data["rideId"].orEmpty().ifBlank { data["orderId"].orEmpty() }.ifBlank { System.currentTimeMillis() }}"
                )
            }
        }
    }

    companion object {
        private const val TAG = "SawariFCMService"
        private const val SAWARI_RTDB_URL = "https://sawari-d41ac-default-rtdb.firebaseio.com"
        private const val SESSION_PREFS_NAME = "sawari_session_prefs"
        private const val PREF_ACTIVE_USER_UID = "active_user_uid"
        private const val PREF_ACTIVE_CAPTAIN_UID = "active_captain_uid"

        fun persistTokenToActiveSessions(context: Context, token: String) {
            if (token.isBlank()) return
            val prefs = context.applicationContext.getSharedPreferences(SESSION_PREFS_NAME, Context.MODE_PRIVATE)
            val userUid = prefs.getString(PREF_ACTIVE_USER_UID, null).orEmpty()
            val captainUid = prefs.getString(PREF_ACTIVE_CAPTAIN_UID, null).orEmpty()
            if (userUid.isBlank() && captainUid.isBlank()) return

            runCatching {
                val rtdb = FirebaseDatabase.getInstance(SAWARI_RTDB_URL)
                val updates = mutableMapOf<String, Any?>()
                if (userUid.isNotBlank()) {
                    updates["users/$userUid/fcmToken"] = token
                    updates["users/$userUid/fcmUpdatedAt"] = ServerValue.TIMESTAMP
                }
                if (captainUid.isNotBlank()) {
                    updates["captains/$captainUid/fcmToken"] = token
                    updates["captains/$captainUid/fcmUpdatedAt"] = ServerValue.TIMESTAMP
                }
                if (updates.isNotEmpty()) {
                    rtdb.reference.updateChildren(updates)
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to persist refreshed FCM token", err)
            }
        }
    }
}
