package Sawari.com.util

import android.app.Activity
import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import Sawari.com.model.AdMobConfig
import Sawari.com.model.SAWARI_ADMOB_APP_ID
import Sawari.com.model.SAWARI_SPIN_REWARDED_AD_UNIT_ID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Dynamically Firebase-configured, strictly feature-flag-gated Google AdMob Rewarded Ad manager.
 *
 * CRITICAL GUARANTEES:
 * 1. Fetches AdMob App ID & Ad Unit IDs from Firebase central config (`AdMobConfig`), so Admin Panel
 *    updates apply remotely without recompiling the app.
 * 2. Waits until Firebase central config arrives (`config != null`) before initializing MobileAds
 *    or loading any ad so stale IDs are never used prematurely.
 * 3. When `spin_and_win_enabled` is `false`, `MobileAds.initialize` and `RewardedAd.load` are NEVER
 *    invoked and any cached ad reference is cleared immediately.
 * 4. If the Admin updates `rewardedAdUnitId` or `appId` remotely mid-session, any previously cached
 *    ad is discarded and reloaded cleanly using the new remote IDs.
 * 5. Rewards are credited ONLY inside AdMob's official `onUserEarnedReward` callback upon watching
 *    the full Rewarded Video Ad.
 */
class SawariRewardedAdManager(
    private val appContext: Context
) {
    private val prefs by lazy {
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    private var isSdkInitialized: Boolean = false
    private var isSdkInitializing: Boolean = false
    private var initializedAppId: String? = null

    private var rewardedAd: RewardedAd? = null
    private var loadedAdUnitId: String? = null
    private var inFlightLoadUnitId: String? = null

    private val _activeConfig = MutableStateFlow<AdMobConfig?>(null)
    val activeConfig: StateFlow<AdMobConfig?> = _activeConfig.asStateFlow()

    private val _isAdReady = MutableStateFlow(false)
    val isAdReady: StateFlow<Boolean> = _isAdReady.asStateFlow()

    private val _isAdLoading = MutableStateFlow(false)
    val isAdLoading: StateFlow<Boolean> = _isAdLoading.asStateFlow()

    private val _lastLoadError = MutableStateFlow<String?>(null)
    val lastLoadError: StateFlow<String?> = _lastLoadError.asStateFlow()

    /**
     * Synchronizes AdMob initialization and ad preloading with both the `spin_and_win_enabled`
     * feature flag and the latest remote Firebase central [AdMobConfig].
     */
    fun syncConfig(
        isFeatureEnabled: Boolean,
        config: AdMobConfig?
    ) {
        if (!isFeatureEnabled) {
            clearAd()
            return
        }
        if (config == null) {
            // Wait until Firebase central config has loaded before initializing AdMob or loading ads
            return
        }

        val previousConfig = _activeConfig.value
        _activeConfig.value = config
        cacheRemoteConfigLocally(config)

        val targetAppId = config.effectiveAppId
        val targetRewardedUnitId = config.effectiveRewardedAdUnitId

        // If Admin updated the App ID or Rewarded Ad Unit ID remotely, invalidate any stale ad immediately
        val unitIdChanged = loadedAdUnitId != null && loadedAdUnitId != targetRewardedUnitId
        val appIdChanged = initializedAppId != null && initializedAppId != targetAppId
        if (unitIdChanged || appIdChanged) {
            Log.i(TAG, "Remote AdMob config changed (appIdChanged=$appIdChanged, unitIdChanged=$unitIdChanged); reloading.")
            clearAd()
            if (appIdChanged) {
                isSdkInitialized = false
                isSdkInitializing = false
            }
        } else if (previousConfig != null && previousConfig.effectiveRewardedAdUnitId != targetRewardedUnitId) {
            clearAd()
        }

        initializeAndPreloadIfEnabled(
            isFeatureEnabled = true,
            config = config
        )
    }

    fun initializeAndPreloadIfEnabled(
        isFeatureEnabled: Boolean,
        config: AdMobConfig? = _activeConfig.value
    ) {
        if (!isFeatureEnabled) {
            clearAd()
            return
        }
        val resolvedConfig = config ?: return
        val targetAppId = resolvedConfig.effectiveAppId
        val targetUnitId = resolvedConfig.effectiveRewardedAdUnitId

        if (SawariAdMobSdkInitializer.isInitializedFor(targetAppId)) {
            isSdkInitialized = true
            initializedAppId = targetAppId
            loadAdIfEnabled(isFeatureEnabled = true, config = resolvedConfig)
            return
        }
        if (isSdkInitializing) return

        isSdkInitializing = true
        SawariAdMobSdkInitializer.ensureInitialized(
            appContext = appContext,
            appId = targetAppId,
            onReady = {
                isSdkInitializing = false
                isSdkInitialized = true
                initializedAppId = targetAppId
                val latest = _activeConfig.value ?: resolvedConfig
                loadAdIfEnabled(
                    isFeatureEnabled = true,
                    config = latest.copy(
                        appId = latest.effectiveAppId,
                        rewardedAdUnitId = latest.effectiveRewardedAdUnitId.ifBlank { targetUnitId }
                    )
                )
            },
            onError = { errMsg ->
                isSdkInitializing = false
                _lastLoadError.value = errMsg
            }
        )
    }

    fun loadAdIfEnabled(
        isFeatureEnabled: Boolean,
        config: AdMobConfig? = _activeConfig.value,
        onLoaded: (() -> Unit)? = null,
        onFailed: ((String) -> Unit)? = null
    ) {
        if (!isFeatureEnabled) {
            clearAd()
            onFailed?.invoke("Spin & Win is currently disabled.")
            return
        }
        val resolvedConfig = config ?: _activeConfig.value
        if (resolvedConfig == null) {
            onFailed?.invoke("Loading remote ad configuration. Please try again in a moment.")
            return
        }

        val targetUnitId = resolvedConfig.effectiveRewardedAdUnitId
        val targetAppId = resolvedConfig.effectiveAppId

        if (!SawariAdMobSdkInitializer.isInitializedFor(targetAppId)) {
            SawariAdMobSdkInitializer.ensureInitialized(
                appContext = appContext,
                appId = targetAppId,
                onReady = {
                    isSdkInitialized = true
                    isSdkInitializing = false
                    initializedAppId = targetAppId
                    performRewardedAdLoad(targetUnitId, onLoaded, onFailed)
                },
                onError = { errMsg ->
                    _lastLoadError.value = errMsg
                    onFailed?.invoke(errMsg)
                }
            )
            return
        }

        if (rewardedAd != null && loadedAdUnitId == targetUnitId) {
            _isAdReady.value = true
            onLoaded?.invoke()
            return
        }

        if (rewardedAd != null && loadedAdUnitId != targetUnitId) {
            clearAd()
        }

        performRewardedAdLoad(targetUnitId, onLoaded, onFailed)
    }

    private fun performRewardedAdLoad(
        targetUnitId: String,
        onLoaded: (() -> Unit)?,
        onFailed: ((String) -> Unit)?
    ) {
        if (_isAdLoading.value && inFlightLoadUnitId == targetUnitId) return

        _isAdLoading.value = true
        inFlightLoadUnitId = targetUnitId
        _lastLoadError.value = null

        val request = AdRequest.Builder().build()
        RewardedAd.load(
            appContext,
            targetUnitId,
            request,
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    _isAdLoading.value = false
                    inFlightLoadUnitId = null
                    // Discard if Admin switched to a different ad unit ID while this request was in flight
                    val latestExpectedUnitId = _activeConfig.value?.effectiveRewardedAdUnitId ?: targetUnitId
                    if (latestExpectedUnitId != targetUnitId) {
                        rewardedAd = null
                        loadedAdUnitId = null
                        _isAdReady.value = false
                        performRewardedAdLoad(latestExpectedUnitId, onLoaded, onFailed)
                        return
                    }
                    rewardedAd = ad
                    loadedAdUnitId = targetUnitId
                    _isAdReady.value = true
                    _lastLoadError.value = null
                    onLoaded?.invoke()
                }

                override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                    _isAdLoading.value = false
                    inFlightLoadUnitId = null
                    rewardedAd = null
                    loadedAdUnitId = null
                    _isAdReady.value = false
                    val msg = loadAdError.message.ifBlank { "Unable to load rewarded video ad right now." }
                    _lastLoadError.value = msg
                    Log.w(TAG, "RewardedAd failed to load for unit=$targetUnitId (code=${loadAdError.code}): $msg")
                    onFailed?.invoke(msg)
                }
            }
        )
    }

    /**
     * Presents the loaded AdMob Rewarded Ad configured from Firebase central config.
     * If not yet loaded (or if Admin remotely changed the ad unit ID), loads it on-demand
     * with the latest remote ID and presents it immediately upon load.
     *
     * [onUserEarnedReward] is invoked ONLY when AdMob fires its official reward callback
     * after the user finishes watching the full video ad.
     */
    fun showRewardedAd(
        activity: Activity,
        isFeatureEnabled: Boolean,
        config: AdMobConfig? = _activeConfig.value,
        onUserEarnedReward: () -> Unit,
        onAdDismissedWithoutReward: () -> Unit,
        onAdUnavailable: (String) -> Unit
    ) {
        if (!isFeatureEnabled) {
            clearAd()
            onAdUnavailable("Spin & Win is currently disabled.")
            return
        }

        val resolvedConfig = config ?: _activeConfig.value
        if (resolvedConfig == null) {
            onAdUnavailable("Fetching remote AdMob configuration. Tap Retry in a moment.")
            return
        }
        _activeConfig.value = resolvedConfig
        val expectedUnitId = resolvedConfig.effectiveRewardedAdUnitId

        val currentAd = rewardedAd
        if (currentAd == null || loadedAdUnitId != expectedUnitId) {
            if (currentAd != null && loadedAdUnitId != expectedUnitId) {
                clearAd()
            }
            loadAdIfEnabled(
                isFeatureEnabled = true,
                config = resolvedConfig,
                onLoaded = {
                    val freshAd = rewardedAd
                    if (freshAd != null && !activity.isFinishing && !activity.isDestroyed) {
                        presentLoadedAd(
                            activity = activity,
                            ad = freshAd,
                            isFeatureEnabled = true,
                            config = resolvedConfig,
                            onUserEarnedReward = onUserEarnedReward,
                            onAdDismissedWithoutReward = onAdDismissedWithoutReward,
                            onAdUnavailable = onAdUnavailable
                        )
                    } else {
                        onAdUnavailable("Rewarded video ad could not be displayed right now. Tap Retry to claim.")
                    }
                },
                onFailed = { errMsg ->
                    onAdUnavailable(errMsg)
                }
            )
            return
        }

        presentLoadedAd(
            activity = activity,
            ad = currentAd,
            isFeatureEnabled = true,
            config = resolvedConfig,
            onUserEarnedReward = onUserEarnedReward,
            onAdDismissedWithoutReward = onAdDismissedWithoutReward,
            onAdUnavailable = onAdUnavailable
        )
    }

    private fun presentLoadedAd(
        activity: Activity,
        ad: RewardedAd,
        isFeatureEnabled: Boolean,
        config: AdMobConfig,
        onUserEarnedReward: () -> Unit,
        onAdDismissedWithoutReward: () -> Unit,
        onAdUnavailable: (String) -> Unit
    ) {
        var rewardEarned = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewardedAd = null
                loadedAdUnitId = null
                _isAdReady.value = false
                if (!rewardEarned) {
                    onAdDismissedWithoutReward()
                }
                if (isFeatureEnabled) {
                    loadAdIfEnabled(isFeatureEnabled = true, config = _activeConfig.value ?: config)
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                rewardedAd = null
                loadedAdUnitId = null
                _isAdReady.value = false
                val msg = adError.message.ifBlank { "Ad failed to display." }
                onAdUnavailable(msg)
                if (isFeatureEnabled) {
                    loadAdIfEnabled(isFeatureEnabled = true, config = _activeConfig.value ?: config)
                }
            }
        }

        ad.show(activity) { _ ->
            rewardEarned = true
            onUserEarnedReward()
        }
    }

    fun clearAd() {
        rewardedAd = null
        loadedAdUnitId = null
        inFlightLoadUnitId = null
        _isAdReady.value = false
        _isAdLoading.value = false
    }

    /**
     * Applies the Firebase-fetched AdMob App ID into runtime ApplicationInfo metadata prior to
     * `MobileAds.initialize(...)`, while AndroidManifest preserves the fallback App ID required
     * by MobileAdsInitProvider at process startup.
     */
    private fun applyRemoteAppIdMetadata(appId: String) {
        runCatching {
            val appInfo = appContext.applicationInfo
            val bundle = appInfo.metaData ?: Bundle().also { appInfo.metaData = it }
            bundle.putString(ADMOB_MANIFEST_META_KEY, appId)
        }.onFailure { err ->
            Log.w(TAG, "Unable to update runtime AdMob App ID metadata: ${err.localizedMessage}")
        }
    }

    private fun cacheRemoteConfigLocally(config: AdMobConfig) {
        runCatching {
            prefs.edit()
                .putString(KEY_APP_ID, config.effectiveAppId)
                .putString(KEY_REWARDED_UNIT_ID, config.effectiveRewardedAdUnitId)
                .putString(KEY_BANNER_UNIT_ID, config.effectiveBannerAdUnitId)
                .putString(KEY_INTERSTITIAL_UNIT_ID, config.effectiveInterstitialAdUnitId)
                .putString(KEY_APP_OPEN_UNIT_ID, config.effectiveAppOpenAdUnitId)
                .putString(KEY_NATIVE_UNIT_ID, config.effectiveNativeAdUnitId)
                .putLong(KEY_UPDATED_AT, config.updatedAt)
                .apply()
        }
    }

    companion object {
        private const val TAG = "SawariRewardedAd"
        private const val PREFS_NAME = "sawari_admob_remote_config"
        private const val ADMOB_MANIFEST_META_KEY = "com.google.android.gms.ads.APPLICATION_ID"
        private const val KEY_APP_ID = "app_id"
        private const val KEY_REWARDED_UNIT_ID = "rewarded_ad_unit_id"
        private const val KEY_BANNER_UNIT_ID = "banner_ad_unit_id"
        private const val KEY_INTERSTITIAL_UNIT_ID = "interstitial_ad_unit_id"
        private const val KEY_APP_OPEN_UNIT_ID = "app_open_ad_unit_id"
        private const val KEY_NATIVE_UNIT_ID = "native_ad_unit_id"
        private const val KEY_UPDATED_AT = "updated_at"
    }
}
