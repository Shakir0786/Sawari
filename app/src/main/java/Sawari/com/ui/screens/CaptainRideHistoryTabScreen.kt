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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReportProblem
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.google.android.gms.ads.nativead.NativeAd
import Sawari.com.geo.BijnorGeoFence
import Sawari.com.model.ParcelDeliveryOrder
import Sawari.com.model.ParcelSettingsConfig
import Sawari.com.model.RideStatus
import Sawari.com.model.SawariRide
import Sawari.com.model.ServiceBookingStatus
import Sawari.com.model.VehicleType
import Sawari.com.ui.components.Sawari3DGlassCard
import Sawari.com.ui.components.SawariAdMobNativeAdCard
import Sawari.com.ui.i18n.LocalSawariStrings
import Sawari.com.ui.i18n.localizedName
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
@Composable
fun CaptainRideHistoryTabScreen(
    captainRides: List<SawariRide>,
    captainParcelHistory: List<ParcelDeliveryOrder> = emptyList(),
    parcelSettings: ParcelSettingsConfig = ParcelSettingsConfig(),
    onOpenSupport: (SawariRide) -> Unit,
    onOpenAnalytics: () -> Unit,
    onSearchRides: () -> Unit,
    onOpenParcelOrders: () -> Unit = {},
    nativeAd: NativeAd? = null,
    nativeAdEnabled: Boolean = false,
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
    var selectedCategory by remember {
        mutableStateOf(
            if (historyRides.isEmpty() && captainParcelHistory.isNotEmpty()) {
                CaptainHistoryCategory.PARCELS
            } else {
                CaptainHistoryCategory.RIDES
            }
        )
    }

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
        // Rides | Parcels Mode Switcher
        item(key = "captain_history_category_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedCategory == CaptainHistoryCategory.RIDES,
                    onClick = { selectedCategory = CaptainHistoryCategory.RIDES },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.DirectionsCar,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Rides (${historyRides.size})", fontWeight = FontWeight.ExtraBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SawariAmberSurface,
                        selectedLabelColor = SawariAmberDark,
                        selectedLeadingIconColor = SawariAmberDark
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("captain_history_mode_rides")
                )
                FilterChip(
                    selected = selectedCategory == CaptainHistoryCategory.PARCELS,
                    onClick = { selectedCategory = CaptainHistoryCategory.PARCELS },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Parcels (${captainParcelHistory.size})", fontWeight = FontWeight.ExtraBold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SawariEmeraldSurface,
                        selectedLabelColor = SawariEmeraldBright,
                        selectedLeadingIconColor = SawariEmeraldBright
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("captain_history_mode_parcels")
                )
            }
        }

        if (selectedCategory == CaptainHistoryCategory.PARCELS) {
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
                                text = "Parcel Delivery History",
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
                                label = "Delivered",
                                value = "${deliveredParcels.size}",
                                accent = SawariEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            CaptainHistoryKpiTile(
                                label = "Net Earned",
                                value = "₹$totalParcelNetEarnedInr",
                                accent = SawariAmberDark,
                                modifier = Modifier.weight(1f)
                            )
                            CaptainHistoryKpiTile(
                                label = "Cash Collected",
                                value = "₹$totalParcelCashCollectedInr",
                                accent = SawariBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Parcel Status Filter Chips
            item(key = "captain_parcel_history_filters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == CaptainHistoryFilter.ALL,
                        onClick = { selectedFilter = CaptainHistoryFilter.ALL },
                        label = { Text("All (${captainParcelHistory.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SawariAmberSurface,
                            selectedLabelColor = SawariAmberDark
                        ),
                        modifier = Modifier.testTag("captain_parcel_history_filter_all")
                    )
                    FilterChip(
                        selected = selectedFilter == CaptainHistoryFilter.COMPLETED,
                        onClick = { selectedFilter = CaptainHistoryFilter.COMPLETED },
                        label = { Text("Delivered (${deliveredParcels.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SawariEmeraldSurface,
                            selectedLabelColor = SawariEmeraldBright
                        ),
                        modifier = Modifier.testTag("captain_parcel_history_filter_delivered")
                    )
                    FilterChip(
                        selected = selectedFilter == CaptainHistoryFilter.CANCELLED,
                        onClick = { selectedFilter = CaptainHistoryFilter.CANCELLED },
                        label = { Text("${strings.cancelledStatus} (${cancelledParcels.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SawariCoralSurface,
                            selectedLabelColor = SawariCoral
                        ),
                        modifier = Modifier.testTag("captain_parcel_history_filter_cancelled")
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
                                text = "No parcel deliveries yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Delivered and cancelled parcel orders with cash collection and net earnings will appear here.",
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
                                Text("View Parcel Orders", fontWeight = FontWeight.ExtraBold)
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
                                        text = if (ts > 0L) dateFmt.format(Date(ts)) else "Parcel Delivery",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "${parcel.itemCategory} • ${parcel.effectiveVehicleDisplayName} • ${parcel.effectiveWeightLabel} • ${String.format(Locale.US, "%.1f", parcel.distanceKm)} km",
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
                                        text = if (isCancelled) "Cancelled" else "+₹$netEarning • Delivered",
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
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (parcel.isPaidOnline) {
                                        CaptainHistoryBadge("${parcel.paymentMethodDisplayLabel} ₹${parcel.fareInr}", SawariBlue)
                                        val cut = parcel.sawariCommissionInr.coerceAtLeast(0L)
                                        if (cut > 0L) {
                                            CaptainHistoryBadge("Sawari -₹$cut", SawariCoral)
                                        }
                                        val credit = parcel.captainOnlineCreditInr.takeIf { it > 0L } ?: netEarning
                                        CaptainHistoryBadge("Wallet +₹$credit", SawariEmerald)
                                    } else {
                                        CaptainHistoryBadge("Cash ₹${parcel.fareInr}", SawariBlue)
                                        if (baseFare > 0L) {
                                            CaptainHistoryBadge("Wallet -₹$baseFare", SawariCoral)
                                        }
                                        CaptainHistoryBadge("Net +₹$netEarning", SawariEmerald)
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
                                    text = "Sender: ${parcel.senderName.ifBlank { "Customer" }} • Receiver: ${parcel.receiverName.ifBlank { "Receiver" }}",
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
                            OutlinedButton(
                                onClick = onOpenAnalytics,
                                border = BorderStroke(1.dp, SawariAmber.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("captain_history_open_analytics_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BarChart,
                                    contentDescription = null,
                                    tint = SawariAmberDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = strings.analyticsTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SawariAmberDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CaptainHistoryKpiTile(
                                label = "Completed",
                                value = "${completedRides.size}",
                                accent = SawariEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            CaptainHistoryKpiTile(
                                label = "Total Earned",
                                value = "₹$totalEarnedInr",
                                accent = SawariAmberDark,
                                modifier = Modifier.weight(1f)
                            )
                            CaptainHistoryKpiTile(
                                label = "Tips Earned",
                                value = "₹$totalTipsInr",
                                accent = SawariBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Filter Chips
            item(key = "captain_history_filters") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == CaptainHistoryFilter.ALL,
                        onClick = { selectedFilter = CaptainHistoryFilter.ALL },
                        label = { Text("All (${historyRides.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SawariAmberSurface,
                            selectedLabelColor = SawariAmberDark
                        ),
                        modifier = Modifier.testTag("captain_history_filter_all")
                    )
                    FilterChip(
                        selected = selectedFilter == CaptainHistoryFilter.COMPLETED,
                        onClick = { selectedFilter = CaptainHistoryFilter.COMPLETED },
                        label = { Text("${strings.completedStatus} (${completedRides.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SawariEmeraldSurface,
                            selectedLabelColor = SawariEmeraldBright
                        ),
                        modifier = Modifier.testTag("captain_history_filter_completed")
                    )
                    FilterChip(
                        selected = selectedFilter == CaptainHistoryFilter.CANCELLED,
                        onClick = { selectedFilter = CaptainHistoryFilter.CANCELLED },
                        label = { Text("${strings.cancelledStatus} (${cancelledRides.size})", fontWeight = FontWeight.Bold) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SawariCoralSurface,
                            selectedLabelColor = SawariCoral
                        ),
                        modifier = Modifier.testTag("captain_history_filter_cancelled")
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
                            text = "Completed and cancelled trips with earnings, tips, and settlement details will appear here.",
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
                                    text = "$vehicleLabel • ${String.format(Locale.US, "%.1f", ride.distanceKm)} km",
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
                                    text = if (isCancelled) {
                                        strings.cancelledStatus
                                    } else {
                                        "+₹${ride.netSettledCaptainEarningInr} • ${strings.completedStatus}"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = statusAccent,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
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

                        // Earning & Settlement Breakdown Strip (Cash OR Online)
                        if (!isCancelled) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CaptainHistoryBadge(
                                        text = ride.paymentMethodDisplayLabel,
                                        color = if (ride.isOnlinePaidRide) SawariBlue else SawariAmberDark
                                    )
                                    CaptainHistoryBadge(
                                        text = "Net ₹${ride.netSettledCaptainEarningInr}",
                                        color = SawariEmerald
                                    )
                                    if (ride.captainOnlineCreditInr > 0L) {
                                        CaptainHistoryBadge(
                                            text = "Wallet +₹${ride.captainOnlineCreditInr}",
                                            color = SawariEmerald
                                        )
                                    } else if (ride.captainCashDebitInr > 0L) {
                                        CaptainHistoryBadge(
                                            text = "Wallet -₹${ride.captainCashDebitInr}",
                                            color = SawariCoral
                                        )
                                    } else if (ride.platformFeeInr > 0L) {
                                        CaptainHistoryBadge(
                                            text = "Fee ₹${ride.platformFeeInr}",
                                            color = SawariAmberDark
                                        )
                                    }
                                }
                                if (ride.tipInr > 0L) {
                                    CaptainHistoryBadge("Tip +₹${ride.tipInr}", SawariBlue)
                                }
                            }
                        } else if (ride.cancellationReason.isNotBlank()) {
                            Text(
                                text = "Reason: ${ride.cancellationReason}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SawariCoral
                            )
                        }

                        HorizontalDivider(color = GlassBorder)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Rider: ${ride.passengerName.ifBlank { "Passenger" }}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ride.rating > 0L) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = "Rider Rating",
                                            tint = SawariAmber,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Rated ${ride.rating}/5",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SawariAmberDark,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { onOpenSupport(ride) },
                                border = BorderStroke(1.dp, SawariCoral.copy(alpha = 0.65f)),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("captain_history_support_${ride.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ReportProblem,
                                    contentDescription = null,
                                    tint = SawariCoral,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = strings.reportIssue,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SawariCoral,
                                    fontWeight = FontWeight.Bold
                                )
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
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                fontWeight = FontWeight.ExtraBold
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
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
