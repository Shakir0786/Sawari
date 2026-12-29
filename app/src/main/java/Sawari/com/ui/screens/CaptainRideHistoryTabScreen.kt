package Sawari.com.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.ads.nativead.NativeAd
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.AdMobInterfaceSettings
import Sawari.com.model.ParcelDeliveryOrder
import Sawari.com.model.ParcelSettingsConfig
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariRide
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.VehicleType
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.components.SawariAdMobBannerCard
import Sawari.com.ui.components.SawariAdMobNativeAdCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.localizedName
import Sawari.com.ui.i18n.tr
import Sawari.com.ui.theme.CharcoalSurface
import Sawari.com.ui.theme.ElevatedCard
import Sawari.com.ui.theme.GlassBorder
import Sawari.com.ui.theme.ObsidianBg
import Sawari.com.ui.theme.OnAmberText
import Sawari.com.ui.theme.SawariAmber
import Sawari.com.ui.theme.SawariAmberDark
import Sawari.com.ui.theme.SawariAmberSurface
import Sawari.com.ui.theme.SawariBlue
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

private enum class CaptainHistoryCategory {
    RIDES,
    PARCELS
}

private enum class CaptainHistoryFilter {
    ALL,
    COMPLETED,
    CANCELLED
}

/**
 * Captain Ride History Tab displaying complete completed & cancelled trip history,
 * Captain earning/tip KPIs, quick link to full Analytics, status filters, and per-ride support.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CaptainRideHistoryTabScreen(
    captainRides: List<SawariRide>,
    captainParcelHistory: List<ParcelDeliveryOrder> = emptyList(),
    parcelSettings: ParcelSettingsConfig = ParcelSettingsConfig(),
    parcelDeliveryEnabled: Boolean = true,
    onOpenSupport: (SawariRide) -> Unit,
    onOpenAnalytics: () -> Unit,
    onSearchRides: () -> Unit,
    onOpenParcelOrders: () -> Unit = {},
    nativeAd: NativeAd? = null,
    nativeAdEnabled: Boolean = false,
    adMobSettings: AdMobInterfaceSettings? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalSawariStrings.current
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()) }
    var selectedFilter by remember { mutableStateOf(CaptainHistoryFilter.ALL) }

    val historyRides = remember(captainRides) {
        captainRides.filter {
            it.status == RideStatus.COMPLETED.wireValue || it.status == RideStatus.CANCELLED.wireValue
        }.sortedByDescending { maxOf(it.updatedAt, it.createdAt) }
    }
    var selectedCategory by remember(parcelDeliveryEnabled) {
        mutableStateOf(
            if (parcelDeliveryEnabled && historyRides.isEmpty() && captainParcelHistory.isNotEmpty()) {
                CaptainHistoryCategory.PARCELS
            } else {
                CaptainHistoryCategory.RIDES
            }
        )
    }
    val effectiveCategory = if (parcelDeliveryEnabled) selectedCategory else CaptainHistoryCategory.RIDES

    val completedRides = remember(historyRides) {
        historyRides.filter { it.status == RideStatus.COMPLETED.wireValue }
    }
    val cancelledRides = remember(historyRides) {
        historyRides.filter { it.status == RideStatus.CANCELLED.wireValue }
    }
    val totalEarnedInr = remember(completedRides) {
        completedRides.sumOf { it.netSettledCaptainEarningInr }
    }
    val totalTipsInr = remember(completedRides) {
        completedRides.sumOf { it.tipInr.coerceAtLeast(0L) }
    }

    val visibleRides = remember(historyRides, completedRides, cancelledRides, selectedFilter) {
        when (selectedFilter) {
            CaptainHistoryFilter.ALL -> historyRides
            CaptainHistoryFilter.COMPLETED -> completedRides
            CaptainHistoryFilter.CANCELLED -> cancelledRides
        }
    }

    val deliveredParcels = remember(captainParcelHistory) {
        captainParcelHistory.filter {
            it.status == ServiceBookingStatus.DELIVERED.wireValue ||
                it.status == ServiceBookingStatus.COMPLETED.wireValue
        }
    }
    val cancelledParcels = remember(captainParcelHistory) {
        captainParcelHistory.filter { it.status == ServiceBookingStatus.CANCELLED.wireValue }
    }
    val totalParcelNetEarnedInr = remember(deliveredParcels, parcelSettings) {
        deliveredParcels.sumOf { parcel ->
            if (parcel.captainEarningInr > 0L) parcel.captainEarningInr
            else parcel.effectiveCaptainEarningInr(parcelSettings)
        }
    }
    val totalParcelCashCollectedInr = remember(deliveredParcels) {
        deliveredParcels.sumOf { it.fareInr.coerceAtLeast(0L) }
    }
    val visibleParcels = remember(captainParcelHistory, deliveredParcels, cancelledParcels, selectedFilter) {
        when (selectedFilter) {
            CaptainHistoryFilter.ALL -> captainParcelHistory
            CaptainHistoryFilter.COMPLETED -> deliveredParcels
            CaptainHistoryFilter.CANCELLED -> cancelledParcels
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .testTag("captain_ride_history_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Rides | Parcels Mode Switcher (hidden completely when Parcel service is disabled by Admin)
        if (parcelDeliveryEnabled) {
        item(key = "captain_history_category_tabs") {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CharcoalSurface,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val ridesSelected = selectedCategory == CaptainHistoryCategory.RIDES
                    Surface(
                        onClick = { selectedCategory = CaptainHistoryCategory.RIDES },
                        shape = RoundedCornerShape(10.dp),
                        color = if (ridesSelected) SawariAmberSurface else Color.Transparent,
                        border = if (ridesSelected) BorderStroke(1.dp, SawariAmber.copy(alpha = 0.65f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("captain_history_mode_rides")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DirectionsCar,
                                contentDescription = null,
                                tint = if (ridesSelected) SawariAmberDark else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.tr("Rides (${historyRides.size})", "राइड्स (${historyRides.size})"),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (ridesSelected) SawariAmberDark else TextSecondary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    val parcelsSelected = selectedCategory == CaptainHistoryCategory.PARCELS
                    Surface(
                        onClick = { selectedCategory = CaptainHistoryCategory.PARCELS },
                        shape = RoundedCornerShape(10.dp),
                        color = if (parcelsSelected) SawariEmeraldSurface else Color.Transparent,
                        border = if (parcelsSelected) BorderStroke(1.dp, SawariEmerald.copy(alpha = 0.65f)) else null,
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("captain_history_mode_parcels")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = if (parcelsSelected) SawariEmeraldBright else TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = strings.tr("Parcels (${captainParcelHistory.size})", "पार्सल (${captainParcelHistory.size})"),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (parcelsSelected) SawariEmeraldBright else TextSecondary,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
        }

        if (effectiveCategory == CaptainHistoryCategory.PARCELS) {
            // Parcel Delivery Summary Card
            item(key = "captain_parcel_history_summary") {
                Sawari3DGlassCard(
                    highlighted = true,
                    accentColor = SawariEmerald,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = SawariEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.tr("Parcel Delivery History", "पार्सल डिलीवरी इतिहास"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CaptainHistoryKpiTile(
                                label = strings.tr("Delivered", "डिलीवर"),
                                value = "${deliveredParcels.size}",
                                accent = SawariEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            CaptainHistoryKpiTile(
                                label = strings.tr("Net Earned", "शुद्ध कमाई"),
                                value = "₹$totalParcelNetEarnedInr",
                                accent = SawariAmberDark,
                                modifier = Modifier.weight(1f)
                            )
                            CaptainHistoryKpiTile(
                                label = strings.tr("Cash Collected", "नकद लिया"),
                                value = "₹$totalParcelCashCollectedInr",
                                accent = SawariBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Compact Single-Line Parcel Status Filter Pills
            item(key = "captain_parcel_history_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CaptainHistoryFilterPill(
                        label = strings.tr("All (${captainParcelHistory.size})", "सभी (${captainParcelHistory.size})"),
                        selected = selectedFilter == CaptainHistoryFilter.ALL,
                        accentColor = SawariAmberDark,
                        accentSurface = SawariAmberSurface,
                        onClick = { selectedFilter = CaptainHistoryFilter.ALL },
                        testTag = "captain_parcel_history_filter_all"
                    )
                    CaptainHistoryFilterPill(
                        label = strings.tr("Delivered (${deliveredParcels.size})", "डिलीवर (${deliveredParcels.size})"),
                        selected = selectedFilter == CaptainHistoryFilter.COMPLETED,
                        accentColor = SawariEmeraldBright,
                        accentSurface = SawariEmeraldSurface,
                        onClick = { selectedFilter = CaptainHistoryFilter.COMPLETED },
                        testTag = "captain_parcel_history_filter_delivered"
                    )
                    CaptainHistoryFilterPill(
                        label = "${strings.cancelledStatus} (${cancelledParcels.size})",
                        selected = selectedFilter == CaptainHistoryFilter.CANCELLED,
                        accentColor = SawariCoral,
                        accentSurface = SawariCoralSurface,
                        onClick = { selectedFilter = CaptainHistoryFilter.CANCELLED },
                        testTag = "captain_parcel_history_filter_cancelled"
                    )
                }
            }

            if (visibleParcels.isEmpty()) {
                item(key = "captain_parcel_history_empty") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_parcel_history_empty_card")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = SawariEmerald,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = strings.tr("No parcel deliveries yet", "अभी कोई पार्सल डिलीवरी नहीं"),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.tr(
                                    "Delivered and cancelled parcel orders with cash collection and net earnings will appear here.",
                                    "नकद संग्रह और शुद्ध कमाई के साथ डिलीवर और रद्द किए गए पार्सल ऑर्डर यहाँ दिखेंगे।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                            Button(
                                onClick = onOpenParcelOrders,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SawariEmerald,
                                    contentColor = MaterialTheme.colorScheme.onSecondary
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("captain_parcel_history_open_orders_button")
                            ) {
                                Text(strings.tr("View Parcel Orders", "पार्सल ऑर्डर देखें"), fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            } else {
                itemsIndexed(visibleParcels, key = { _, parcel -> "parcel_${parcel.id}" }) { _, parcel ->
                    val isCancelled = parcel.status == ServiceBookingStatus.CANCELLED.wireValue
                    val statusAccent = if (isCancelled) SawariCoral else SawariEmerald
                    val statusBg = if (isCancelled) SawariCoralSurface else SawariEmeraldSurface
                    val ts = maxOf(parcel.updatedAt, parcel.createdAt)
                    val baseFare = if (parcel.baseFareDeductedInr > 0L) {
                        parcel.baseFareDeductedInr
                    } else {
                        parcel.effectiveBaseFareInr(parcelSettings)
                    }
                    val netEarning = if (parcel.captainEarningInr > 0L) {
                        parcel.captainEarningInr
                    } else {
                        parcel.effectiveCaptainEarningInr(parcelSettings)
                    }

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CharcoalSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("captain_parcel_history_item_${parcel.id}")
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
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (ts > 0L) dateFmt.format(Date(ts)) else strings.tr("Parcel Delivery", "पार्सल डिलीवरी"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "${parcel.itemCategory} • ${VehicleType.fromRaw(parcel.vehicleType).localizedName(strings.language)} • ${parcel.effectiveWeightLabel} • ${String.format(Locale.US, "%.1f", parcel.distanceKm)} ${strings.tr("km", "किमी")}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = statusBg,
                                    border = BorderStroke(1.dp, statusAccent.copy(alpha = 0.45f))
                                ) {
                                    Text(
                                        text = if (isCancelled) strings.cancelledStatus else strings.tr("Delivered", "डिलीवर"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusAccent,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(SawariEmerald)
                                    )
                                    Text(
                                        text = parcel.pickupAddress,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(SawariCoral)
                                    )
                                    Text(
                                        text = parcel.dropAddress,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (!isCancelled) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FlowRow(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        CaptainHistoryBadge(
                                            text = if (parcel.isPaidOnline) strings.tr("Online Paid", "ऑनलाइन भुगतान") else strings.tr("Cash", "नकद"),
                                            color = if (parcel.isPaidOnline) SawariBlue else SawariAmberDark
                                        )
                                        val feeCut = if (parcel.isPaidOnline) {
                                            parcel.sawariCommissionInr.coerceAtLeast(0L)
                                        } else {
                                            baseFare.coerceAtLeast(0L)
                                        }
                                        if (feeCut > 0L) {
                                            CaptainHistoryBadge(strings.tr("Fee -₹$feeCut", "शुल्क -₹$feeCut"), SawariCoral)
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "+₹$netEarning",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontSize = 18.sp,
                                            color = SawariEmerald,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = strings.tr("Earned", "कमाई"),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 10.sp,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = GlassBorder)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.tr(
                                        "Sender: ${parcel.senderName.ifBlank { "Customer" }} • Receiver: ${parcel.receiverName.ifBlank { "Receiver" }}",
                                        "भेजने वाला: ${parcel.senderName.ifBlank { "ग्राहक" }} • प्राप्तकर्ता: ${parcel.receiverName.ifBlank { "प्राप्तकर्ता" }}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (parcel.dimensionsLabel.isNotBlank()) {
                                    Text(
                                        text = parcel.dimensionsLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariAmberDark,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Earnings & Trip Summary Card
            item(key = "captain_history_summary") {
                Sawari3DGlassCard(
                    highlighted = true,
                    accentColor = SawariEmerald,
                    modifier = Modifier.fillMaxWidth()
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
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = SawariEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = strings.pastRidesLabel,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Surface(
                                onClick = onOpenAnalytics,
                                shape = RoundedCornerShape(10.dp),
                                color = SawariAmberSurface.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.65f)),
                                modifier = Modifier.testTag("captain_history_open_analytics_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.BarChart,
                                        contentDescription = null,
                                        tint = SawariAmberDark,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = strings.analyticsTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariAmberDark,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CaptainHistoryKpiTile(
                                label = strings.completedStatus,
                                value = "${completedRides.size}",
                                accent = SawariEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            CaptainHistoryKpiTile(
                                label = strings.tr("Total Earned", "कुल कमाई"),
                                value = "₹$totalEarnedInr",
                                accent = SawariAmberDark,
                                modifier = Modifier.weight(1f)
                            )
                            CaptainHistoryKpiTile(
                                label = strings.tr("Tips Earned", "टिप कमाई"),
                                value = "₹$totalTipsInr",
                                accent = SawariBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Firebase-Gated Ride History Banner Ad below Past Rides card and above All/Completed/Cancelled tabs
            if (adMobSettings?.canShowHistoryBanner == true) {
                item(key = "captain_history_admob_banner") {
                    SawariAdMobBannerCard(
                        settings = adMobSettings,
                        isEnabled = true,
                        adUnitIdOverride = adMobSettings.effectiveHistoryBannerAdUnitId,
                        testTagPrefix = "captain_history_admob_banner"
                    )
                }
            }

            // Compact Single-Line Ride Status Filter Pills
            item(key = "captain_history_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CaptainHistoryFilterPill(
                        label = strings.tr("All (${historyRides.size})", "सभी (${historyRides.size})"),
                        selected = selectedFilter == CaptainHistoryFilter.ALL,
                        accentColor = SawariAmberDark,
                        accentSurface = SawariAmberSurface,
                        onClick = { selectedFilter = CaptainHistoryFilter.ALL },
                        testTag = "captain_history_filter_all"
                    )
                    CaptainHistoryFilterPill(
                        label = "${strings.completedStatus} (${completedRides.size})",
                        selected = selectedFilter == CaptainHistoryFilter.COMPLETED,
                        accentColor = SawariEmeraldBright,
                        accentSurface = SawariEmeraldSurface,
                        onClick = { selectedFilter = CaptainHistoryFilter.COMPLETED },
                        testTag = "captain_history_filter_completed"
                    )
                    CaptainHistoryFilterPill(
                        label = "${strings.cancelledStatus} (${cancelledRides.size})",
                        selected = selectedFilter == CaptainHistoryFilter.CANCELLED,
                        accentColor = SawariCoral,
                        accentSurface = SawariCoralSurface,
                        onClick = { selectedFilter = CaptainHistoryFilter.CANCELLED },
                        testTag = "captain_history_filter_cancelled"
                    )
                }
            }

        if (visibleRides.isEmpty()) {
            item(key = "captain_history_empty") {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("captain_history_empty_card")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            tint = SawariEmerald,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = strings.rideHistoryEmptyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = strings.tr(
                                "Completed and cancelled trips with earnings, tips, and settlement details will appear here.",
                                "कमाई, टिप और सेटलमेंट विवरण के साथ पूरी और रद्द की गई राइड्स यहाँ दिखेंगी।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Button(
                            onClick = onSearchRides,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SawariAmber,
                                contentColor = OnAmberText
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("captain_history_search_rides_button")
                        ) {
                            Text(strings.navSearchRideTab, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
            if (nativeAdEnabled && nativeAd != null) {
                item(key = "captain_history_native_ad_empty") {
                    SawariAdMobNativeAdCard(
                        nativeAd = nativeAd,
                        isEnabled = true,
                        testTag = "captain_history_native_ad"
                    )
                }
            }
        } else {
            val nativeInsertAfterIndex = if (visibleRides.size >= 2) 1 else 0
            itemsIndexed(visibleRides, key = { _, ride -> ride.id }) { index, ride ->
                val isCancelled = ride.status == RideStatus.CANCELLED.wireValue
                val statusAccent = if (isCancelled) SawariCoral else SawariEmerald
                val statusBg = if (isCancelled) SawariCoralSurface else SawariEmeraldSurface
                val cleanPickup = BijnorGeoFence.sanitizeLocationLabel(
                    ride.pickupAddress, ride.pickupLat, ride.pickupLng, true
                )
                val cleanDrop = BijnorGeoFence.sanitizeLocationLabel(
                    ride.dropAddress, ride.dropLat, ride.dropLng, false
                )
                val vehicleLabel = VehicleType.fromRaw(ride.vehicleType).localizedName(strings.language)
                val ts = maxOf(ride.updatedAt, ride.createdAt)

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CharcoalSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("captain_history_item_${ride.id}")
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
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (ts > 0L) dateFmt.format(Date(ts)) else strings.pastRidesLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "$vehicleLabel • ${String.format(Locale.US, "%.1f", ride.distanceKm)} ${strings.tr("km", "किमी")}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Box(
                                contentAlignment = Alignment.CenterEnd,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(CircleShape)
                                    .clickable(
                                        role = Role.Button,
                                        onClick = { onOpenSupport(ride) }
                                    )
                                    .testTag("captain_history_support_${ride.id}")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SawariBlue.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, SawariBlue.copy(alpha = 0.35f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                                            contentDescription = null,
                                            tint = SawariBlue,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = strings.helpLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontSize = 11.sp,
                                            color = SawariBlue,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }

                        // Route Pickup -> Drop
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(SawariEmerald)
                                )
                                Text(
                                    text = cleanPickup,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(SawariCoral)
                                )
                                Text(
                                    text = cleanDrop,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Clean Status, Payment Method & Single Earning Display
                        if (!isCancelled) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FlowRow(
                                    modifier = Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    CaptainHistoryBadge(
                                        text = strings.completedStatus,
                                        color = statusAccent
                                    )
                                    CaptainHistoryBadge(
                                        text = if (ride.isOnlinePaidRide) strings.tr("Online Paid", "ऑनलाइन भुगतान") else strings.tr("Cash", "नकद"),
                                        color = if (ride.isOnlinePaidRide) SawariBlue else SawariAmberDark
                                    )
                                    if (ride.captainCashDebitInr > 0L) {
                                        CaptainHistoryBadge(
                                            text = strings.tr("Fee -₹${ride.captainCashDebitInr}", "शुल्क -₹${ride.captainCashDebitInr}"),
                                            color = SawariCoral
                                        )
                                    } else if (!ride.isOnlinePaidRide && ride.platformFeeInr > 0L) {
                                        CaptainHistoryBadge(
                                            text = strings.tr("Fee ₹${ride.platformFeeInr}", "शुल्क ₹${ride.platformFeeInr}"),
                                            color = SawariAmberDark
                                        )
                                    }
                                    if (ride.tipInr > 0L) {
                                        CaptainHistoryBadge(
                                            text = strings.tr("Tip +₹${ride.tipInr}", "टिप +₹${ride.tipInr}"),
                                            color = SawariBlue
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "+₹${ride.netSettledCaptainEarningInr}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = 18.sp,
                                        color = SawariEmerald,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = strings.tr("Earned", "कमाई"),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontSize = 10.sp,
                                        color = TextSecondary
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                CaptainHistoryBadge(
                                    text = strings.cancelledStatus,
                                    color = statusAccent
                                )
                                if (ride.cancellationReason.isNotBlank()) {
                                    Text(
                                        text = ride.cancellationReason,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SawariCoral,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = GlassBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.tr(
                                    "Rider: ${ride.passengerName.ifBlank { "Passenger" }}",
                                    "यात्री: ${ride.passengerName.ifBlank { "यात्री" }}"
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (ride.rating > 0L) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = strings.tr("Rider Rating", "यात्री रेटिंग"),
                                        tint = SawariAmber,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${ride.rating}/5",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SawariAmberDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (nativeAdEnabled && nativeAd != null && index == nativeInsertAfterIndex) {
                    Spacer(Modifier.height(12.dp))
                    SawariAdMobNativeAdCard(
                        nativeAd = nativeAd,
                        isEnabled = true,
                        testTag = "captain_history_native_ad"
                    )
                }
            }
        }
        }

        item(key = "captain_history_bottom_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun CaptainHistoryFilterPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    accentSurface: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (selected) accentSurface else CharcoalSurface,
        border = BorderStroke(
            width = if (selected) 1.3.dp else 1.dp,
            color = if (selected) accentColor.copy(alpha = 0.7f) else GlassBorder
        ),
        modifier = Modifier.testTag(testTag)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 11.sp,
            color = if (selected) accentColor else TextSecondary,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
        )
    }
}

@Composable
private fun CaptainHistoryKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun CaptainHistoryBadge(text: String, color: Color) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
