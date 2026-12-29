package Sawari.com.ui.components

import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdListener
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.nativead.NativeAd
import com.google.android.gms.ads.nativead.NativeAdView
import Sawari.com.model.AdMobInterfaceSettings
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import Sawari.com.util.SawariAdMobSdkInitializer

/**
 * Firebase-controlled Google AdMob Adaptive Banner card for User Home & Captain Home screens.
 *
 * STRICT VISIBILITY GUARANTEE:
 * - When [settings] is null or [AdMobInterfaceSettings.canShowHomeBanner] is false, this composable
 *   renders NOTHING and performs zero AdMob SDK initialization or ad loading.
 */
@Composable
fun SawariAdMobBannerCard(
    settings: AdMobInterfaceSettings?,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = settings?.canShowHomeBanner == true,
    adUnitIdOverride: String? = null
) {
    val adUnitId = adUnitIdOverride?.trim()?.takeIf { it.isNotBlank() }
        ?: settings?.effectiveBannerAdUnitId.orEmpty()
    if (settings == null || !isEnabled || adUnitId.isBlank()) return

    val context = LocalContext.current
    val appId = settings.effectiveAppId

    var isSdkReady by remember(appId) {
        mutableStateOf(SawariAdMobSdkInitializer.isInitializedFor(appId))
    }
    var isBannerLoaded by remember(adUnitId) { mutableStateOf(false) }

    LaunchedEffect(appId, adUnitId) {
        SawariAdMobSdkInitializer.ensureInitialized(
            appContext = context.applicationContext,
            appId = appId,
            onReady = { isSdkReady = true }
        )
    }

    if (!isSdkReady) return

    key(appId, adUnitId) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = modifier
                .fillMaxWidth()
                .testTag(testTagPrefix)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val isHindi = Sawari.com.ui.i18n.LocalSawariStrings.current.language == Sawari.com.ui.i18n.SawariLanguage.HINDI
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = SawariAmberSurface
                    ) {
                        Text(
                            text = if (isHindi) "विज्ञापन" else "Ad",
                            style = MaterialTheme.typography.labelSmall,
                            color = SawariAmberDark,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = if (isBannerLoaded) {
                            if (isHindi) "प्रायोजित" else "Sponsored"
                        } else {
                            if (isHindi) "विज्ञापन लोड हो रहा है..." else "Loading Sponsored Ad..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    val adWidthDp = remember(adUnitId) {
                        maxWidth.value.toInt().coerceAtLeast(300)
                    }
                    key(adUnitId, adWidthDp) {
                        var currentAdView by remember { mutableStateOf<AdView?>(null) }

                        DisposableEffect(adUnitId, adWidthDp) {
                            onDispose {
                                currentAdView?.let { view ->
                                    runCatching {
                                        view.pause()
                                        view.destroy()
                                    }
                                }
                                currentAdView = null
                            }
                        }

                        AndroidView(
                            factory = { ctx ->
                                AdView(ctx).apply {
                                    this.adUnitId = adUnitId
                                    setAdSize(
                                        AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(
                                            ctx,
                                            adWidthDp
                                        )
                                    )
                                    adListener = object : AdListener() {
                                        override fun onAdLoaded() {
                                            isBannerLoaded = true
                                        }

                                        override fun onAdFailedToLoad(error: LoadAdError) {
                                            isBannerLoaded = false
                                        }
                                    }
                                    runCatching { loadAd(AdRequest.Builder().build()) }
                                }.also { currentAdView = it }
                            },
                            onRelease = { view ->
                                runCatching {
                                    view.pause()
                                    view.destroy()
                                }
                                if (currentAdView === view) {
                                    currentAdView = null
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Firebase-controlled Google AdMob Native Ad card for User & Captain Ride History feeds.
 *
 * STRICT VISIBILITY GUARANTEE:
 * - Renders NOTHING when [isEnabled] is false or [nativeAd] is null.
 * - Includes required Google Play & AdMob "Ad" attribution badge and binds headline, body,
 *   advertiser, icon, and call-to-action views properly to [NativeAdView].
 */
@Composable
fun SawariAdMobNativeAdCard(
    nativeAd: NativeAd?,
    isEnabled: Boolean,
    testTag: String,
    modifier: Modifier = Modifier
) {
    if (!isEnabled || nativeAd == null) return

    val cardBgArgb = ElevatedCard.toArgb()
    val textPrimaryArgb = TextPrimary.toArgb()
    val textSecondaryArgb = TextSecondary.toArgb()
    val badgeBgArgb = SawariAmberSurface.toArgb()
    val badgeTextArgb = SawariAmberDark.toArgb()
    val ctaBgArgb = SawariAmber.toArgb()
    val ctaTextArgb = OnAmberText.toArgb()

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.2.dp, SawariAmber.copy(alpha = 0.45f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            factory = { ctx ->
                val dp = ctx.resources.displayMetrics.density
                fun Int.dpPx(): Int = (this * dp).toInt()

                val nativeAdView = NativeAdView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }

                val rootCol = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    setBackgroundColor(Color.Transparent.toArgb())
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT
                    )
                }

                // Top header: Icon + Headline + "Ad" badge + Advertiser
                val headerRow = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    )
                }

                val iconView = ImageView(ctx).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    layoutParams = LinearLayout.LayoutParams(44.dpPx(), 44.dpPx()).apply {
                        marginEnd = 10.dpPx()
                    }
                    background = GradientDrawable().apply {
                        cornerRadius = 10f * dp
                        setColor(cardBgArgb)
                    }
                    clipToOutline = true
                }

                val titleCol = LinearLayout(ctx).apply {
                    orientation = LinearLayout.VERTICAL
                    layoutParams = LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1f
                    )
                }

                val badgeAndAdvertiserRow = LinearLayout(ctx).apply {
                    orientation = LinearLayout.HORIZONTAL
                    gravity = Gravity.CENTER_VERTICAL
                }

                val adBadgeView = TextView(ctx).apply {
                    text = "Ad"
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 10f)
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(badgeTextArgb)
                    setPadding(6.dpPx(), 1.dpPx(), 6.dpPx(), 1.dpPx())
                    background = GradientDrawable().apply {
                        cornerRadius = 6f * dp
                        setColor(badgeBgArgb)
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        marginEnd = 6.dpPx()
                    }
                }

                val advertiserView = TextView(ctx).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                    setTextColor(textSecondaryArgb)
                    maxLines = 1
                    ellipsize = TextUtils.TruncateAt.END
                }

                badgeAndAdvertiserRow.addView(adBadgeView)
                badgeAndAdvertiserRow.addView(advertiserView)

                val headlineView = TextView(ctx).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(textPrimaryArgb)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    setPadding(0, 2.dpPx(), 0, 0)
                }

                titleCol.addView(badgeAndAdvertiserRow)
                titleCol.addView(headlineView)

                headerRow.addView(iconView)
                headerRow.addView(titleCol)

                val bodyView = TextView(ctx).apply {
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setTextColor(textSecondaryArgb)
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ).apply {
                        topMargin = 8.dpPx()
                    }
                }

                val ctaButton = Button(ctx).apply {
                    isAllCaps = false
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(ctaTextArgb)
                    minHeight = 48.dpPx()
                    minimumHeight = 48.dpPx()
                    background = GradientDrawable().apply {
                        cornerRadius = 12f * dp
                        setColor(ctaBgArgb)
                    }
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        48.dpPx()
                    ).apply {
                        topMargin = 10.dpPx()
                    }
                }

                rootCol.addView(headerRow)
                rootCol.addView(bodyView)
                rootCol.addView(ctaButton)
                nativeAdView.addView(rootCol)

                nativeAdView.iconView = iconView
                nativeAdView.headlineView = headlineView
                nativeAdView.advertiserView = advertiserView
                nativeAdView.bodyView = bodyView
                nativeAdView.callToActionView = ctaButton

                nativeAdView
            },
            update = { nativeAdView ->
                val headlineView = nativeAdView.headlineView as? TextView
                val bodyView = nativeAdView.bodyView as? TextView
                val advertiserView = nativeAdView.advertiserView as? TextView
                val iconView = nativeAdView.iconView as? ImageView
                val ctaButton = nativeAdView.callToActionView as? Button

                headlineView?.text = nativeAd.headline.orEmpty()

                val bodyText = nativeAd.body
                if (bodyText.isNullOrBlank()) {
                    bodyView?.visibility = View.GONE
                } else {
                    bodyView?.visibility = View.VISIBLE
                    bodyView?.text = bodyText
                }

                val advertiserText = nativeAd.advertiser ?: nativeAd.store ?: "Sponsored"
                advertiserView?.text = advertiserText

                val iconDrawable = nativeAd.icon?.drawable
                if (iconDrawable != null) {
                    iconView?.visibility = View.VISIBLE
                    iconView?.setImageDrawable(iconDrawable)
                } else {
                    iconView?.visibility = View.GONE
                }

                val ctaText = nativeAd.callToAction
                if (ctaText.isNullOrBlank()) {
                    ctaButton?.visibility = View.GONE
                } else {
                    ctaButton?.visibility = View.VISIBLE
                    ctaButton?.text = ctaText
                }

                nativeAdView.setNativeAd(nativeAd)
            }
        )
    }
}
