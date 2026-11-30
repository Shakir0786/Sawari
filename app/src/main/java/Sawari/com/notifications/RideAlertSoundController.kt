package Sawari.com.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import Sawari.com.model.INCOMING_RIDE_ALERT_TIMEOUT_SECONDS

/**
 * Thread-safe singleton controller for Captain-side loud incoming ride alert ringtone and vibration.
 *
 * Uses [AudioAttributes.USAGE_ALARM] so incoming ride alerts are loud and audible outdoors even when
 * media volume is low, and enforces a strict automatic safety watchdog timeout so the ringtone can
 * NEVER get stuck playing in the background.
 */
object RideAlertSoundController {
    private const val TAG = "RideAlertSoundCtrl"
    private const val WATCHDOG_TIMEOUT_MS = (INCOMING_RIDE_ALERT_TIMEOUT_SECONDS + 2) * 1000L

    private val lock = Any()
    private val mainHandler = Handler(Looper.getMainLooper())

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var activeDispatchId: String? = null
    private var watchdogRunnable: Runnable? = null

    /**
     * Starts a continuous loud looping ringtone + continuous vibration for [dispatchId].
     * If already ringing for the exact same [dispatchId], does not restart to prevent audio glitches.
     */
    fun startAlert(context: Context, dispatchId: String) {
        val appContext = context.applicationContext
        synchronized(lock) {
            if (activeDispatchId == dispatchId && mediaPlayer?.isPlaying == true) {
                return
            }
            stopLocked(appContext, cancelNotification = false)
            activeDispatchId = dispatchId

            startLoopingRingtoneLocked(appContext)
            startContinuousVibrationLocked(appContext)

            // Strict watchdog safeguard: guarantee sound/vibration cannot play beyond timeout
            val watchdog = Runnable {
                Log.w(TAG, "Watchdog auto-stopping ride alert for $dispatchId")
                stopAlert(appContext, expectedDispatchId = dispatchId)
            }
            watchdogRunnable = watchdog
            mainHandler.postDelayed(watchdog, WATCHDOG_TIMEOUT_MS)
        }
    }

    /**
     * Immediately stops the ringtone, stops vibration, cancels the watchdog, and dismisses the
     * incoming ride notification. Safe to call repeatedly from any thread or lifecycle callback.
     */
    fun stopAlert(context: Context? = null, expectedDispatchId: String? = null) {
        synchronized(lock) {
            if (expectedDispatchId != null && activeDispatchId != null && activeDispatchId != expectedDispatchId) {
                return
            }
            stopLocked(context?.applicationContext, cancelNotification = true)
        }
    }

    fun isRingingFor(dispatchId: String): Boolean = synchronized(lock) {
        activeDispatchId == dispatchId && mediaPlayer != null
    }

    fun currentDispatchId(): String? = synchronized(lock) { activeDispatchId }

    private fun startLoopingRingtoneLocked(appContext: Context) {
        val candidateUris: List<Uri> = listOfNotNull(
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
            RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        )

        for (uri in candidateUris) {
            try {
                val player = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(appContext, uri)
                    isLooping = true
                    setVolume(1.0f, 1.0f)
                    setOnErrorListener { mp, _, _ ->
                        runCatching { mp.release() }
                        true
                    }
                    prepare()
                    start()
                }
                mediaPlayer = player
                return
            } catch (e: Exception) {
                Log.w(TAG, "Failed to start alert ringtone for uri=$uri", e)
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun startContinuousVibrationLocked(appContext: Context) {
        try {
            val vib = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator = vib
            if (vib != null && vib.hasVibrator()) {
                val pattern = longArrayOf(0L, 700L, 350L, 700L, 350L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val effect = VibrationEffect.createWaveform(pattern, 0)
                    vib.vibrate(effect)
                } else {
                    vib.vibrate(pattern, 0)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to start continuous vibration", e)
        }
    }

    private fun stopLocked(appContext: Context?, cancelNotification: Boolean) {
        watchdogRunnable?.let { mainHandler.removeCallbacks(it) }
        watchdogRunnable = null

        mediaPlayer?.let { mp ->
            runCatching {
                if (mp.isPlaying) mp.stop()
            }
            runCatching { mp.reset() }
            runCatching { mp.release() }
        }
        mediaPlayer = null

        vibrator?.let { vib ->
            runCatching { vib.cancel() }
        }
        vibrator = null
        activeDispatchId = null

        if (cancelNotification && appContext != null) {
            SawariNotificationHelper.cancelIncomingRideNotification(appContext)
        }
    }
}
