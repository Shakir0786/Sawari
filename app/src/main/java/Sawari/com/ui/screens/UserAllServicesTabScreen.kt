package Sawari.com.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.TwoWheeler
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import Sawari.com.model.DispatchRequest
import Sawari.com.model.SawariFeatureConfig
import Sawari.com.model.SawariRide
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.SawariLanguage
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberBright
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
import Sawari.com.ui.theme.SawariBlueSurface
import Sawari.com.ui.theme.SawariEmerald
import Sawari.com.ui.theme.SawariEmeraldBright
import Sawari.com.ui.theme.SawariEmeraldSurface
import Sawari.com.ui.theme.TextPrimary
import Sawari.com.ui.theme.TextSecondary

/**
 * Passenger All Services Hub Tab:
 * Displays 4 clear service tabs (Ride, Parcel, Schedule Ride, Rental & Outstation)
 * wired directly to Admin Panel toggles in SawariFeatureConfig.
 * Enabled services are active and clickable; disabled services show "Coming Soon" and are non-clickable.
 */
@Composable
fun UserAllServicesTabScreen(
    featureConfig: SawariFeatureConfig,
    activeRide: SawariRide?,
    activeDispatch: DispatchRequest?,
    activeScheduledCount: Int = 0,
    activeParcelCount: Int = 0,
    activeRentalCount: Int = 0,
    onOpenRideBooking: () -> Unit,
    onOpenParcelDelivery: () -> Unit,
    onOpenScheduledRides: () -> Unit,
    onOpenRentalOutstation: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    val isHindi = strings.language == SawariLanguage.HINDI
    val hasLiveTrip = activeRide != null || activeDispatch != null

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "all_services_header") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = strings.tr("All Sawari Services", "सभी सवारी सेवाएँ"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.testTag("all_services_header_title")
                )
                Text(
                    text = strings.tr(
                        "Choose a service across Bijnor District",
                        "बिजनौर ज़िले में अपनी सवारी या सेवा चुनें"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }

        // Live ride quick shortcut when a trip is already in progress
        if (hasLiveTrip) {
            item(key = "all_services_live_ride_banner") {
                Surface(
                    onClick = onOpenRideBooking,
                    shape = RoundedCornerShape(18.dp),
                    color = SawariEmeraldSurface,
                    border = BorderStroke(1.3.dp, SawariEmerald),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("all_services_live_ride_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.tr("Active Ride Live", "लाइव सवारी जारी है"),
                                style = MaterialTheme.typography.titleSmall,
                                color = SawariEmeraldBright,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = strings.tr(
                                    "Tap to open live map & tracking",
                                    "लाइव मैप और ट्रैकिंग खोलने के लिए टैप करें"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = strings.tr("Open Live Ride", "लाइव राइड खोलें"),
                            tint = SawariEmeraldBright
                        )
                    }
                }
            }
        }

        // 4 Service Tabs Grid (2 x 2) + Full Detail Cards
        item(key = "all_services_grid") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                // 1. Ride (Always active & clickable)
                AllServiceActionCard(
                    title = strings.tr("Ride", "राइड"),
                    subtitle = strings.tr(
                        "Instant Bike, Auto, E-Rickshaw & Car",
                        "तुरंत बाइक, ऑटो, ई-रिक्शा और कार"
                    ),
                    icon = Icons.Rounded.TwoWheeler,
                    accentColor = SawariAmberBright,
                    iconBgColor = SawariAmberSurface,
                    enabled = true,
                    statusBadge = if (hasLiveTrip) {
                        strings.tr("LIVE", "लाइव")
                    } else {
                        strings.tr("Active", "सक्रिय")
                    },
                    onClick = onOpenRideBooking,
                    testTag = "all_service_ride"
                )

                // 2. Parcel (Respects featureConfig.parcelDeliveryEnabled)
                AllServiceActionCard(
                    title = strings.tr("Parcel", "पार्सल"),
                    subtitle = strings.tr(
                        "Fast door-to-door parcel & document delivery",
                        "तेज़ डोर-टू-डोर पार्सल और सामान डिलीवरी"
                    ),
                    icon = Icons.Rounded.LocalShipping,
                    accentColor = SawariEmeraldBright,
                    iconBgColor = SawariEmeraldSurface,
                    enabled = featureConfig.parcelDeliveryEnabled,
                    statusBadge = when {
                        !featureConfig.parcelDeliveryEnabled -> strings.tr("Coming Soon", "जल्द आ रहा है")
                        activeParcelCount > 0 -> if (isHindi) "$activeParcelCount सक्रिय" else "$activeParcelCount active"
                        else -> strings.tr("Active", "सक्रिय")
                    },
                    onClick = onOpenParcelDelivery,
                    testTag = "all_service_parcel"
                )

                // 3. Schedule Ride (Respects featureConfig.scheduledRidesEnabled)
                AllServiceActionCard(
                    title = strings.tr("Schedule Ride", "शेड्यूल राइड"),
                    subtitle = strings.tr(
                        "Book your pickup time & date in advance",
                        "पहले से समय और तारीख चुनकर राइड बुक करें"
                    ),
                    icon = Icons.Rounded.Schedule,
                    accentColor = SawariAmber,
                    iconBgColor = SawariAmberSurface,
                    enabled = featureConfig.scheduledRidesEnabled,
                    statusBadge = when {
                        !featureConfig.scheduledRidesEnabled -> strings.tr("Coming Soon", "जल्द आ रहा है")
                        activeScheduledCount > 0 -> if (isHindi) "$activeScheduledCount सक्रिय" else "$activeScheduledCount active"
                        else -> strings.tr("Active", "सक्रिय")
                    },
                    onClick = onOpenScheduledRides,
                    testTag = "all_service_schedule_ride"
                )

                // 4. Rental & Outstation (Respects featureConfig.rentalsOutstationEnabled)
                AllServiceActionCard(
                    title = strings.tr("Rental & Outstation", "रेंटल और आउटस्टेशन"),
                    subtitle = strings.tr(
                        "Hourly rentals & outstation trips from Bijnor",
                        "घंटे के हिसाब से रेंटल और बाहर की यात्रा"
                    ),
                    icon = Icons.Rounded.Commute,
                    accentColor = SawariBlue,
                    iconBgColor = SawariBlueSurface,
                    enabled = featureConfig.rentalsOutstationEnabled,
                    statusBadge = when {
                        !featureConfig.rentalsOutstationEnabled -> strings.tr("Coming Soon", "जल्द आ रहा है")
                        activeRentalCount > 0 -> if (isHindi) "$activeRentalCount सक्रिय" else "$activeRentalCount active"
                        else -> strings.tr("Active", "सक्रिय")
                    },
                    onClick = onOpenRentalOutstation,
                    testTag = "all_service_rental_outstation"
                )
            }
        }
    }
}

@Composable
private fun AllServiceActionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    iconBgColor: Color,
    enabled: Boolean,
    statusBadge: String,
    onClick: () -> Unit,
    testTag: String
) {
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(if (enabled) iconBgColor else ElevatedCard),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (enabled) accentColor else TextSecondary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (enabled) TextPrimary else TextSecondary,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (enabled) accentColor.copy(alpha = 0.16f) else ElevatedCard,
                        border = BorderStroke(
                            1.dp,
                            if (enabled) accentColor.copy(alpha = 0.45f) else GlassBorder
                        )
                    ) {
                        Text(
                            text = statusBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (enabled) accentColor else TextSecondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (enabled) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }

    if (enabled) {
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(20.dp),
            color = CharcoalSurface,
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.45f)),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        ) {
            content()
        }
    } else {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = ElevatedCard.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .fillMaxWidth()
                .alpha(0.76f)
                .testTag(testTag)
        ) {
            content()
        }
    }
}
