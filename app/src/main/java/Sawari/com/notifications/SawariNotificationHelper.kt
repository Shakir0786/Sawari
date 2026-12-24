package Sawari.com.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import Sawari.com.MainActivity
import Sawari.com.R
import Sawari.com.model.DispatchRequest
import Sawari.com.model.INCOMING_RIDE_ALERT_TIMEOUT_SECONDS
import Sawari.com.model.NOTIFICATION_CHANNEL_GENERAL
import Sawari.com.model.NOTIFICATION_CHANNEL_OTP
import Sawari.com.model.NOTIFICATION_CHANNEL_RIDE_ALERTS

/**
 * Centralized Android Notification Channel manager & dispatcher for Sawari.
 *
 * Manages three dedicated channels:
 * 1. [NOTIFICATION_CHANNEL_GENERAL] (`sawari_general_updates`) — standard importance for ride/KYC updates.
 * 2. [NOTIFICATION_CHANNEL_OTP] (`sawari_otp_alerts`) — `IMPORTANCE_HIGH` heads-up channel for Ride/Parcel OTP alerts.
 * 3. [NOTIFICATION_CHANNEL_RIDE_ALERTS] (`sawari_ride_alerts`) — `IMPORTANCE_HIGH` with loud sound,
 *    vibration, and lock-screen visibility (`VISIBILITY_PUBLIC`) for Captain incoming ride requests.
 */
object SawariNotificationHelper {
    private const val TAG = "SawariNotifHelper"

    const val NOTIFICATION_ID_INCOMING_RIDE = 9001
    private const val BASE_GENERAL_NOTIFICATION_ID = 4000
    private const val BASE_OTP_NOTIFICATION_ID = 6000

    const val EXTRA_RIDE_ALERT_ACTION = "sawari_ride_alert_action"
    const val EXTRA_DISPATCH_ID = "sawari_dispatch_id"
    const val ACTION_ACCEPT_RIDE = "ACCEPT_RIDE"
    const val ACTION_REJECT_RIDE = "REJECT_RIDE"

    fun ensureChannelsCreated(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = runCatching {
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        }.getOrNull() ?: return

        runCatching {
            val generalChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_GENERAL,
                "Sawari Ride & Account Updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Ride accepted, Captain arrival, ride started/completed, cancellations, and KYC updates."
                enableVibration(true)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(generalChannel)
        }.onFailure { err ->
            Log.w(TAG, "Failed to create general notification channel", err)
        }

        runCatching {
            val defaultNotifSoundUri = runCatching {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }.getOrNull()
            val notifAudioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val otpChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_OTP,
                "Sawari Ride & Parcel OTP Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority heads-up OTP notifications when a Captain accepts your ride or parcel."
                enableLights(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 250L, 120L, 250L)
                if (defaultNotifSoundUri != null) {
                    setSound(defaultNotifSoundUri, notifAudioAttributes)
                }
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(otpChannel)
        }.onFailure { err ->
            Log.w(TAG, "Failed to create OTP notification channel; trying minimal fallback", err)
            runCatching {
                manager.createNotificationChannel(
                    NotificationChannel(
                        NOTIFICATION_CHANNEL_OTP,
                        "Sawari Ride & Parcel OTP Alerts",
                        NotificationManager.IMPORTANCE_HIGH
                    )
                )
            }
        }

        runCatching {
            val alertSoundUri = runCatching {
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            }.getOrNull()

            val alarmAudioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val rideAlertChannel = NotificationChannel(
                NOTIFICATION_CHANNEL_RIDE_ALERTS,
                "Captain Incoming Ride Alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Urgent full-screen incoming ride requests with loud ringtone and vibration for online Captains."
                enableLights(true)
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 700L, 350L, 700L, 350L)
                if (alertSoundUri != null) {
                    setSound(alertSoundUri, alarmAudioAttributes)
                }
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                runCatching { setBypassDnd(true) }
            }
            manager.createNotificationChannel(rideAlertChannel)
        }.onFailure { err ->
            Log.w(TAG, "Failed to create ride alert notification channel; trying minimal fallback", err)
            runCatching {
                manager.createNotificationChannel(
                    NotificationChannel(
                        NOTIFICATION_CHANNEL_RIDE_ALERTS,
                        "Captain Incoming Ride Alerts",
                        NotificationManager.IMPORTANCE_HIGH
                    )
                )
            }
        }
    }

    fun hasPostNotificationsPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun canUseFullScreenIntent(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return true
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
        return manager.canUseFullScreenIntent()
    }

    fun openFullScreenIntentSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(intent) }.onFailure {
                openAppNotificationSettings(context)
            }
        } else {
            openAppNotificationSettings(context)
        }
    }

    fun openAppNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Posts a standard-priority notification on [NOTIFICATION_CHANNEL_GENERAL].
     */
    fun showGeneralNotification(
        context: Context,
        title: String,
        body: String,
        notificationKey: String = System.currentTimeMillis().toString()
    ) {
        val appContext = context.applicationContext
        ensureChannelsCreated(appContext)
        if (!hasPostNotificationsPermission(appContext)) return

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationKey.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, NOTIFICATION_CHANNEL_GENERAL)
            .setSmallIcon(R.drawable.ic_sawari_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        val notifId = BASE_GENERAL_NOTIFICATION_ID + (notificationKey.hashCode() and 0x0FFF)
        try {
            NotificationManagerCompat.from(appContext).notify(notifId, notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS permission denied while posting general notification", se)
        }
    }

    /**
     * Posts a high-priority heads-up notification on [NOTIFICATION_CHANNEL_OTP] so passengers can
     * immediately view their 4-digit Ride/Parcel OTP directly from the notification drawer.
     */
    fun showHighPriorityOtpNotification(
        context: Context,
        title: String,
        body: String,
        notificationKey: String = System.currentTimeMillis().toString()
    ) {
        val appContext = context.applicationContext
        ensureChannelsCreated(appContext)
        if (!hasPostNotificationsPermission(appContext)) return

        val openAppIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationKey.hashCode(),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(appContext, NOTIFICATION_CHANNEL_OTP)
            .setSmallIcon(R.drawable.ic_sawari_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        val notifId = BASE_OTP_NOTIFICATION_ID + (notificationKey.hashCode() and 0x0FFF)
        try {
            NotificationManagerCompat.from(appContext).notify(notifId, notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS permission denied while posting high-priority OTP notification", se)
        }
    }

    /**
     * Posts an `IMPORTANCE_HIGH` full-screen incoming ride notification on [NOTIFICATION_CHANNEL_RIDE_ALERTS]
     * with `setFullScreenIntent` pointing to [IncomingRideAlertActivity], waking up the screen and
     * showing over the lock screen for online Captains.
     */
    fun showIncomingRideFullScreenNotification(
        context: Context,
        dispatchId: String,
        pickupAddress: String,
        dropAddress: String,
        vehicleType: String,
        distanceKm: Double,
        totalFareInr: Long,
        discountInr: Long,
        promoCode: String,
        walletPaidAmount: Long,
        cashToPayInr: Long,
        passengerName: String = "Sawari Passenger",
        platformFeeInr: Long = 0L,
        captainEarningInr: Long = (totalFareInr - platformFeeInr).coerceAtLeast(0L),
        extraTipInr: Long = 0L
    ) {
        val appContext = context.applicationContext
        ensureChannelsCreated(appContext)

        val fullScreenIntent = IncomingRideAlertActivity.createIntent(
            context = appContext,
            dispatchId = dispatchId,
            pickupAddress = pickupAddress,
            dropAddress = dropAddress,
            vehicleType = vehicleType,
            distanceKm = distanceKm,
            totalFareInr = totalFareInr,
            discountInr = discountInr,
            promoCode = promoCode,
            walletPaidAmount = walletPaidAmount,
            cashToPayInr = cashToPayInr,
            passengerName = passengerName,
            platformFeeInr = platformFeeInr,
            captainEarningInr = captainEarningInr,
            extraTipInr = extraTipInr
        )

        val fullScreenPendingIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID_INCOMING_RIDE,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val acceptIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_RIDE_ALERT_ACTION, ACTION_ACCEPT_RIDE)
            putExtra(EXTRA_DISPATCH_ID, dispatchId)
        }
        val acceptPendingIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID_INCOMING_RIDE + 1,
            acceptIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val rejectIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_RIDE_ALERT_ACTION, ACTION_REJECT_RIDE)
            putExtra(EXTRA_DISPATCH_ID, dispatchId)
        }
        val rejectPendingIntent = PendingIntent.getActivity(
            appContext,
            NOTIFICATION_ID_INCOMING_RIDE + 2,
            rejectIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!hasPostNotificationsPermission(appContext)) return

        val extraBadge = if (extraTipInr > 0L) " (+₹$extraTipInr Extra)" else ""
        val title = "New Sawari Ride • Your Earning ₹$captainEarningInr$extraBadge"
        val body = "Pickup: $pickupAddress → Drop: $dropAddress (Total to Collect ₹$cashToPayInr)"

        val builder = NotificationCompat.Builder(appContext, NOTIFICATION_CHANNEL_RIDE_ALERTS)
            .setSmallIcon(R.drawable.ic_sawari_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setTimeoutAfter(INCOMING_RIDE_ALERT_TIMEOUT_SECONDS * 1000L)
            .setContentIntent(fullScreenPendingIntent)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .addAction(0, "Accept", acceptPendingIntent)
            .addAction(0, "Reject", rejectPendingIntent)

        val notification = builder.build().apply {
            flags = flags or Notification.FLAG_INSISTENT
        }

        try {
            NotificationManagerCompat.from(appContext).notify(NOTIFICATION_ID_INCOMING_RIDE, notification)
        } catch (se: SecurityException) {
            Log.w(TAG, "POST_NOTIFICATIONS permission denied while posting ride alert", se)
        }
    }

    fun showIncomingRideFullScreenNotification(
        context: Context,
        request: DispatchRequest,
        cleanPickup: String,
        cleanDrop: String
    ) {
        showIncomingRideFullScreenNotification(
            context = context,
            dispatchId = request.id,
            pickupAddress = cleanPickup,
            dropAddress = cleanDrop,
            vehicleType = request.vehicleType,
            distanceKm = request.distanceKm,
            totalFareInr = request.totalRideFareInr,
            discountInr = request.discountInr,
            promoCode = request.promoCode,
            walletPaidAmount = request.walletPaidAmount,
            cashToPayInr = request.effectiveCashToPayInr,
            passengerName = request.passengerName.ifBlank { "Sawari Passenger" },
            platformFeeInr = request.platformFeeInr,
            captainEarningInr = request.effectiveCaptainEarningInr,
            extraTipInr = request.extraTipInr
        )
    }

    fun cancelIncomingRideNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context.applicationContext)
                .cancel(NOTIFICATION_ID_INCOMING_RIDE)
        }
    }
}
