package Sawari.com.util

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdLoader
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.appopen.AppOpenAd
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdOptions
import Sawari.com.model.AdMobAudience
import Sawari.com.model.AdMobInterfaceSettings
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.concurrent.Executors

/**
 * Shared thread-safe Google Mobile Ads SDK initializer.
 *
 * Guarantees:
 * - Never initializes MobileAds until an enabled ad placement explicitly requests it.
 * - Injects the Firebase-fetched App ID into runtime ApplicationInfo metadata before initializing.
 * - Queues concurrent callbacks cleanly and re-initializes if Admin updates the App ID remotely.
 */
object SawariAdMobSdkInitializer {
    private const val TAG = "SawariAdMobInit"
    private const val ADMOB_MANIFEST_META_KEY = "com.google.android.gms.ads.APPLICATION_ID"

    private val mainHandler = Handler(Looper.getMainLooper())
    private val initExecutor = Executors.newSingleThreadExecutor()
    private val lock = Any()

    private var initializedAppId: String? = null
    private var initializingAppId: String? = null
    private val pendingReadyCallbacks = mutableListOf<() -> Unit>()
    private val pendingErrorCallbacks = mutableListOf<(String) -> Unit>()

    fun isInitializedFor(appId: String): Boolean = synchronized(lock) {
        initializedAppId == appId
    }

    fun ensureInitialized(
        appContext: Context,
        appId: String,
        onReady: () -> Unit,
        onError: ((String) -> Unit)? = null
    ) {
        val cleanAppId = appId.trim()
        if (cleanAppId.isBlank()) {
            onError?.invoke("Missing AdMob App ID")
            return
        }

        val shouldStartInit: Boolean
        synchronized(lock) {
            if (initializedAppId == cleanAppId) {
                mainHandler.post { onReady() }
                return
            }
            pendingReadyCallbacks.add(onReady)
            if (onError != null) pendingErrorCallbacks.add(onError)

            if (initializingAppId == cleanAppId) {
                shouldStartInit = false
            } else {
                initializingAppId = cleanAppId
                shouldStartInit = true
            }
        }

        if (!shouldStartInit) return

        applyRemoteAppIdMetadata(appContext, cleanAppId)

        initExecutor.execute {
            runCatching {
                purgeStaleWebViewVariationsSeed(appContext)
                MobileAds.initialize(appContext.applicationContext) {
                    val callbacks: List<() -> Unit>
                    synchronized(lock) {
                        initializedAppId = cleanAppId
                        initializingAppId = null
                        callbacks = pendingReadyCallbacks.toList()
                        pendingReadyCallbacks.clear()
                        pendingErrorCallbacks.clear()
                    }
                    Log.i(TAG, "MobileAds initialized with App ID: $cleanAppId")
                    mainHandler.post {
                        callbacks.forEach { cb -> runCatching { cb() } }
                    }
                }
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "AdMob SDK initialization failed"
                val errorCallbacks: List<(String) -> Unit>
                synchronized(lock) {
                    initializingAppId = null
                    errorCallbacks = pendingErrorCallbacks.toList()
                    pendingReadyCallbacks.clear()
                    pendingErrorCallbacks.clear()
                }
                Log.w(TAG, "MobileAds init failed: $msg")
                mainHandler.post {
                    errorCallbacks.forEach { cb -> runCatching { cb(msg) } }
                }
            }
        }
    }

    private fun purgeStaleWebViewVariationsSeed(appContext: Context) {
        runCatching {
            val dataDirPath = appContext.applicationContext.applicationInfo.dataDir
            if (dataDirPath.isNullOrBlank()) return@runCatching
            val webViewDir = File(dataDirPath, "app_webview")
            if (!webViewDir.isDirectory) return@runCatching
            listOf("variations_seed", "variations_seed_new", "variations_stamp").forEach { name ->
                val f = File(webViewDir, name)
                if (f.exists() && f.isFile) {
                    f.delete()
                }
            }
        }
    }

    private fun applyRemoteAppIdMetadata(appContext: Context, appId: String) {
        runCatching {
            val appInfo = appContext.applicationContext.applicationInfo
            val bundle = appInfo.metaData ?: Bundle().also { appInfo.metaData = it }
            bundle.putString(ADMOB_MANIFEST_META_KEY, appId)
        }.onFailure { err ->
            Log.w(TAG, "Unable to apply runtime AdMob App ID metadata: ${err.localizedMessage}")
        }
    }
}

/**
 * Role-isolated Interstitial Ad controller for ride completion (separate instance for User & Captain).
 * Strictly gated by [AdMobInterfaceSettings.canShowRideCompleteInterstitial].
 */
class SawariInterstitialAdController(
    private val appContext: Context,
    private val audience: AdMobAudience
) {
    private val tag = "SawariInterstitial_${audience.wireKey}"

    private var interstitialAd: InterstitialAd? = null
    private var loadedUnitId: String? = null
    private var inFlightUnitId: String? = null
    private var lastShownRideKey: String? = null
    private var isShowing: Boolean = false
    private var activeSettings: AdMobInterfaceSettings? = null

    private val _isReady = MutableStateFlow(false)
    val isReady: StateFlow<Boolean> = _isReady.asStateFlow()

    fun sync(settings: AdMobInterfaceSettings?) {
        activeSettings = settings
        if (settings == null || !settings.canShowRideCompleteInterstitial) {
            clear()
            return
        }
        val targetUnitId = settings.effectiveInterstitialAdUnitId
        if (loadedUnitId != null && loadedUnitId != targetUnitId) {
            clear()
        }
        if (interstitialAd != null && loadedUnitId == targetUnitId) {
            _isReady.value = true
            return
        }
        preload(settings)
    }

    private fun preload(settings: AdMobInterfaceSettings) {
        if (!settings.canShowRideCompleteInterstitial) {
            clear()
            return
        }
        val targetUnitId = settings.effectiveInterstitialAdUnitId
        if (inFlightUnitId == targetUnitId) return

        inFlightUnitId = targetUnitId
        SawariAdMobSdkInitializer.ensureInitialized(
            appContext = appContext,
            appId = settings.effectiveAppId,
            onReady = {
                val latest = activeSettings
                if (latest == null || !latest.canShowRideCompleteInterstitial) {
                    clear()
                    return@ensureInitialized
                }
                val unitIdNow = latest.effectiveInterstitialAdUnitId
                InterstitialAd.load(
                    appContext,
                    unitIdNow,
                    AdRequest.Builder().build(),
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            inFlightUnitId = null
                            val current = activeSettings
                            if (current == null || !current.canShowRideCompleteInterstitial || current.effectiveInterstitialAdUnitId != unitIdNow) {
                                interstitialAd = null
                                loadedUnitId = null
                                _isReady.value = false
                                return
                            }
                            interstitialAd = ad
                            loadedUnitId = unitIdNow
                            _isReady.value = true
                            Log.i(tag, "Interstitial preloaded for ${audience.wireKey} (unit=$unitIdNow)")
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            inFlightUnitId = null
                            interstitialAd = null
                            loadedUnitId = null
                            _isReady.value = false
                            Log.w(tag, "Interstitial failed to load (code=${loadAdError.code}): ${loadAdError.message}")
                        }
                    }
                )
            },
            onError = {
                inFlightUnitId = null
                _isReady.value = false
            }
        )
    }

    /**
     * Displays the preloaded Interstitial ad upon ride completion, deduped strictly per [rideKey].
     * Never blocks the UI if disabled or not yet loaded.
     */
    fun showOnRideCompleted(
        activity: Activity?,
        settings: AdMobInterfaceSettings?,
        rideKey: String,
        onFinished: () -> Unit = {}
    ) {
        if (rideKey.isBlank() || rideKey == lastShownRideKey) {
            onFinished()
            return
        }
        val effectiveSettings = settings ?: activeSettings
        if (effectiveSettings == null || !effectiveSettings.canShowRideCompleteInterstitial) {
            clear()
            onFinished()
            return
        }
        if (activity == null || activity.isFinishing || activity.isDestroyed || isShowing) {
            onFinished()
            return
        }
        val ad = interstitialAd
        if (ad == null || loadedUnitId != effectiveSettings.effectiveInterstitialAdUnitId) {
            // Trigger fresh load for the next ride completion without stalling the current flow
            preload(effectiveSettings)
            onFinished()
            return
        }

        lastShownRideKey = rideKey
        isShowing = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowing = false
                interstitialAd = null
                loadedUnitId = null
                _isReady.value = false
                onFinished()
                activeSettings?.let { latest ->
                    if (latest.canShowRideCompleteInterstitial) preload(latest)
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowing = false
                interstitialAd = null
                loadedUnitId = null
                _isReady.value = false
                Log.w(tag, "Interstitial failed to show: ${adError.message}")
                onFinished()
                activeSettings?.let { latest ->
                    if (latest.canShowRideCompleteInterstitial) preload(latest)
                }
            }
        }
        ad.show(activity)
    }

    fun clear() {
        interstitialAd = null
        loadedUnitId = null
        inFlightUnitId = null
        _isReady.value = false
    }
}

/**
 * Role-isolated App Open Ad controller for interface startup (separate instance for User & Captain).
 * Strictly gated by [AdMobInterfaceSettings.canShowStartupAppOpen].
 */
class SawariAppOpenAdController(
    private val appContext: Context,
    private val audience: AdMobAudience
) {
    private val tag = "SawariAppOpen_${audience.wireKey}"

    private var appOpenAd: AppOpenAd? = null
    private var loadedUnitId: String? = null
    private var loadedAtMillis: Long = 0L
    private var inFlightUnitId: String? = null
    private var isShowing: Boolean = false
    private var hasShownStartupAdForSession: Boolean = false
    private var activeSettings: AdMobInterfaceSettings? = null

    private fun isAdFresh(): Boolean {
        if (appOpenAd == null) return false
        val ageMs = System.currentTimeMillis() - loadedAtMillis
        return ageMs < FOUR_HOURS_MS
    }

    fun syncAndShowOnStartup(
        activity: Activity?,
        settings: AdMobInterfaceSettings?,
        allowShowNow: Boolean = true
    ) {
        activeSettings = settings
        if (settings == null || !settings.canShowStartupAppOpen) {
            clear()
            return
        }

        val targetUnitId = settings.effectiveAppOpenAdUnitId
        if (loadedUnitId != null && loadedUnitId != targetUnitId) {
            clear()
        }

        if (allowShowNow && !hasShownStartupAdForSession && isAdFresh() && loadedUnitId == targetUnitId) {
            presentAdIfPossible(activity, settings)
            return
        }

        if (inFlightUnitId == targetUnitId) return
        if (hasShownStartupAdForSession && isAdFresh()) return

        inFlightUnitId = targetUnitId
        SawariAdMobSdkInitializer.ensureInitialized(
            appContext = appContext,
            appId = settings.effectiveAppId,
            onReady = {
                val latest = activeSettings
                if (latest == null || !latest.canShowStartupAppOpen) {
                    clear()
                    return@ensureInitialized
                }
                val unitIdNow = latest.effectiveAppOpenAdUnitId
                AppOpenAd.load(
                    appContext,
                    unitIdNow,
                    AdRequest.Builder().build(),
                    object : AppOpenAd.AppOpenAdLoadCallback() {
                        override fun onAdLoaded(ad: AppOpenAd) {
                            inFlightUnitId = null
                            val current = activeSettings
                            if (current == null || !current.canShowStartupAppOpen || current.effectiveAppOpenAdUnitId != unitIdNow) {
                                clear()
                                return
                            }
                            appOpenAd = ad
                            loadedUnitId = unitIdNow
                            loadedAtMillis = System.currentTimeMillis()
                            Log.i(tag, "App Open ad loaded for ${audience.wireKey} (unit=$unitIdNow)")
                            if (allowShowNow && !hasShownStartupAdForSession) {
                                presentAdIfPossible(activity, current)
                            }
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            inFlightUnitId = null
                            appOpenAd = null
                            loadedUnitId = null
                            Log.w(tag, "App Open ad failed to load (code=${loadAdError.code}): ${loadAdError.message}")
                        }
                    }
                )
            },
            onError = {
                inFlightUnitId = null
            }
        )
    }

    private fun presentAdIfPossible(
        activity: Activity?,
        settings: AdMobInterfaceSettings
    ) {
        if (!settings.canShowStartupAppOpen) {
            clear()
            return
        }
        if (isShowing || hasShownStartupAdForSession) return
        if (activity == null || activity.isFinishing || activity.isDestroyed) return
        val ad = appOpenAd ?: return
        if (!isAdFresh()) {
            clear()
            return
        }

        isShowing = true
        hasShownStartupAdForSession = true
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowing = false
                appOpenAd = null
                loadedUnitId = null
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowing = false
                appOpenAd = null
                loadedUnitId = null
                Log.w(tag, "App Open ad failed to show: ${adError.message}")
            }
        }
        ad.show(activity)
    }

    fun clear() {
        appOpenAd = null
        loadedUnitId = null
        loadedAtMillis = 0L
        inFlightUnitId = null
    }

    companion object {
        private const val FOUR_HOURS_MS = 4L * 3_600_000L
    }
}

/**
 * Role-isolated Native Ad loader for Ride History feeds (separate instance for User & Captain).
 * Strictly gated by [AdMobInterfaceSettings.canShowHistoryNativeAd] and destroys NativeAds cleanly.
 */
class SawariNativeAdLoader(
    private val appContext: Context,
    private val audience: AdMobAudience
) {
    private val tag = "SawariNative_${audience.wireKey}"

    private val _nativeAd = MutableStateFlow<NativeAd?>(null)
    val nativeAd: StateFlow<NativeAd?> = _nativeAd.asStateFlow()

    private var loadedUnitId: String? = null
    private var inFlightUnitId: String? = null
    private var activeSettings: AdMobInterfaceSettings? = null
    private var isDisposed: Boolean = false

    fun sync(settings: AdMobInterfaceSettings?) {
        if (isDisposed) return
        activeSettings = settings
        if (settings == null || !settings.canShowHistoryNativeAd) {
            clear()
            return
        }
        val targetUnitId = settings.effectiveNativeAdUnitId
        if (loadedUnitId != null && loadedUnitId != targetUnitId) {
            clear()
        }
        if (_nativeAd.value != null && loadedUnitId == targetUnitId) {
            return
        }
        if (inFlightUnitId == targetUnitId) return

        inFlightUnitId = targetUnitId
        SawariAdMobSdkInitializer.ensureInitialized(
            appContext = appContext,
            appId = settings.effectiveAppId,
            onReady = {
                if (isDisposed) return@ensureInitialized
                val latest = activeSettings
                if (latest == null || !latest.canShowHistoryNativeAd) {
                    clear()
                    return@ensureInitialized
                }
                val unitIdNow = latest.effectiveNativeAdUnitId
                val loader = AdLoader.Builder(appContext, unitIdNow)
                    .forNativeAd { ad ->
                        inFlightUnitId = null
                        val current = activeSettings
                        if (isDisposed || current == null || !current.canShowHistoryNativeAd || current.effectiveNativeAdUnitId != unitIdNow) {
                            runCatching { ad.destroy() }
                            return@forNativeAd
                        }
                        val previous = _nativeAd.value
                        _nativeAd.value = ad
                        loadedUnitId = unitIdNow
                        if (previous != null && previous !== ad) {
                            runCatching { previous.destroy() }
                        }
                        Log.i(tag, "Native ad loaded for ${audience.wireKey} (unit=$unitIdNow)")
                    }
                    .withAdListener(
                        object : AdListener() {
                            override fun onAdFailedToLoad(adError: LoadAdError) {
                                inFlightUnitId = null
                                Log.w(tag, "Native ad failed to load (code=${adError.code}): ${adError.message}")
                            }
                        }
                    )
                    .withNativeAdOptions(
                        NativeAdOptions.Builder()
                            .setAdChoicesPlacement(NativeAdOptions.ADCHOICES_TOP_RIGHT)
                            .build()
                    )
                    .build()

                loader.loadAd(AdRequest.Builder().build())
            },
            onError = {
                inFlightUnitId = null
            }
        )
    }

    fun clear() {
        inFlightUnitId = null
        loadedUnitId = null
        val existing = _nativeAd.value
        _nativeAd.value = null
        if (existing != null) {
            runCatching { existing.destroy() }
        }
    }

    fun dispose() {
        isDisposed = true
        clear()
    }
}
