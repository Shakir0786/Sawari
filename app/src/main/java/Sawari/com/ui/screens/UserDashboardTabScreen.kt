package Sawari.com.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.ActiveCaptain
import Sawari.com.model.AdMobInterfaceSettings
import Sawari.com.model.BANNER_TARGET_USER
import Sawari.com.model.BannerAd
import Sawari.com.model.BijnorLocation
import Sawari.com.model.DispatchRequest
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariRide
import Sawari.com.model.SawariUser
import Sawari.com.model.UserNotificationItem
import Sawari.com.model.UserPromo
import Sawari.com.model.filterActiveBannerAdsForScreen
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.components.SawariAdMobBannerCard
import Sawari.com.ui.components.SawariBannerAdSlot
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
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
 * Passenger Home Tab:
 * - Real-time user location with live GPS pulse & 1-tap refresh
 * - Active ride / dispatch quick tracker banner (if a trip is ongoing)
 * - Quick summary row (Sawari Wallet & Ride History)
 * - Admin-configured promotional banners (+ live promo offers)
 * - Real-time active notifications center with read & dismiss actions
 */
@Composable
fun UserDashboardTabScreen(
    user: SawariUser,
    pickupLocation: BijnorLocation,
    onlineCaptains: List<ActiveCaptain>,
    activeRide: SawariRide?,
    activeDispatch: DispatchRequest?,
    bannerAds: List<BannerAd>,
    userPromos: List<UserPromo>,
    notifications: List<UserNotificationItem>,
    unreadSupportCount: Int,
    spinAndWinEnabled: Boolean = false,
    freeSpinsRemaining: Int = 0,
    adMobSettings: AdMobInterfaceSettings? = null,
    onRefreshGps: () -> Unit,
    onOpenBookRide: () -> Unit,
    onOpenWallet: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSpinAndWin: () -> Unit = {},
    onOpenSupport: () -> Unit,
    onWelcomeBonusExpired: () -> Unit,
    onMarkNotificationRead: (String) -> Unit,
    onDismissNotification: (String) -> Unit,
    featureConfig: SawariFeatureConfig = SawariFeatureConfig(),
    activeScheduledCount: Int = 0,
    activeParcelCount: Int = 0,
    activeRentalCount: Int = 0,
    onOpenScheduledRides: () -> Unit = {},
    onOpenParcelDelivery: () -> Unit = {},
    onOpenRentalOutstation: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    val dateFmt = remember { SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()) }
    val activeUserBanners = remember(bannerAds) {
        filterActiveBannerAdsForScreen(bannerAds, BANNER_TARGET_USER)
    }
    val activePromos = remember(userPromos) { userPromos.filter { it.isActive } }
    val unreadNotifCount = remember(notifications) { notifications.count { !it.isRead } }

    val pulseTransition = rememberInfiniteTransition(label = "gps_pulse")
    val gpsPulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gps_pulse_alpha"
    )

    val cleanLocationLabel = remember(pickupLocation) {
        BijnorGeoFence.sanitizeLocationLabel(
            pickupLocation.displayName,
            pickupLocation.lat,
            pickupLocation.lng,
            true
        )
    }
    val cleanSubAddress = remember(pickupLocation, cleanLocationLabel) {
        pickupLocation.displayName.takeIf { it.isNotBlank() && it != cleanLocationLabel }
            ?: strings.geoFencedBadge
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("user_home_dashboard_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Live Active Ride / Searching Banner (if ongoing)
        if (activeRide != null || activeDispatch != null) {
            item(key = "active_ride_alert") {
                val statusLabel = when {
                    activeRide != null -> when (RideStatus.fromRaw(activeRide.status)) {
                        RideStatus.AWAITING_PAYMENT -> strings.paymentSummaryTitle
                        RideStatus.REACHED_DROP -> strings.reachedDropLocation
                        RideStatus.ONGOING -> strings.rideInProgress
                        RideStatus.COMPLETED -> strings.rateYourCaptainTitle
                        else -> if (activeRide.arrivedAtPickupAt > 0L) strings.captainAtPickup else strings.captainArriving
                    }
                    else -> "${strings.searchingNearbyPrefix} ${strings.captainsSuffix}"
                }
                Sawari3DGlassCard(
                    highlighted = true,
                    accentColor = SawariEmerald,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_active_ride_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenBookRide)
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
                                    contentDescription = "Active Ride",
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
                                    text = activeRide?.dropAddress?.ifBlank { "Tap to view live map" }
                                        ?: activeDispatch?.dropAddress?.ifBlank { "Tap to view live map" }
                                        ?: "Tap to view live map",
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
                                contentDescription = "Open Live Ride",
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

        // 2. Real-Time User Location Hero Card
        item(key = "live_location_card") {
            Sawari3DGlassCard(
                highlighted = true,
                accentColor = SawariAmber,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_live_location_card")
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
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .alpha(gpsPulseAlpha)
                                    .clip(CircleShape)
                                    .background(SawariEmerald)
                            )
                            Text(
                                text = strings.liveLocationTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = SawariAmberDark,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = SawariEmeraldSurface,
                            border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "${onlineCaptains.size} ${strings.captainsOnlineSuffix}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
                                .background(SawariAmberSurface),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocationOn,
                                contentDescription = "Current Location",
                                tint = SawariAmberDark,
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
                                modifier = Modifier.testTag("home_live_location_name")
                            )
                            Text(
                                text = cleanSubAddress,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "GPS: %.5f, %.5f",
                                    pickupLocation.lat,
                                    pickupLocation.lng
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariBlue,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.testTag("home_live_location_coords")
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
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("home_refresh_gps_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GpsFixed,
                                contentDescription = strings.refreshLocationAction,
                                tint = SawariBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.refreshLocationAction,
                                style = MaterialTheme.typography.labelLarge,
                                color = SawariBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onOpenBookRide,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariAmber,
                                contentColor = OnAmberText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("home_book_ride_cta")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.bookARideTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }

        // 3. Quick Summary Row (Sawari Wallet + Ride History)
        item(key = "wallet_quick_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    onClick = onOpenWallet,
                    shape = RoundedCornerShape(16.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_wallet_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = strings.mySawariWallet,
                                tint = SawariEmerald,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.navWalletTab,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = user.formattedWalletBalance,
                            style = MaterialTheme.typography.titleLarge,
                            color = SawariEmerald,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Usable for rides",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }

                Surface(
                    onClick = onOpenHistory,
                    shape = RoundedCornerShape(16.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_rides_summary_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = strings.navRideHistoryTab,
                                tint = SawariBlue,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.navRideHistoryTab,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Text(
                            text = "${user.totalRides} Rides",
                            style = MaterialTheme.typography.titleLarge,
                            color = SawariBlue,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Tap for trip receipts",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }

        // 3a. More Sawari Services (Scheduled Ride • Send Parcel • Rentals & Outstation) — gated by Firebase appConfig/featureSettings
        if (featureConfig.scheduledRidesEnabled || featureConfig.parcelDeliveryEnabled || featureConfig.rentalsOutstationEnabled) {
            item(key = "more_sawari_services") {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "More Sawari Services",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (featureConfig.scheduledRidesEnabled) {
                            Surface(
                                onClick = onOpenScheduledRides,
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_service_scheduled_ride")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SawariAmberSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Schedule, contentDescription = "Schedule Ride", tint = SawariAmberDark, modifier = Modifier.size(20.dp))
                                    }
                                    Text(
                                        text = "Schedule",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (activeScheduledCount > 0) "$activeScheduledCount active" else "Book ahead",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (activeScheduledCount > 0) SawariAmberDark else TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (featureConfig.parcelDeliveryEnabled) {
                            Surface(
                                onClick = onOpenParcelDelivery,
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_service_parcel_delivery")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SawariEmeraldSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.LocalShipping, contentDescription = "Send Parcel", tint = SawariEmerald, modifier = Modifier.size(20.dp))
                                    }
                                    Text(
                                        text = "Parcel",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (activeParcelCount > 0) "$activeParcelCount active" else "Fast drop",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (activeParcelCount > 0) SawariEmerald else TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (featureConfig.rentalsOutstationEnabled) {
                            Surface(
                                onClick = onOpenRentalOutstation,
                                shape = RoundedCornerShape(16.dp),
                                color = CharcoalSurface,
                                border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_service_rental_outstation")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(SawariBlueSurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Commute, contentDescription = "Rentals and Outstation", tint = SawariBlue, modifier = Modifier.size(20.dp))
                                    }
                                    Text(
                                        text = "Rentals",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (activeRentalCount > 0) "$activeRentalCount active" else "Outstation",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (activeRentalCount > 0) SawariBlue else TextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3b. Spin and Win Promotional Banner (STRICTLY hidden when backend flag spin_and_win_enabled is false)
        if (spinAndWinEnabled) {
            item(key = "home_spin_and_win_banner") {
                Surface(
                    onClick = onOpenSpinAndWin,
                    shape = RoundedCornerShape(18.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.5.dp, SawariAmber.copy(alpha = 0.85f)),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_spin_and_win_banner")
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
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(50.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFDE047).copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Casino,
                                    contentDescription = "Spin and Win",
                                    tint = Color(0xFFFDE047),
                                    modifier = Modifier.size(28.dp)
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE047),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Spin & Win Cash!",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = Color.White,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = if (freeSpinsRemaining > 0) {
                                        "$freeSpinsRemaining Free Spins ready • Win up to ₹20 straight to your Wallet!"
                                    } else {
                                        "Spin for ₹2 from Wallet & win up to ₹20 instant cash!"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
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
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "SPIN",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color(0xFF0F172A),
                                        fontWeight = FontWeight.Black
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = "Open Spin and Win",
                                        tint = Color(0xFF0F172A),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Locked Welcome Bonus Card (auto-hidden once unlocked or expired)
        if (user.hasActiveLockedBonus()) {
            item(key = "home_welcome_bonus") {
                LockedWelcomeBonusBannerCard(
                    user = user,
                    onExpired = onWelcomeBonusExpired
                )
            }
        }

        // 4b. Firebase-Gated User Home AdMob Banner (STRICTLY hidden & uninitialized when user banner flag is false)
        if (adMobSettings?.canShowHomeBanner == true) {
            item(key = "user_home_admob_banner") {
                SawariAdMobBannerCard(
                    settings = adMobSettings,
                    testTagPrefix = "user_home_admob_banner"
                )
            }
        }

        // 5. Admin-Configured Promotional Banners Section
        item(key = "promo_banners_section") {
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
                    if (activeUserBanners.isNotEmpty()) {
                        Surface(
                            shape = CircleShape,
                            color = SawariAmberSurface
                        ) {
                            Text(
                                text = "${activeUserBanners.size} Live",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariAmberDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                if (activeUserBanners.isNotEmpty()) {
                    SawariBannerAdSlot(
                        bannerAds = bannerAds,
                        screenTarget = BANNER_TARGET_USER,
                        bannerHeight = 148.dp,
                        modifier = Modifier.testTag("home_admin_promo_banners")
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("home_promo_banners_placeholder")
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
                                    text = "Admin Promotional Banners",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Live district offers and announcements configured by Sawari Admin appear here automatically.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }

                // Active Promo Codes strip (if Admin has configured ride promos)
                if (activePromos.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        activePromos.forEach { promo ->
                            Surface(
                                onClick = onOpenBookRide,
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.55f)),
                                modifier = Modifier.testTag("home_promo_chip_${promo.code}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalOffer,
                                        contentDescription = null,
                                        tint = SawariAmberDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text(
                                            text = promo.code,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = SawariAmberDark,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = promo.summaryLabel(),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Active Notifications Center Header
        item(key = "notifications_header") {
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
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = SawariBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = strings.activeNotificationsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                val totalBadge = unreadNotifCount + unreadSupportCount
                if (totalBadge > 0) {
                    Surface(
                        shape = CircleShape,
                        color = SawariCoral
                    ) {
                        Text(
                            text = "$totalBadge New",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }
        }

        // Unread Support Replies Alert (if any)
        if (unreadSupportCount > 0) {
            item(key = "unread_support_alert") {
                Surface(
                    onClick = onOpenSupport,
                    shape = RoundedCornerShape(16.dp),
                    color = SawariCoralSurface,
                    border = BorderStroke(1.2.dp, SawariCoral.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_support_notification_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SupportAgent,
                            contentDescription = "Support Alert",
                            tint = SawariCoral,
                            modifier = Modifier.size(24.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "New Support Reply ($unreadSupportCount)",
                                style = MaterialTheme.typography.titleSmall,
                                color = SawariCoral,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Tap to open Help & Support and view replies on your tickets.",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = "Open Support",
                            tint = SawariCoral,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Live Firebase Notifications List or Empty State
        if (notifications.isEmpty() && unreadSupportCount == 0) {
            item(key = "notifications_empty") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_notifications_empty")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsNone,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(30.dp)
                        )
                        Text(
                            text = strings.noActiveNotificationsTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.noActiveNotificationsBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(notifications, key = { it.id }) { notif ->
                val accent = when {
                    notif.type.contains("cancel", ignoreCase = true) -> SawariCoral
                    notif.type.contains("referral", ignoreCase = true) || notif.type.contains("spin", ignoreCase = true) -> SawariAmberDark
                    notif.type.contains("complete", ignoreCase = true) || notif.type.contains("accept", ignoreCase = true) -> SawariEmerald
                    else -> SawariBlue
                }
                val iconBg = when (accent) {
                    SawariCoral -> SawariCoralSurface
                    SawariAmberDark -> SawariAmberSurface
                    SawariEmerald -> SawariEmeraldSurface
                    else -> SawariBlueSurface
                }

                Surface(
                    onClick = {
                        if (!notif.isRead) onMarkNotificationRead(notif.id)
                        when {
                            notif.type.contains("referral", ignoreCase = true) || notif.type.contains("spin", ignoreCase = true) -> onOpenWallet()
                            notif.rideId.isNotBlank() && (activeRide?.id == notif.rideId) -> onOpenBookRide()
                        }
                    },
                    shape = RoundedCornerShape(16.dp),
                    color = if (notif.isRead) CharcoalSurface else ElevatedCard,
                    border = BorderStroke(
                        width = if (notif.isRead) 1.dp else 1.25.dp,
                        color = if (notif.isRead) GlassBorder else accent.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_notification_item_${notif.id}")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(iconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (notif.type.contains("ride", ignoreCase = true)) {
                                    Icons.Rounded.DirectionsCar
                                } else {
                                    Icons.Rounded.NotificationsActive
                                },
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!notif.isRead) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                }
                                Text(
                                    text = notif.title.ifBlank { "Sawari Update" },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (notif.body.isNotBlank()) {
                                Text(
                                    text = notif.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            if (notif.createdAt > 0L) {
                                Text(
                                    text = dateFmt.format(Date(notif.createdAt)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary.copy(alpha = 0.85f)
                                )
                            }
                        }
                        IconButton(
                            onClick = { onDismissNotification(notif.id) },
                            modifier = Modifier.testTag("dismiss_notification_${notif.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss notification",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        item(key = "home_bottom_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }
}
