package Sawari.com.model

import androidx.annotation.Keep
import com.google.firebase.database.IgnoreExtraProperties

/**
 * Target interface for independent AdMob placement control.
 */
enum class AdMobAudience(val wireKey: String) {
    USER("user"),
    CAPTAIN("captain")
}

/**
 * Independent AdMob placement configuration for a single interface (User or Captain),
 * remotely managed from Firebase RTDB under `/appConfig/admobSettings`.
 *
 * Every placement flag strictly defaults to `false` so zero AdMob SDK initialization
 * or ad loading occurs unless explicitly enabled by Admin for that specific placement.
 */
@Keep
@IgnoreExtraProperties
data class AdMobInterfaceSettings(
    val audience: AdMobAudience = AdMobAudience.USER,
    val appId: String = SAWARI_ADMOB_APP_ID,
    val bannerEnabled: Boolean = false,
    val bannerAdUnitId: String = "",
    val walletBannerEnabled: Boolean = false,
    val walletBannerAdUnitId: String = "",
    val historyBannerEnabled: Boolean = false,
    val historyBannerAdUnitId: String = "",
    val interstitialEnabled: Boolean = false,
    val interstitialAdUnitId: String = "",
    val nativeEnabled: Boolean = false,
    val nativeAdUnitId: String = "",
    val appOpenEnabled: Boolean = false,
    val appOpenAdUnitId: String = "",
    val updatedAt: Long = 0L
) {
    val effectiveAppId: String
        get() = appId.trim().takeIf { isValidAdMobAppId(it) } ?: SAWARI_ADMOB_APP_ID

    val effectiveBannerAdUnitId: String
        get() = bannerAdUnitId.trim().takeIf { isValidAdMobUnitId(it) }.orEmpty()

    val effectiveWalletBannerAdUnitId: String
        get() = walletBannerAdUnitId.trim().takeIf { isValidAdMobUnitId(it) } ?: effectiveBannerAdUnitId

    val effectiveHistoryBannerAdUnitId: String
        get() = historyBannerAdUnitId.trim().takeIf { isValidAdMobUnitId(it) } ?: effectiveBannerAdUnitId

    val effectiveInterstitialAdUnitId: String
        get() = interstitialAdUnitId.trim().takeIf { isValidAdMobUnitId(it) }.orEmpty()

    val effectiveNativeAdUnitId: String
        get() = nativeAdUnitId.trim().takeIf { isValidAdMobUnitId(it) }.orEmpty()

    val effectiveAppOpenAdUnitId: String
        get() = appOpenAdUnitId.trim().takeIf { isValidAdMobUnitId(it) }.orEmpty()

    /** Home screen Banner ad is visible & loaded ONLY when its flag is true and unit ID is valid. */
    val canShowHomeBanner: Boolean
        get() = bannerEnabled && effectiveBannerAdUnitId.isNotBlank()

    /** Wallet screen Banner ad is visible & loaded ONLY when its flag is true and unit ID is valid. */
    val canShowWalletBanner: Boolean
        get() = walletBannerEnabled && effectiveWalletBannerAdUnitId.isNotBlank()

    /** Ride History screen Banner ad is visible & loaded ONLY when its flag is true and unit ID is valid. */
    val canShowHistoryBanner: Boolean
        get() = historyBannerEnabled && effectiveHistoryBannerAdUnitId.isNotBlank()

    /** Ride completion Interstitial ad is loaded & shown ONLY when its flag is true and unit ID is valid. */
    val canShowRideCompleteInterstitial: Boolean
        get() = interstitialEnabled && effectiveInterstitialAdUnitId.isNotBlank()

    /** Ride History Native ad is loaded & shown ONLY when its flag is true and unit ID is valid. */
    val canShowHistoryNativeAd: Boolean
        get() = nativeEnabled && effectiveNativeAdUnitId.isNotBlank()

    /** Startup App Open ad is loaded & shown ONLY when its flag is true and unit ID is valid. */
    val canShowStartupAppOpen: Boolean
        get() = appOpenEnabled && effectiveAppOpenAdUnitId.isNotBlank()

    val anyPlacementEnabled: Boolean
        get() = canShowHomeBanner ||
            canShowWalletBanner ||
            canShowHistoryBanner ||
            canShowRideCompleteInterstitial ||
            canShowHistoryNativeAd ||
            canShowStartupAppOpen
}

/**
 * Combined Firebase `/appConfig/admobSettings` state holding completely independent
 * User and Captain AdMob placement controls and Ad Unit IDs.
 */
@Keep
@IgnoreExtraProperties
data class AdMobSettings(
    val user: AdMobInterfaceSettings = AdMobInterfaceSettings(audience = AdMobAudience.USER),
    val captain: AdMobInterfaceSettings = AdMobInterfaceSettings(audience = AdMobAudience.CAPTAIN),
    val updatedAt: Long = 0L
) {
    fun forAudience(audience: AdMobAudience): AdMobInterfaceSettings = when (audience) {
        AdMobAudience.USER -> user
        AdMobAudience.CAPTAIN -> captain
    }
}

/**
 * Pure resolver for a single interface's AdMob placement settings.
 * Each boolean flag defaults strictly to `false` when unset, and each interface-specific
 * Ad Unit ID falls back safely to the shared central config unit ID only when the interface-specific
 * unit ID is blank or invalid.
 */
fun resolveAdMobInterfaceSettings(
    audience: AdMobAudience,
    remoteAppId: String?,
    fallbackAppId: String? = null,
    bannerEnabled: Boolean?,
    remoteBannerAdUnitId: String?,
    fallbackBannerAdUnitId: String? = null,
    interstitialEnabled: Boolean?,
    remoteInterstitialAdUnitId: String?,
    fallbackInterstitialAdUnitId: String? = null,
    nativeEnabled: Boolean?,
    remoteNativeAdUnitId: String?,
    fallbackNativeAdUnitId: String? = null,
    appOpenEnabled: Boolean?,
    remoteAppOpenAdUnitId: String?,
    fallbackAppOpenAdUnitId: String? = null,
    walletBannerEnabled: Boolean? = null,
    remoteWalletBannerAdUnitId: String? = null,
    historyBannerEnabled: Boolean? = null,
    remoteHistoryBannerAdUnitId: String? = null,
    updatedAt: Long = 0L
): AdMobInterfaceSettings {
    fun pickAppId(primary: String?, secondary: String?): String {
        val p = primary?.trim().orEmpty()
        if (isValidAdMobAppId(p)) return p
        val s = secondary?.trim().orEmpty()
        if (isValidAdMobAppId(s)) return s
        return SAWARI_ADMOB_APP_ID
    }

    fun pickUnitId(primary: String?, secondary: String?): String {
        val p = primary?.trim().orEmpty()
        if (isValidAdMobUnitId(p)) return p
        val s = secondary?.trim().orEmpty()
        if (isValidAdMobUnitId(s)) return s
        return ""
    }

    val resolvedBannerUnit = pickUnitId(remoteBannerAdUnitId, fallbackBannerAdUnitId)
    return AdMobInterfaceSettings(
        audience = audience,
        appId = pickAppId(remoteAppId, fallbackAppId),
        bannerEnabled = bannerEnabled == true,
        bannerAdUnitId = resolvedBannerUnit,
        walletBannerEnabled = walletBannerEnabled == true,
        walletBannerAdUnitId = pickUnitId(remoteWalletBannerAdUnitId, resolvedBannerUnit),
        historyBannerEnabled = historyBannerEnabled == true,
        historyBannerAdUnitId = pickUnitId(remoteHistoryBannerAdUnitId, resolvedBannerUnit),
        interstitialEnabled = interstitialEnabled == true,
        interstitialAdUnitId = pickUnitId(remoteInterstitialAdUnitId, fallbackInterstitialAdUnitId),
        nativeEnabled = nativeEnabled == true,
        nativeAdUnitId = pickUnitId(remoteNativeAdUnitId, fallbackNativeAdUnitId),
        appOpenEnabled = appOpenEnabled == true,
        appOpenAdUnitId = pickUnitId(remoteAppOpenAdUnitId, fallbackAppOpenAdUnitId),
        updatedAt = updatedAt
    )
}

