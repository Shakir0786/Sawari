package Sawari.com.ui.screens

import android.os.Build
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.AdMobInterfaceSettings
import Sawari.com.model.BANNER_TARGET_CAPTAIN
import Sawari.com.model.BannerAd
import Sawari.com.model.CaptainChallengeProgress
import Sawari.com.model.CaptainKycUiStatus
import Sawari.com.model.GlobalFreePassCampaign
import Sawari.com.model.KycRequest
import Sawari.com.model.RideChallenge
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariCaptain
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariRide
import Sawari.com.model.UserNotificationItem
import Sawari.com.model.filterActiveBannerAdsForScreen
import Sawari.com.model.formatChallengeDurationPrimary
import Sawari.com.model.formatChallengeRewardPrimary
import Sawari.com.model.formatSignedInr
import Sawari.com.model.resolveCaptainHomeChallengeSelection
import Sawari.com.model.resolveCaptainKycUiSummary
import kotlinx.coroutines.delay
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.components.SawariAdMobBannerCard
import Sawari.com.ui.components.SawariBannerAdSlot
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.InputBorderColor
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariBlueSurface
import Sawari.com.ui.theme.SawariCoral
import Sawari.com.ui.theme.SawariCoralSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Captain Home Tab mirroring the User Home layout:
 * - Active Ride live alert banner (when on a trip)
 * - Live GPS Location hero card with pulsing indicator, GPS refresh, and 1-tap Search Ride CTA
 * - Duty Status Toggle + Duty Pass Countdown / Free Campaign / Full-Screen Alert card
 * - Captain Wallet summary card + Today's performance metrics
 * - Admin-configured Promotional Banners (`BANNER_TARGET_CAPTAIN`)
 * - Real-time Active Notifications feed (support replies, challenges, and RTDB notifications)
 */
@Composable
fun CaptainDashboardTabScreen(
    captain: SawariCaptain,
    captainRides: List<SawariRide>,
    activeRide: SawariRide?,
    nearbyOpenRequestsCount: Int,
    globalFreePassCampaign: GlobalFreePassCampaign,
    isCampaignActive: Boolean,
    isPassPausedByAdmin: Boolean,
    hasValidPass: Boolean,
    canGoOnline: Boolean,
    passRemainingText: String,
    canUseFullScreenAlerts: Boolean,
    bannerAds: List<BannerAd>,
    notifications: List<UserNotificationItem>,
    unreadSupportCount: Int,
    unseenChallengesCount: Int,
    activeChallengesCount: Int,
    isBusy: Boolean,
    onRefreshGps: () -> Unit,
    onRequestToggleDuty: (Boolean) -> Unit,
    onOpenSearchRide: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenDutyPass: () -> Unit,
    onOpenChallenges: () -> Unit,
    onOpenSupport: () -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onDismissNotification: (String) -> Unit,
    spinAndWinEnabled: Boolean = false,
    freeSpinsRemaining: Int = 0,
    onOpenSpinAndWin: () -> Unit = {},
    adMobSettings: AdMobInterfaceSettings? = null,
    featureConfig: SawariFeatureConfig = SawariFeatureConfig(),
    openScheduledCount: Int = 0,
    openParcelCount: Int = 0,
    openRentalCount: Int = 0,
    onOpenServiceOrders: () -> Unit = {},
    allRideChallenges: List<RideChallenge> = emptyList(),
    joinedChallenges: List<CaptainChallengeProgress> = emptyList(),
    nowMillis: Long = System.currentTimeMillis(),
    onAcceptChallenge: (RideChallenge) -> Unit = {},
    kycRequest: KycRequest? = null,
    onOpenKycCenter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val strings = LocalSawariStrings.current

    val activeCaptainBanners = remember(bannerAds) {
        filterActiveBannerAdsForScreen(bannerAds, BANNER_TARGET_CAPTAIN)
    }
    var liveNowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(joinedChallenges) {
        while (true) {
            liveNowMillis = System.currentTimeMillis()
            val hasUncompletedActive = joinedChallenges.any { !it.isCompleted && !it.isExpired(liveNowMillis) }
            delay(if (hasUncompletedActive) 15_000L else 60_000L)
        }
    }
    val effectiveNowMillis = maxOf(nowMillis, liveNowMillis)
    val homeChallengeSelection = remember(allRideChallenges, joinedChallenges, effectiveNowMillis) {
        resolveCaptainHomeChallengeSelection(
            allRideChallenges = allRideChallenges,
            joinedChallenges = joinedChallenges,
            nowMillis = effectiveNowMillis
        )
    }
    val latestActiveChallenge = homeChallengeSelection.latestActiveChallenge
    val latestJoinedProgress = homeChallengeSelection.latestJoinedProgress

    val completedRides = remember(captainRides) {
        captainRides.filter { it.status == RideStatus.COMPLETED.wireValue }
    }
    val kycSummary = remember(captain, kycRequest) {
        resolveCaptainKycUiSummary(captain = captain, kycRequest = kycRequest)
    }

    val pulseTransition = rememberInfiniteTransition(label = "captain_gps_pulse")
    val gpsPulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "captain_gps_pulse_alpha"
    )

    val cleanLocationLabel = remember(captain.lat, captain.lng) {
        BijnorGeoFence.sanitizeLocationLabel(
            rawLabel = "",
            lat = captain.lat,
            lng = captain.lng,
            isPickup = true
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("captain_home_dashboard_list"),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // 1. Live Active Ride Alert (if Captain currently has a ride in progress)
        if (activeRide != null) {
            item(key = "captain_active_ride_banner") {
                val statusLabel = when (RideStatus.fromRaw(activeRide.status)) {
                    RideStatus.AWAITING_PAYMENT -> strings.awaitingPaymentTitle
                    RideStatus.REACHED_DROP -> strings.atDropLocationTitle
                    RideStatus.ONGOING -> strings.rideOngoingTitle
                    else -> if (activeRide.arrivedAtPickupAt > 0L) strings.atPickupTitle else strings.headToPickupTitle
                }
                Sawari3DGlassCard(
                    highlighted = true,
                    accentColor = SawariEmerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("captain_home_active_ride_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenSearchRide)
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(SawariEmeraldSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DirectionsCar,
                                    contentDescription = strings.tr("Active Ride", "सक्रिय राइड"),
                                    tint = SawariEmerald,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = statusLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${activeRide.passengerName.ifBlank { strings.tr("Passenger", "यात्री") }} • ${strings.tr("Tap to open live trip map", "लाइव ट्रिप मैप खोलने के लिए टैप करें")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = SawariEmerald,
                            modifier = Modifier.padding(start = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = strings.tr("Open Active Ride", "सक्रिय राइड खोलें"),
                                tint = Color.White,
                                modifier = Modifier
                                    .padding(8.dp)
                                    .size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // 2. Live GPS Location Hero Card (Mirrors User Home layout)
        item(key = "captain_live_location_card") {
            Sawari3DGlassCard(
                highlighted = true,
                accentColor = if (captain.onlineActive) SawariEmerald else SawariAmber,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("captain_home_live_location_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .alpha(gpsPulseAlpha)
                                    .clip(CircleShape)
                                    .background(if (captain.onlineActive) SawariEmerald else SawariAmber)
                            )
                            Text(
                                text = strings.liveLocationTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (captain.onlineActive) SawariEmeraldBright else SawariAmberDark,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = if (nearbyOpenRequestsCount > 0) SawariAmberSurface else SawariEmeraldSurface,
                            border = BorderStroke(
                                1.dp,
                                if (nearbyOpenRequestsCount > 0) SawariAmber.copy(alpha = 0.55f) else SawariEmerald.copy(alpha = 0.45f)
                            )
                        ) {
                            Text(
                                text = if (nearbyOpenRequestsCount > 0) {
                                    strings.tr("$nearbyOpenRequestsCount Live", "$nearbyOpenRequestsCount लाइव")
                                } else if (captain.onlineActive) {
                                    strings.captainOnDuty
                                } else {
                                    strings.captainOffline
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (nearbyOpenRequestsCount > 0) SawariAmberDark else SawariEmeraldBright,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (captain.onlineActive) SawariEmeraldSurface else SawariAmberSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = strings.tr("Captain Live Location", "कैप्टन लाइव लोकेशन"),
                                tint = if (captain.onlineActive) SawariEmerald else SawariAmberDark,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = cleanLocationLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("captain_home_live_location_name")
                            )
                            Text(
                                text = strings.geoFencedBadge,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "GPS: %.5f, %.5f",
                                    captain.lat,
                                    captain.lng
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("captain_home_live_location_coords")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = onRefreshGps,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.2.dp, SawariBlue.copy(alpha = 0.55f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("captain_home_refresh_gps_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GpsFixed,
                                contentDescription = strings.refreshLocationAction,
                                tint = SawariBlue,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.refreshLocationAction,
                                style = MaterialTheme.typography.labelLarge,
                                color = SawariBlue,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = onOpenSearchRide,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariAmber,
                                contentColor = OnAmberText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("captain_home_search_rides_cta")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Radar,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.navSearchRideTab,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // 2b. Captain KYC Status & Admin Re-KYC Action Button Card (hidden once KYC is approved)
        if (kycSummary.status != CaptainKycUiStatus.VERIFIED) {
            item(key = "captain_kyc_status_action_card") {
                val kycAccent = when (kycSummary.status) {
                    CaptainKycUiStatus.VERIFIED -> SawariEmerald
                    CaptainKycUiStatus.PENDING, CaptainKycUiStatus.RE_KYC_SUBMITTED -> SawariAmberDark
                    CaptainKycUiStatus.RE_KYC_REQUESTED, CaptainKycUiStatus.REJECTED -> SawariCoral
                }
                val kycSurface = when (kycSummary.status) {
                    CaptainKycUiStatus.VERIFIED -> SawariEmeraldSurface
                    CaptainKycUiStatus.PENDING, CaptainKycUiStatus.RE_KYC_SUBMITTED -> SawariAmberSurface
                    CaptainKycUiStatus.RE_KYC_REQUESTED, CaptainKycUiStatus.REJECTED -> SawariCoralSurface
                }
                Surface(
                    onClick = onOpenKycCenter,
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(
                        width = if (kycSummary.showReUploadButton) 1.5.dp else 1.dp,
                        color = if (kycSummary.showReUploadButton) SawariCoral.copy(alpha = 0.75f) else GlassBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("captain_home_kyc_button")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(kycSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.VerifiedUser,
                                    contentDescription = strings.tr("KYC Status", "केवाईसी स्थिति"),
                                    tint = kycAccent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = strings.tr("KYC & Documents", "केवाईसी और दस्तावेज़"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = if (kycSummary.showReUploadButton) {
                                        strings.tr(
                                            "Admin requested ${kycSummary.requestedDocs.size} document(s) — Tap to upload",
                                            "एडमिन ने ${kycSummary.requestedDocs.size} दस्तावेज़ मांगे हैं — अपलोड करने के लिए टैप करें"
                                        )
                                    } else {
                                        when (kycSummary.status) {
                                            CaptainKycUiStatus.VERIFIED -> strings.tr("KYC Verified", "केवाईसी सत्यापित")
                                            CaptainKycUiStatus.PENDING -> strings.tr("Verification in progress", "सत्यापन प्रक्रिया में है")
                                            CaptainKycUiStatus.RE_KYC_SUBMITTED -> strings.tr("Re-KYC under review", "री-केवाईसी समीक्षा में है")
                                            CaptainKycUiStatus.RE_KYC_REQUESTED -> strings.tr("Re-KYC requested", "री-केवाईसी आवश्यक है")
                                            CaptainKycUiStatus.REJECTED -> strings.tr("KYC Rejected", "केवाईसी अस्वीकृत")
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (kycSummary.showReUploadButton) SawariCoral else TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = kycSurface,
                            border = BorderStroke(1.dp, kycAccent.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = when (kycSummary.status) {
                                    CaptainKycUiStatus.VERIFIED -> strings.tr("VERIFIED", "सत्यापित")
                                    CaptainKycUiStatus.PENDING -> strings.tr("PENDING", "पेंडिंग")
                                    CaptainKycUiStatus.RE_KYC_SUBMITTED -> strings.tr("REVIEW", "समीक्षा")
                                    CaptainKycUiStatus.RE_KYC_REQUESTED -> strings.tr("RE-KYC", "री-केवाईसी")
                                    CaptainKycUiStatus.REJECTED -> strings.tr("REJECTED", "अस्वीकृत")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = kycAccent,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Duty Status Toggle + Duty Pass Status Card
        item(key = "captain_duty_status_card") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(
                    1.25.dp,
                    if (captain.onlineActive) SawariEmerald.copy(alpha = 0.55f) else GlassBorder
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("captain_home_duty_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (captain.onlineActive) {
                                    "${strings.captainOnDuty} • ${strings.tr("Seeking Rides", "राइड खोज रहे हैं")}"
                                } else {
                                    "${strings.captainOffline} • ${strings.tr("Not Receiving Rides", "राइड नहीं मिल रही")}"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                color = if (captain.onlineActive) SawariEmeraldBright else TextPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (captain.onlineActive) {
                                    strings.tr(
                                        "Live on the dispatch radar across Bijnor District.",
                                        "बिजनौर ज़िले के डिस्पैच रडार पर लाइव।"
                                    )
                                } else {
                                    strings.goOnDutyPrompt
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = captain.onlineActive,
                            onCheckedChange = onRequestToggleDuty,
                            enabled = !isBusy,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = SawariEmerald,
                                uncheckedThumbColor = CharcoalSurface,
                                uncheckedTrackColor = InputBorderColor
                            ),
                            modifier = Modifier.testTag("captain_home_duty_switch")
                        )
                    }

                    // Duty Pass Countdown / Paused / Free Pass / Optional Commission-Waiver Banner
                    val hasPassBenefit = (hasValidPass || isCampaignActive) && !isPassPausedByAdmin
                    val bannerColor = when {
                        isPassPausedByAdmin -> SawariCoralSurface
                        hasPassBenefit -> SawariEmeraldSurface
                        else -> SawariAmber.copy(alpha = 0.14f)
                    }
                    val bannerBorderColor = when {
                        isPassPausedByAdmin -> SawariCoral.copy(alpha = 0.45f)
                        hasPassBenefit -> SawariEmerald.copy(alpha = 0.45f)
                        else -> SawariAmber.copy(alpha = 0.45f)
                    }
                    val bannerContentColor = when {
                        isPassPausedByAdmin -> SawariCoral
                        hasPassBenefit -> SawariEmeraldBright
                        else -> SawariAmberBright
                    }
                    Surface(
                        onClick = { if (isPassPausedByAdmin) onOpenSupport() else onOpenDutyPass() },
                        shape = RoundedCornerShape(12.dp),
                        color = bannerColor,
                        border = BorderStroke(1.dp, bannerBorderColor),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_open_duty_pass_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = when {
                                        isPassPausedByAdmin -> Icons.Rounded.Lock
                                        isCampaignActive -> Icons.Rounded.Campaign
                                        else -> Icons.Rounded.Timer
                                    },
                                    contentDescription = null,
                                    tint = when {
                                        isPassPausedByAdmin -> SawariCoral
                                        hasPassBenefit -> SawariEmerald
                                        else -> SawariAmber
                                    },
                                    modifier = Modifier.size(17.dp)
                                )
                                val queuedCount = captain.queuedDutyPasses.size
                                val queuedSuffix = if (queuedCount > 0) {
                                    strings.tr(" • +$queuedCount Standby", " • +$queuedCount स्टैंडबाय")
                                } else {
                                    ""
                                }
                                Text(
                                    text = when {
                                        isPassPausedByAdmin -> "${strings.dutyPassTitle} ${strings.tr("PAUSED", "पॉज़")} ($passRemainingText)$queuedSuffix"
                                        isCampaignActive -> "${globalFreePassCampaign.title}: ${strings.tr("0% Commission!", "0% कमीशन!")}"
                                        hasValidPass -> "${strings.dutyPassTitle}: $passRemainingText • ${strings.tr("Platform Fee Only", "केवल प्लेटफ़ॉर्म शुल्क")}$queuedSuffix"
                                        queuedCount > 0 -> strings.tr(
                                            "Activating standby pass ($queuedCount queued)…",
                                            "स्टैंडबाय पास चालू हो रहा है ($queuedCount कतार में)…"
                                        )
                                        else -> strings.dutyPassInactiveBanner
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = bannerContentColor,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = CircleShape,
                                color = if (isPassPausedByAdmin) SawariCoral else SawariAmber
                            ) {
                                Text(
                                    text = when {
                                        isPassPausedByAdmin -> strings.supportAction
                                        isCampaignActive -> strings.tr("FREE", "मुफ़्त")
                                        hasValidPass -> strings.renewAction
                                        else -> strings.getPassAction
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPassPausedByAdmin) Color.White else OnAmberText,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    // Android 14+ Full-Screen Incoming Ride Alert permission banner
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE && !canUseFullScreenAlerts) {
                        Surface(
                            onClick = {
                                Sawari.com.notifications.SawariNotificationHelper.openFullScreenIntentSettings(context)
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = SawariAmberSurface,
                            border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("captain_enable_fullscreen_alerts_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = strings.fullScreenRideAlerts,
                                    tint = SawariAmberDark,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = strings.enableFullScreenAlerts,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = strings.enableAction,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (captain.isEffectivelySuspended) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SawariCoralSurface,
                            border = BorderStroke(1.dp, SawariCoral),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Warning, contentDescription = null, tint = SawariCoral, modifier = Modifier.size(18.dp))
                                Text(
                                    text = strings.tr(
                                        "Account Suspended — Finish your active ride safely. Your Duty Pass is paused.",
                                        "खाता निलंबित — अपनी सक्रिय राइड सुरक्षित पूरी करें। आपका ड्यूटी पास रोका गया है।"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariCoral
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Latest Captain Challenge Card (hidden automatically once expired)
        if (homeChallengeSelection.hasVisibleCard) {
            item(key = "captain_latest_challenge_card") {
                CaptainHomeLatestChallengeCard(
                    latestChallenge = latestActiveChallenge,
                    joinedProgress = latestJoinedProgress,
                    isCaptainOnDuty = captain.onlineActive,
                    nowMillis = effectiveNowMillis,
                    isBusy = isBusy,
                    onAcceptChallenge = onAcceptChallenge,
                    onOpenAllChallenges = onOpenChallenges
                )
            }
        }

        // 4a. Extra Earning Orders Banner (Scheduled Rides • Parcel Delivery • Rentals/Outstation)
        if (featureConfig.scheduledRidesEnabled || featureConfig.parcelDeliveryEnabled || featureConfig.rentalsOutstationEnabled) {
            item(key = "captain_service_orders_banner") {
                CaptainServiceOrdersBanner(
                    openScheduledCount = openScheduledCount,
                    openParcelCount = openParcelCount,
                    openRentalCount = openRentalCount,
                    scheduledEnabled = featureConfig.scheduledRidesEnabled,
                    parcelEnabled = featureConfig.parcelDeliveryEnabled,
                    rentalEnabled = featureConfig.rentalsOutstationEnabled,
                    onOpenServiceOrders = onOpenServiceOrders
                )
            }
        }

        // 4b. Spin and Win Promotional Banner (STRICTLY hidden when Firebase Captain Spin & Win flag is false)
        if (spinAndWinEnabled) {
            item(key = "captain_home_spin_and_win_banner") {
                Surface(
                    onClick = onOpenSpinAndWin,
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, SawariAmber.copy(alpha = 0.85f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("captain_home_spin_and_win_banner")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF7C2D12),
                                        Color(0xFFB45309),
                                        Color(0xFFD97706)
                                    )
                                )
                            )
                            .padding(horizontal = 12.dp, vertical = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFDE047).copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = strings.tr("Captain Spin and Win", "कैप्टन स्पिन एंड विन"),
                                    tint = Color(0xFFFDE047),
                                    modifier = Modifier.size(23.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE047),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = strings.tr("Spin & Win Cash!", "स्पिन करें और कैश जीतें!"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = if (freeSpinsRemaining > 0) {
                                        strings.tr(
                                            "$freeSpinsRemaining Free Spins ready • Win up to ₹20!",
                                            "$freeSpinsRemaining मुफ़्त स्पिन उपलब्ध • ₹20 तक जीतें!"
                                        )
                                    } else {
                                        strings.tr(
                                            "Spin for ₹2 & win up to ₹20 instant cash!",
                                            "₹2 में स्पिन करें और तुरंत ₹20 तक कैश जीतें!"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFFFEF3C7),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = Color(0xFFFACC15)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = strings.tr("SPIN", "स्पिन"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFF0F172A),
                                        fontWeight = FontWeight.Black,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = strings.tr("Open Captain Spin and Win", "कैप्टन स्पिन एंड विन खोलें"),
                                        tint = Color(0xFF0F172A),
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4c. Firebase-Gated Captain Home AdMob Banner (STRICTLY hidden & uninitialized when captain banner flag is false)
        if (adMobSettings?.canShowHomeBanner == true) {
            item(key = "captain_home_admob_banner") {
                SawariAdMobBannerCard(
                    settings = adMobSettings,
                    testTagPrefix = "captain_home_admob_banner"
                )
            }
        }

        // 5. Admin-Configured Promotional Banners Section
        item(key = "captain_promo_banners_section") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Campaign,
                            contentDescription = null,
                            tint = SawariAmberDark,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.promoBannersTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    if (activeCaptainBanners.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = SawariAmberSurface
                        ) {
                            Text(
                                text = strings.tr("${activeCaptainBanners.size} Live", "${activeCaptainBanners.size} लाइव"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariAmberDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (activeCaptainBanners.isNotEmpty()) {
                    SawariBannerAdSlot(
                        bannerAds = bannerAds,
                        screenTarget = BANNER_TARGET_CAPTAIN,
                        bannerHeight = 144.dp,
                        modifier = Modifier.testTag("captain_home_promo_banners")
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_home_promo_banners_placeholder")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(SawariAmberSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Campaign,
                                    contentDescription = null,
                                    tint = SawariAmberDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.tr("Captain Offers & Announcements", "कैप्टन ऑफ़र और सूचनाएं"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = strings.tr(
                                        "Promotional banners and bonus announcements from Sawari Admin appear here automatically.",
                                        "सवारी एडमिन के प्रमोशनल बैनर और बोनस सूचनाएं यहां अपने आप दिखेंगी।"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "captain_home_bottom_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CaptainHomeLatestChallengeCard(
    latestChallenge: RideChallenge?,
    joinedProgress: CaptainChallengeProgress?,
    isCaptainOnDuty: Boolean,
    nowMillis: Long,
    isBusy: Boolean,
    onAcceptChallenge: (RideChallenge) -> Unit,
    onOpenAllChallenges: () -> Unit
) {
    val strings = LocalSawariStrings.current
    when {
        // Accepted Challenge: show live status with a slim progress bar line
        joinedProgress != null -> {
            val isCompleted = joinedProgress.isCompleted
            val isExpired = joinedProgress.isExpired(nowMillis)
            val remainingMs = joinedProgress.remainingMs(nowMillis)
            val progressFraction = joinedProgress.progressFraction()
            val accentColor = when {
                isCompleted -> SawariEmeraldBright
                isExpired -> SawariCoral
                else -> SawariAmberBright
            }
            val statusSurface = when {
                isCompleted -> SawariEmeraldSurface
                isExpired -> SawariCoralSurface
                else -> SawariAmberSurface
            }
            val statusLabel = when {
                isCompleted -> strings.tr("COMPLETED", "पूर्ण")
                isExpired -> strings.tr("EXPIRED", "समाप्त")
                else -> strings.tr("IN PROGRESS", "जारी है")
            }
            val rewardLabelEn = formatChallengeRewardPrimary(
                rewardHours = joinedProgress.rewardHours,
                rewardCashInr = joinedProgress.rewardCashInr,
                isHindi = false
            )
            val rewardLabelHi = formatChallengeRewardPrimary(
                rewardHours = joinedProgress.rewardHours,
                rewardCashInr = joinedProgress.rewardCashInr,
                isHindi = true
            )
            val timeCaption = when {
                isCompleted -> strings.tr(
                    "$rewardLabelEn Unlocked",
                    "$rewardLabelHi अनलॉक"
                )
                isExpired -> strings.tr("Challenge Expired", "चैलेंज समाप्त हो गया")
                remainingMs > 0L -> {
                    val hrs = remainingMs / 3_600_000L
                    val mins = (remainingMs % 3_600_000L) / 60_000L
                    strings.tr(
                        "${hrs}h ${mins}m left • $rewardLabelEn",
                        "${hrs}घं ${mins}मि शेष • $rewardLabelHi"
                    )
                }
                else -> strings.tr(rewardLabelEn, rewardLabelHi)
            }

            Sawari3DGlassCard(
                highlighted = !isExpired,
                accentColor = accentColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenAllChallenges)
                    .testTag("captain_home_latest_challenge_progress_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(statusSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.EmojiEvents,
                                    contentDescription = strings.tr("Active Challenge", "सक्रिय चैलेंज"),
                                    tint = accentColor,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.tr("Latest Challenge", "नवीनतम चैलेंज"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = joinedProgress.title.ifBlank { strings.tr("Captain Ride Challenge", "कैप्टन राइड चैलेंज") },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = statusSurface,
                            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = statusLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    // Slim progress bar line showing exact completion status
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.tr(
                                    "${joinedProgress.completedRides} / ${joinedProgress.targetRides} rides completed",
                                    "${joinedProgress.completedRides} / ${joinedProgress.targetRides} राइड पूरी"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${(progressFraction * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = accentColor,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(ElevatedCard)
                                .testTag("captain_home_challenge_slim_progress_bar")
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (progressFraction > 0f) progressFraction.coerceIn(0.04f, 1f) else 0f)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = timeCaption,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.tr("All Challenges →", "सभी चैलेंज →"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariBlue,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Latest Active Challenge not yet accepted
        latestChallenge != null -> {
            Sawari3DGlassCard(
                highlighted = true,
                accentColor = SawariAmber,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("captain_home_latest_challenge_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(SawariAmberSurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = strings.tr("Latest Challenge", "नवीनतम चैलेंज"),
                                    tint = SawariAmberBright,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.tr("Latest Challenge", "नवीनतम चैलेंज"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariAmberBright,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = latestChallenge.title.ifBlank { strings.tr("Captain Ride Challenge", "कैप्टन राइड चैलेंज") },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = SawariAmberSurface,
                            border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.65f))
                        ) {
                            Text(
                                text = strings.tr("LIVE", "लाइव"),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariAmberBright,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (latestChallenge.description.isNotBlank()) {
                        Text(
                            text = latestChallenge.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(strings.tr("Target", "लक्ष्य"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = strings.tr("${latestChallenge.targetRides} Rides", "${latestChallenge.targetRides} राइड्स"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(strings.tr("Time", "समय"), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(
                                    text = strings.tr(
                                        formatChallengeDurationPrimary(latestChallenge.durationHours, isHindi = false),
                                        formatChallengeDurationPrimary(latestChallenge.durationHours, isHindi = true)
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SawariEmeraldSurface,
                            border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
                            modifier = Modifier.weight(1.35f)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(strings.tr("Reward", "इनाम"), style = MaterialTheme.typography.labelSmall, color = SawariEmeraldBright)
                                Text(
                                    text = strings.tr(
                                        formatChallengeRewardPrimary(latestChallenge.rewardHours, latestChallenge.rewardCashInr, isHindi = false),
                                        formatChallengeRewardPrimary(latestChallenge.rewardHours, latestChallenge.rewardCashInr, isHindi = true)
                                    ),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariEmeraldBright,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    Button(
                        onClick = { onAcceptChallenge(latestChallenge) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCaptainOnDuty) SawariAmber else ElevatedCard,
                            contentColor = if (isCaptainOnDuty) OnAmberText else TextPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("captain_home_accept_latest_challenge_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(7.dp))
                        Text(
                            text = if (isCaptainOnDuty) {
                                strings.tr("Accept & Join Challenge", "स्वीकार करें और जुड़ें")
                            } else {
                                strings.tr("Go On-Duty to Accept", "स्वीकारने के लिए ऑन-ड्यूटी हों")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // No active challenge published right now
        else -> {
            Surface(
                onClick = onOpenAllChallenges,
                shape = RoundedCornerShape(16.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("captain_home_no_challenge_card")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SawariAmberSurface),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = strings.tr("Captain Challenges", "कैप्टन चैलेंज"),
                            tint = SawariAmberBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.tr("Latest Challenge", "नवीनतम चैलेंज"),
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.tr(
                                "No active challenge right now. New ride targets will appear here.",
                                "अभी कोई सक्रिय चैलेंज नहीं है। नए राइड लक्ष्य यहां दिखेंगे।"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = strings.tr("Open Challenges", "चैलेंज खोलें"),
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}
